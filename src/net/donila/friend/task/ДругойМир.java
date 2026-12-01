package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AfterPlayerChange;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Unload;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.dimension.DimensionTypes;

public final class ДругойМир {
   static final double ДОГНАЛ = 10.0;
   static final double ДОШЁЛ = 5.0;
   static final int ДЕРЖАТЬ = 1;
   private boolean домойПешком;
   private BlockPos куда;
   private boolean тыВернулся;
   private final Set<Long> держу = new HashSet<>();
   private boolean драконПобеждён;
   public static boolean ТЫ_ВНЕ_ДЛЯ_СТЕНДА;

   public boolean домойПешком() {
      return this.домойПешком;
   }

   public BlockPos куда() {
      return this.куда;
   }

   public static boolean верхний(World мир) {
      return ДругойМир.Мир.какой(мир) == ДругойМир.Мир.ВЕРХ;
   }

   public static void подключить() {
      ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((AfterPlayerChange)(ты, откуда, куда) -> {
         for (ServerWorld мир : ты.server.getWorlds()) {
            if (верхний(мир)) {
               for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive())) {
                  боря.другойМир().тыПерешёл(боря, ДругойМир.Мир.какой(откуда), ДругойМир.Мир.какой(куда));
               }
            }
         }
      });
      ServerEntityEvents.ENTITY_UNLOAD
         .register(
            (Unload)(кто, край) -> {
               if (кто instanceof EnderDragonEntity
                  && кто.getRemovalReason() == RemovalReason.KILLED
                  && ДругойМир.Мир.какой(край) == ДругойМир.Мир.КРАЙ
                  && !край.getPlayers().isEmpty()) {
                  for (ServerWorld мир : край.getServer().getWorlds()) {
                     if (верхний(мир)) {
                        for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive())) {
                           if (боря.met().встреч(Lines.ШАХТА_ДРАКОН) == 0) {
                              боря.другойМир().драконПобеждён = true;
                              McFriend.LOGGER.info("Боря: дракон в Крае убит, пока ты там — при встрече порадуюсь");
                           }
                        }
                     }
                  }
               }
            }
         );
   }

   public void тыПерешёл(BoryaEntity who, ДругойМир.Мир откуда, ДругойМир.Мир куда) {
      if (куда == ДругойМир.Мир.ВЕРХ) {
         if (this.домойПешком && откуда != ДругойМир.Мир.ВЕРХ) {
            this.тыВернулся = true;
            McFriend.LOGGER.info("Боря: ты вернулся из {}, я иду домой — догонишь, пойду с тобой", откуда == ДругойМир.Мир.АД ? "ада" : "Края");
         }
      } else if (откуда == ДругойМир.Мир.ВЕРХ) {
         boolean кнопка = who.switched("ходить за мной");
         boolean вместеВШахте = who.шахта().заперта();
         boolean провожали = who.проводить() != BoryaEntity.Проводить.НЕТ && Теснота.подЗемлёй(who.getWorld(), who.getBlockPos());
         if (кнопка) {
            who.flip("ходить за мной", false);
         }

         BlockPos домой = this.домой(who);
         if (куда == ДругойМир.Мир.КРАЙ) {
            this.домойПешком = false;
            this.тыВернулся = false;
            boolean перенёс = Teleport.вМир(who, домой, "ты ушёл в Край — сразу " + (who.дом().дом() != null ? "домой" : "к точке появления мира"));
            McFriend.LOGGER.info("Боря: ты в Крае — кнопка {}, {}", кнопка ? "погасла" : "не была", перенёс ? "перенёсся" : "перенестись не вышло");
            this.держатьСразу(who);
         } else {
            if (!кнопка && !вместеВШахте && !провожали) {
               McFriend.LOGGER.info("Боря: ты ушёл в ад — живу, как жил");
            } else {
               this.домойПешком = true;
               this.куда = домой;
               this.тыВернулся = false;
               who.проводить(BoryaEntity.Проводить.НЕТ);
               who.stop();
               McFriend.LOGGER
                  .info(
                     "Боря: ты ушёл в ад ({}) — иду {} пешком, {}",
                     new Object[]{
                        кнопка ? "с кнопкой" : (вместеВШахте ? "шахта вместе" : "проводы"),
                        who.дом().дом() != null ? "домой" : "к точке появления",
                        домой.toShortString()
                     }
                  );
            }

            this.держатьСразу(who);
         }
      }
   }

   private void держатьСразу(BoryaEntity who) {
      if (who.getWorld() instanceof ServerWorld мир) {
         this.держать(мир, who);
      }
   }

   private BlockPos домой(BoryaEntity who) {
      HomeMemory.Дом дом = who.дом().дом();
      return дом != null ? BlockPos.ofFloored(дом.x(), дом.низ(), дом.z()) : who.getWorld().getSpawnPos();
   }

   public void tick(BoryaEntity who) {
      if (who.getWorld() instanceof ServerWorld мир) {
         if (who.age % 10 == 0 && this.домойПешком) {
            this.дорогаДомой(мир, who);
         }

         if (who.age % 20 == 0) {
            this.держать(мир, who);
            this.радоватьсяПобеде(мир, who);
         }
      }
   }

   private void радоватьсяПобеде(ServerWorld мир, BoryaEntity who) {
      if (this.драконПобеждён) {
         if (who.met().встреч(Lines.ШАХТА_ДРАКОН) > 0) {
            this.драконПобеждён = false;
         } else if (!who.isSleeping() && !who.вОбмороке()) {
            PlayerEntity ты = мир.getClosestPlayer(who, 10.0);
            if (ты != null && !ты.isSpectator() && ты.isAlive() && who.canSee(ты)) {
               if (Remark.сказать(who, Lines.ШАХТА_ДРАКОН, null)) {
                  who.met().встретил(Lines.ШАХТА_ДРАКОН);
                  this.драконПобеждён = false;
                  McFriend.LOGGER.info("Боря: ты вернулся из Края с победой — радуюсь");
               }
            }
         }
      }
   }

   private void дорогаДомой(ServerWorld мир, BoryaEntity who) {
      if (this.куда == null) {
         this.домойПешком = false;
      } else {
         double dx = this.куда.getX() + 0.5 - who.getX();
         double dz = this.куда.getZ() + 0.5 - who.getZ();
         if (Math.sqrt(dx * dx + dz * dz) <= 5.0) {
            this.домойПешком = false;
            this.тыВернулся = false;
            who.stop();
            McFriend.LOGGER.info("Боря: дошёл {} пешком", who.дом().дом() != null ? "домой" : "до точки появления");
         } else if (this.тыВернулся) {
            PlayerEntity ты = мир.getClosestPlayer(who, 10.0);
            if (ты != null && !ты.isSpectator() && ты.isAlive() && who.canSee(ты)) {
               this.домойПешком = false;
               this.тыВернулся = false;
               who.stop();
               who.flip("ходить за мной", true);
               who.заМнойОтсюда(ты.getBlockPos(), мир.getTime());
               boolean сказал = Remark.сказать(who, Lines.ШАХТА_ВЕРНУЛСЯ, null);
               McFriend.LOGGER.info("Боря: ты догнал меня по дороге домой — снова «иди за мной»{}", сказал ? ", рад" : "");
            }
         }
      }
   }

   private void держать(ServerWorld мир, BoryaEntity who) {
      boolean надо = this.домойПешком;

      for (ServerPlayerEntity игрок : мир.getServer().getPlayerManager().getPlayerList()) {
         if (!верхний(игрок.getWorld())) {
            надо = true;
         }
      }

      if (ТЫ_ВНЕ_ДЛЯ_СТЕНДА) {
         надо = true;
      }

      Set<Long> куски = new HashSet<>();
      if (надо && верхний(мир)) {
         ChunkPos ц = who.getChunkPos();

         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               куски.add(ChunkPos.toLong(ц.x + dx, ц.z + dz));
            }
         }
      }

      for (long к : куски) {
         if (!this.держу.contains(к) && !мир.getForcedChunks().contains(к)) {
            мир.setChunkForced(ChunkPos.getPackedX(к), ChunkPos.getPackedZ(к), true);
            this.держу.add(к);
         }
      }

      for (long к : Set.copyOf(this.держу)) {
         if (!куски.contains(к)) {
            мир.setChunkForced(ChunkPos.getPackedX(к), ChunkPos.getPackedZ(к), false);
            this.держу.remove(к);
         }
      }
   }

   public void отпустить(BoryaEntity who) {
      if (who.getWorld() instanceof ServerWorld мир) {
         for (long к : this.держу) {
            мир.setChunkForced(ChunkPos.getPackedX(к), ChunkPos.getPackedZ(к), false);
         }

         this.держу.clear();
      }
   }

   public int держим() {
      return this.держу.size();
   }

   public void save(NbtCompound tag) {
      NbtCompound моё = new NbtCompound();
      моё.putBoolean("домойПешком", this.домойПешком);
      моё.putBoolean("тыВернулся", this.тыВернулся);
      моё.putBoolean("драконПобеждён", this.драконПобеждён);
      if (this.куда != null) {
         моё.putLong("куда", this.куда.asLong());
      }

      моё.putLongArray("держу", this.держу.stream().mapToLong(Long::longValue).toArray());
      tag.put("mcfriend_другой_мир", моё);
   }

   public void load(NbtCompound tag) {
      if (tag.contains("mcfriend_другой_мир")) {
         NbtCompound моё = tag.getCompound("mcfriend_другой_мир");
         this.домойПешком = моё.getBoolean("домойПешком");
         this.тыВернулся = моё.getBoolean("тыВернулся");
         this.драконПобеждён = моё.getBoolean("драконПобеждён");
         this.куда = моё.contains("куда") ? BlockPos.fromLong(моё.getLong("куда")) : null;
         this.держу.clear();

         for (long к : моё.getLongArray("держу")) {
            this.держу.add(к);
         }
      }
   }

   public enum Мир {
      ВЕРХ,
      АД,
      КРАЙ;

      public static ДругойМир.Мир какой(World мир) {
         return мир.getDimensionEntry().matchesKey(DimensionTypes.THE_NETHER) ? АД : (мир.getDimensionEntry().matchesKey(DimensionTypes.THE_END) ? КРАЙ : ВЕРХ);
      }
   }
}
