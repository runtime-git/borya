package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.mind.Settings;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.SpawnHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;

public final class ЗлыеВокругБори {
   private static final double ИГРОК_БЛИЗКО = 128.0;
   private static final int КУСКОВ_НА_ПРЕДЕЛ = 289;
   private static final Map<ServerWorld, List<Vec3d>> ГДЕ = new WeakHashMap<>();
   public static long дал;

   private ЗлыеВокругБори() {
   }

   public static double ближе(double игроку, World мир, double x, double y, double z) {
      List<Vec3d> бори = мир instanceof ServerWorld с ? ГДЕ.get(с) : null;
      if (бори == null) {
         return игроку;
      }

      double d = игроку;

      for (Vec3d б : бори) {
         d = Math.min(d, б.squaredDistanceTo(x, y, z));
      }

      return d;
   }

   public static void тик(ServerWorld мир) {
      List<? extends BoryaEntity> бори = мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive());
      if (бори.isEmpty()) {
         ГДЕ.remove(мир);
      } else {
         List<Vec3d> где = new ArrayList<>(бори.size());

         for (BoryaEntity б : бори) {
            где.add(б.getPos());
         }

         ГДЕ.put(мир, где);
         if (мир.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)
            && мир.getDifficulty() != Difficulty.PEACEFUL
            && мир.getServer().isMonsterSpawningEnabled()) {
            Set<Long> куски = куски(мир, бори);
            if (!куски.isEmpty()) {
               int предел = SpawnGroup.MONSTER.getCapacity() * куски.size() / 289;
               int[] злых = new int[]{злых(мир, куски)};
               if (злых[0] < предел) {
                  List<Long> порядок = new ArrayList<>(куски);
                  Collections.shuffle(порядок, new Random(мир.random.nextLong()));

                  for (long к : порядок) {
                     if (злых[0] >= предел) {
                        break;
                     }

                     WorldChunk кусок = мир.getChunkManager().getWorldChunk(ChunkPos.getPackedX(к), ChunkPos.getPackedZ(к));
                     if (кусок != null) {
                        SpawnHelper.spawnEntitiesInChunk(SpawnGroup.MONSTER, мир, кусок, (тип, место, ч) -> злых[0] < предел, (моб, ч) -> {
                           злых[0]++;
                           дал++;
                        });
                     }
                  }
               }
            }
         }
      }
   }

   public static Set<Long> куски(ServerWorld мир, List<? extends BoryaEntity> бори) {
      int радиус = Math.max(0, Settings.get().ownLoading() - 2);
      Set<Long> куски = new LinkedHashSet<>();

      for (BoryaEntity б : бори) {
         ChunkPos ц = б.getChunkPos();

         for (int dx = -радиус; dx <= радиус; dx++) {
            for (int dz = -радиус; dz <= радиус; dz++) {
               ChunkPos к = new ChunkPos(ц.x + dx, ц.z + dz);
               if (!игрокБлизко(мир, к) && мир.shouldTick(к) && мир.getWorldBorder().contains(к)) {
                  куски.add(к.toLong());
               }
            }
         }
      }

      return куски;
   }

   private static boolean игрокБлизко(ServerWorld мир, ChunkPos к) {
      double x = к.getCenterX();
      double z = к.getCenterZ();

      for (ServerPlayerEntity игрок : мир.getPlayers()) {
         double dx = x - игрок.getX();
         double dz = z - игрок.getZ();
         if (!игрок.isSpectator() && dx * dx + dz * dz < 16384.0) {
            return true;
         }
      }

      return false;
   }

   public static int злых(ServerWorld мир, Set<Long> куски) {
      int x0 = Integer.MAX_VALUE;
      int z0 = Integer.MAX_VALUE;
      int x1 = Integer.MIN_VALUE;
      int z1 = Integer.MIN_VALUE;

      for (long к : куски) {
         x0 = Math.min(x0, ChunkPos.getPackedX(к));
         z0 = Math.min(z0, ChunkPos.getPackedZ(к));
         x1 = Math.max(x1, ChunkPos.getPackedX(к));
         z1 = Math.max(z1, ChunkPos.getPackedZ(к));
      }

      Box рамка = new Box(x0 * 16.0, мир.getBottomY(), z0 * 16.0, (x1 + 1) * 16.0, мир.getTopY(), (z1 + 1) * 16.0);
      return мир.getEntitiesByClass(
            MobEntity.class,
            рамка,
            м -> м.getType().getSpawnGroup() == SpawnGroup.MONSTER
               && !м.isPersistent()
               && !м.cannotDespawn()
               && куски.contains(ChunkPos.toLong(м.getBlockPos()))
         )
         .size();
   }
}
