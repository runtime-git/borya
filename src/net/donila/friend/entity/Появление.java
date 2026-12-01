package net.donila.friend.entity;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.Уход;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper.WrapperLookup;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import net.minecraft.world.PersistentState.Type;

public final class Появление extends PersistentState {
   private static final String ИМЯ = "mcfriend_borya_appeared";
   private static final Type<Появление> FACTORY = new Type(Появление::new, Появление::load, null);
   private static final long ПЕРВЫЕ_ДНИ = 1L;
   public static boolean первыеДниНаСтенде;
   private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
   private static final long НОВЫЙ_МИР = 1200L;
   private boolean решено;
   private static final Set<UUID> ЗАГРУЖЕНЫ = ConcurrentHashMap.newKeySet();

   public static boolean первыеДни(World мир) {
      return (!СТЕНД || первыеДниНаСтенде) && мир.getTimeOfDay() / 24000L < 1L;
   }

   private Появление() {
   }

   private static Появление load(NbtCompound тег, WrapperLookup реестры) {
      Появление память = new Появление();
      память.решено = тег.getBoolean("решено");
      return память;
   }

   public NbtCompound writeNbt(NbtCompound nbt, WrapperLookup registryLookup) {
      nbt.putBoolean("решено", this.решено);
      return nbt;
   }

   public static void register() {
      ServerPlayConnectionEvents.JOIN.register((Join)(связь, отправитель, сервер) -> вошёл(связь.getPlayer(), сервер));
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(связь, сервер) -> ЗАГРУЖЕНЫ.remove(связь.getPlayer().getUuid()));
      PayloadTypeRegistry.playC2S().register(МирЗагружен.TYPE, МирЗагружен.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(МирЗагружен.TYPE, (знак, context) -> context.server().execute(() -> загрузился(context.player())));
   }

   public static void загрузился(ServerPlayerEntity игрок) {
      if (игрок != null) {
         ЗАГРУЖЕНЫ.add(игрок.getUuid());
      }
   }

   static boolean загружен(PlayerEntity игрок) {
      return ЗАГРУЖЕНЫ.contains(игрок.getUuid());
   }

   public static void поздороваться(BoryaEntity боря) {
      if (!Lines.знаем(Lines.ПЕРВАЯ_ФРАЗА)) {
         боря.поздороваться(false);
      } else {
         for (PlayerEntity игрок : боря.getWorld().getPlayers()) {
            if (игрок.isAlive() && !игрок.isSpectator() && загружен(игрок) && Teleport.наЭкране(игрок, боря) && Remark.сказать(боря, Lines.ПЕРВАЯ_ФРАЗА, null)) {
               боря.поздороваться(false);
               McFriend.LOGGER.info("Боря: новый мир — ты меня увидел, первая фраза");
               return;
            }
         }
      }
   }

   private static void вошёл(ServerPlayerEntity игрок, MinecraftServer сервер) {
      ЗАГРУЖЕНЫ.remove(игрок.getUuid());
      if (System.getProperty("fabric-api.gametest") == null) {
         ServerWorld мир = сервер.getOverworld();
         Появление память = (Появление)мир.getPersistentStateManager().getOrCreate(FACTORY, "mcfriend_borya_appeared");
         if (!память.решено) {
            память.решено = true;
            память.markDirty();
            if (мир.getTime() < 1200L && игрок.getServerWorld() == мир) {
               BoryaEntity боря = появиться(игрок);
               if (боря != null) {
                  боря.поздороваться(true);
               }
            }
         }
      }
   }

   public static BoryaEntity появиться(ServerPlayerEntity игрок) {
      ServerWorld мир = игрок.getServerWorld();
      if (Уход.ушёл(мир)) {
         McFriend.LOGGER.info("Боря: ушёл из этого мира навсегда — не появляюсь");
         return null;
      }

      BoryaEntity боря = (BoryaEntity)ModEntities.BORYA.create(мир);
      if (боря == null) {
         return null;
      }

      боря.bag().setStack(35, new ItemStack(Items.DIRT, 64));
      боря.bag().setStack(36, new ItemStack(Items.DIRT, 64));
      боря.bag().setStack(27, КиркаХозяйки.новая());
      BlockPos я = игрок.getBlockPos();
      BlockPos место = Spots.near(мир, Spots.of(мир), я, 2, 4, 4, 3, я, боря.getHeight());
      Vec3d где = Vec3d.ofBottomCenter(место != null ? место : я);
      float поворот = (float)(Math.atan2(игрок.getZ() - где.z, игрок.getX() - где.x) * 180.0 / Math.PI) - 90.0F;
      боря.refreshPositionAndAngles(где.x, где.y, где.z, поворот, 0.0F);
      боря.setHeadYaw(поворот);
      боря.initialize(мир, мир.getLocalDifficulty(боря.getBlockPos()), SpawnReason.COMMAND, null);
      мир.spawnEntity(боря);
      McFriend.LOGGER.info("Боря: новый мир — появился рядом с тобой, {}", боря.getBlockPos().toShortString());
      return боря;
   }
}
