package net.donila.friend.task;

import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;

final class ДомЖителя {
   static final int ДАЛЬ_С_КНОПКОЙ = 32;
   static final int ДАЛЬ = 64;
   static final int ВЫШЕ_НИЖЕ = 4;
   static final double ЗЛЫЕ = 24.0;
   static final int ДОЙТИ = 300;
   static final int ВЕСЬ_С_КНОПКОЙ = 600;
   static final long НЕ_ИДТИ = 6000L;
   static final double К_ТЕБЕ_БЕГОМ = 32.0;

   private ДомЖителя() {
   }

   static boolean погода(ServerWorld мир) {
      return мир.isDay() && !Sleep.ночь(мир) && !мир.isRaining() && !мир.isThundering();
   }

   static boolean злыеРядом(ServerWorld мир, Vec3d где) {
      return !мир.getEntitiesByClass(MobEntity.class, new Box(где, где).expand(24.0), м -> Enemies.злой(м) && м.squaredDistanceTo(где) <= 576.0).isEmpty();
   }

   static ДомЖителя.Сундук найти(BoryaEntity who, ServerWorld мир, boolean кнопка, Map<Long, Long> недостать, long сейчас) {
      if (погода(мир) && !злыеРядом(мир, who.getPos())) {
         недостать.values().removeIf(до -> до < сейчас);
         int даль = кнопка ? 32 : 64;
         HomeMemory.Дом дом = who.дом().дом();
         BlockPos я = who.getBlockPos();
         Placed поставлено = Placed.of(мир);
         ДомЖителя.Сундук лучший = null;
         double ближе = (double)даль * даль;

         for (int cx = я.getX() - даль >> 4; cx <= я.getX() + даль >> 4; cx++) {
            for (int cz = я.getZ() - даль >> 4; cz <= я.getZ() + даль >> 4; cz++) {
               WorldChunk кусок = мир.getChunkManager().getWorldChunk(cx, cz);
               if (кусок != null) {
                  for (BlockEntity ящикВМире : кусок.getBlockEntities().values()) {
                     if (ящикВМире instanceof ChestBlockEntity) {
                        BlockPos p = ящикВМире.getPos();
                        double d = who.squaredDistanceTo(Vec3d.ofCenter(p));
                        if (Math.abs(p.getY() - я.getY()) <= 4
                           && !(d > ближе)
                           && !недостать.containsKey(p.asLong())
                           && !net.donila.friend.box.Box.trapped(мир, p)
                           && (дом == null || !BoryaBed.вДоме(дом, p))
                           && who.шахта().можноТуда(who, p)
                           && Structures.естьЧасть(мир, p)) {
                           Structures.Постройка чья = Structures.какая(мир, p);
                           if (чья != null && "деревня".equals(чья.группа()) && !злыеРядом(мир, Vec3d.ofCenter(p))) {
                              if (ящикВМире instanceof LootableInventory добыча) {
                                 добыча.generateLoot(null);
                              }

                              Inventory ящик = net.donila.friend.box.Box.at(мир, p);
                              if (ящик != null && net.donila.friend.box.Box.has(ящик, Поесть::можноСамому)) {
                                 лучший = new ДомЖителя.Сундук(p.toImmutable(), поставлено.есть(p));
                                 ближе = d;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         return лучший;
      } else {
         return null;
      }
   }

   static void кТебе(BoryaEntity who) {
      PlayerEntity ты = who.getWorld()
         .getClosestPlayer(who.getX(), who.getY(), who.getZ(), -1.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
      if (ты != null && who.distanceTo(ты) > 32.0 && Teleport.поближе(who, ты)) {
         McFriend.LOGGER.info("Боря: в деревне злой, а ты далеко — к тебе, незаметно");
      }
   }

   record Сундук(BlockPos где, boolean твой) {
   }
}
