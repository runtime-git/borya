package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIntArray;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.registry.RegistryWrapper.WrapperLookup;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentState.Type;

public final class Presence extends PersistentState {
   private static final String ИМЯ = "mcfriend_presence";
   public static final Type<Presence> FACTORY = new Type(Presence::new, Presence::load, null);
   public static final long ПОЛУРАСПАД = 120000L;
   private static final int РЯДОМ = 6;
   private static final int КЛЕТКА = 2;
   private static final double ЗАБЫТО = 1.0;
   private final Map<UUID, Long2ObjectOpenHashMap<Presence.Копилка>> игроки = new HashMap<>();

   public static Presence of(ServerWorld level) {
      return (Presence)level.getPersistentStateManager().getOrCreate(FACTORY, "mcfriend_presence");
   }

   public static void тик(MinecraftServer server) {
      if (server.getTicks() % 20 == 0) {
         for (ServerPlayerEntity игрок : server.getPlayerManager().getPlayerList()) {
            if (!игрок.isSpectator()) {
               ServerWorld level = игрок.getServerWorld();
               BlockPos где = игрок.getBlockPos();
               if (Placed.of(level).естьРядом(где, 6)) {
                  of(level).побыть(игрок.getUuid(), где, level.isNight() ? 2.0 : 1.0, level.getTime());
               }
            }
         }

         if (server.getTicks() % 1200 == 0) {
            for (ServerWorld level : server.getWorlds()) {
               of(level).подмести(level.getTime());
            }
         }
      }
   }

   private static long клетка(BlockPos где) {
      return BlockPos.asLong(где.getX() >> 2, где.getY() >> 2, где.getZ() >> 2);
   }

   private static double тает(double секунд, long было, long сейчас) {
      return секунд * Math.pow(0.5, Math.max(0L, сейчас - было) / 120000.0);
   }

   public void побыть(UUID кто, BlockPos где, double секунд, long сейчас) {
      Presence.Копилка к = (Presence.Копилка)this.игроки
         .computeIfAbsent(кто, u -> new Long2ObjectOpenHashMap())
         .computeIfAbsent(клетка(где), ключ -> new Presence.Копилка());
      к.секунд = тает(к.секунд, к.тик, сейчас) + секунд;
      к.тик = сейчас;
      this.markDirty();
   }

   public double сколько(UUID кто, Zones.Зона зона, int запас, long сейчас) {
      double сумма = 0.0;

      for (java.util.Map.Entry<UUID, Long2ObjectOpenHashMap<Presence.Копилка>> игрок : this.игроки.entrySet()) {
         if (кто == null || кто.equals(игрок.getKey())) {
            ObjectIterator var10 = игрок.getValue().long2ObjectEntrySet().iterator();

            while (var10.hasNext()) {
               Entry<Presence.Копилка> е = (Entry<Presence.Копилка>)var10.next();
               long ключ = е.getLongKey();
               double cx = (BlockPos.unpackLongX(ключ) << 2) + 2.0;
               double cy = (BlockPos.unpackLongY(ключ) << 2) + 2.0;
               double cz = (BlockPos.unpackLongZ(ключ) << 2) + 2.0;
               if (!(cy < зона.низ() - запас) && !(cy > зона.верх() + запас) && HomeGuess.рядом(зона, cx, cz, запас)) {
                  сумма += тает(((Presence.Копилка)е.getValue()).секунд, ((Presence.Копилка)е.getValue()).тик, сейчас);
               }
            }
         }
      }

      return сумма;
   }

   public long последний(UUID кто, double x, double z, int низ, int верх, double радиус) {
      Long2ObjectOpenHashMap<Presence.Копилка> клетки = this.игроки.get(кто);
      long когда = Long.MIN_VALUE;
      if (клетки == null) {
         return когда;
      }

      ObjectIterator var13 = клетки.long2ObjectEntrySet().iterator();

      while (var13.hasNext()) {
         Entry<Presence.Копилка> е = (Entry<Presence.Копилка>)var13.next();
         long ключ = е.getLongKey();
         double cx = (BlockPos.unpackLongX(ключ) << 2) + 2.0;
         double cy = (BlockPos.unpackLongY(ключ) << 2) + 2.0;
         double cz = (BlockPos.unpackLongZ(ключ) << 2) + 2.0;
         if (cy >= низ - радиус && cy <= верх + радиус && Math.hypot(cx - x, cz - z) <= радиус) {
            когда = Math.max(когда, ((Presence.Копилка)е.getValue()).тик);
         }
      }

      return когда;
   }

   public void подмести(long сейчас) {
      boolean было = false;

      for (Long2ObjectOpenHashMap<Presence.Копилка> клетки : this.игроки.values()) {
         было |= клетки.values().removeIf(к -> тает(к.секунд, к.тик, сейчас) < 1.0);
      }

      this.игроки.values().removeIf(Map::isEmpty);
      if (было) {
         this.markDirty();
      }
   }

   public NbtCompound writeNbt(NbtCompound nbt, WrapperLookup registryLookup) {
      NbtList список = new NbtList();

      for (java.util.Map.Entry<UUID, Long2ObjectOpenHashMap<Presence.Копилка>> игрок : this.игроки.entrySet()) {
         int n = игрок.getValue().size();
         long[] ключи = new long[n];
         int[] секунды = new int[n];
         long[] тики = new long[n];
         int i = 0;

         for (ObjectIterator один = игрок.getValue().long2ObjectEntrySet().iterator(); один.hasNext(); i++) {
            Entry<Presence.Копилка> е = (Entry<Presence.Копилка>)один.next();
            ключи[i] = е.getLongKey();
            секунды[i] = Float.floatToIntBits((float)((Presence.Копилка)е.getValue()).секунд);
            тики[i] = ((Presence.Копилка)е.getValue()).тик;
         }

         NbtCompound один = new NbtCompound();
         один.putUuid("player", игрок.getKey());
         один.put("cells", new NbtLongArray(ключи));
         один.put("seconds", new NbtIntArray(секунды));
         один.put("ticks", new NbtLongArray(тики));
         список.add(один);
      }

      nbt.put("players", список);
      return nbt;
   }

   public static Presence load(NbtCompound tag, WrapperLookup registries) {
      Presence p = new Presence();
      NbtList список = tag.getList("players", 10);

      for (int i = 0; i < список.size(); i++) {
         NbtCompound один = список.getCompound(i);
         long[] ключи = один.getLongArray("cells");
         int[] секунды = один.getIntArray("seconds");
         long[] тики = один.getLongArray("ticks");
         Long2ObjectOpenHashMap<Presence.Копилка> клетки = new Long2ObjectOpenHashMap();

         for (int j = 0; j < Math.min(ключи.length, Math.min(секунды.length, тики.length)); j++) {
            Presence.Копилка к = new Presence.Копилка();
            к.секунд = Float.intBitsToFloat(секунды[j]);
            к.тик = тики[j];
            клетки.put(ключи[j], к);
         }

         if (!клетки.isEmpty()) {
            p.игроки.put(один.getUuid("player"), клетки);
         }
      }

      return p;
   }

   private static final class Копилка {
      double секунд;
      long тик;
   }
}
