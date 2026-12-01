package net.donila.friend.entity;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.mind.Settings;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper.WrapperLookup;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentState.Type;

public final class OwnLoading extends PersistentState {
   private static final String ИМЯ = "mcfriend_own_loading";
   public static final Type<OwnLoading> FACTORY = new Type(OwnLoading::new, OwnLoading::load, null);
   public static final ChunkTicketType<ChunkPos> БИЛЕТ = ChunkTicketType.create("mcfriend_borya", Comparator.comparingLong(ChunkPos::toLong));
   private static final int БУДИТЬ = 1200;
   public static final ChunkTicketType<ChunkPos> БУДИЛЬНИК = ChunkTicketType.create("mcfriend_borya_wake", Comparator.comparingLong(ChunkPos::toLong), 1200);
   private final Map<UUID, Long> где = new HashMap<>();

   public static OwnLoading of(ServerWorld level) {
      return (OwnLoading)level.getPersistentStateManager().getOrCreate(FACTORY, "mcfriend_own_loading");
   }

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register(OwnLoading::разбудить);
   }

   private static void разбудить(MinecraftServer server) {
      int радиус = Settings.get().ownLoading();

      for (ServerWorld level : server.getWorlds()) {
         for (Entry<UUID, Long> е : of(level).где.entrySet()) {
            ChunkPos кусок = new ChunkPos(е.getValue());
            level.getChunkManager().addTicket(БУДИЛЬНИК, кусок, радиус, кусок);
            McFriend.LOGGER.info("Своя прогрузка: бужу место Бори {} в {}, кусок {}", new Object[]{е.getKey(), level.getRegistryKey().getValue(), кусок});
         }
      }
   }

   static void держать(BoryaEntity боря) {
      ServerWorld level = (ServerWorld)боря.getWorld();
      ChunkPos здесь = боря.getChunkPos();
      int радиус = Settings.get().ownLoading();
      if (!здесь.equals(боря.билетГде) || радиус != боря.билетРадиус) {
         ServerChunkManager куски = level.getChunkManager();
         куски.addTicket(БИЛЕТ, здесь, радиус, здесь);
         if (боря.билетГде != null) {
            куски.removeTicket(БИЛЕТ, боря.билетГде, боря.билетРадиус, боря.билетГде);
         }

         боря.билетГде = здесь;
         боря.билетРадиус = радиус;
         OwnLoading данные = of(level);
         данные.где.put(боря.getUuid(), здесь.toLong());
         данные.markDirty();
      }
   }

   static void отпустить(BoryaEntity боря, RemovalReason почему) {
      ServerWorld level = (ServerWorld)боря.getWorld();
      if (боря.билетГде != null) {
         level.getChunkManager().removeTicket(БИЛЕТ, боря.билетГде, боря.билетРадиус, боря.билетГде);
         боря.билетГде = null;
      }

      if (почему != RemovalReason.UNLOADED_TO_CHUNK && почему != RemovalReason.UNLOADED_WITH_PLAYER) {
         OwnLoading данные = of(level);
         if (данные.где.remove(боря.getUuid()) != null) {
            данные.markDirty();
         }
      }
   }

   public NbtCompound writeNbt(NbtCompound nbt, WrapperLookup registryLookup) {
      NbtCompound все = new NbtCompound();

      for (Entry<UUID, Long> е : this.где.entrySet()) {
         все.putLong(е.getKey().toString(), е.getValue());
      }

      nbt.put("borya", все);
      return nbt;
   }

   public static OwnLoading load(NbtCompound tag, WrapperLookup registries) {
      OwnLoading данные = new OwnLoading();
      NbtCompound все = tag.getCompound("borya");

      for (String ключ : все.getKeys()) {
         try {
            данные.где.put(UUID.fromString(ключ), все.getLong(ключ));
         } catch (IllegalArgumentException var7) {
         }
      }

      return данные;
   }
}
