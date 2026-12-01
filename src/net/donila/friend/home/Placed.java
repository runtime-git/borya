package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.registry.RegistryWrapper.WrapperLookup;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentState.Type;

public final class Placed extends PersistentState {
   private static final String ИМЯ = "mcfriend_placed";
   public static final Type<Placed> FACTORY = new Type(Placed::new, Placed::load, null);
   private static final int ПРЕДЕЛ = 16384;
   private final Long2ObjectOpenHashMap<LongOpenHashSet> куски = new Long2ObjectOpenHashMap();
   private static int ставит;
   private final LongOpenHashSet выросло = new LongOpenHashSet();
   private long саженецУбран = Long.MIN_VALUE;
   private long саженецКогда = -1L;
   private final LongArrayList свежиеГде = new LongArrayList();
   private final LongArrayList свежиеКогда = new LongArrayList();
   public static final long ПОМНИТ_СВЕЖЕЕ = 6000L;

   public static void ставитНачал() {
      ставит++;
   }

   public static void ставитКончил() {
      if (ставит > 0) {
         ставит--;
      }
   }

   public static void сброс() {
      ставит = 0;
   }

   public static Placed of(ServerWorld level) {
      return (Placed)level.getPersistentStateManager().getOrCreate(FACTORY, "mcfriend_placed");
   }

   public static void сменился(ServerWorld level, BlockPos pos, BlockState было, BlockState стало) {
      if (было.getBlock() != стало.getBlock()) {
         Placed отметки = of(level);
         if (ставит > 0 && !стало.isAir() && !(стало.getBlock() instanceof FluidBlock)) {
            отметки.отметить(pos);
            отметки.запомнить(pos, level.getTime());
         } else {
            if (стало.isIn(BlockTags.LOGS)
               && отметки.саженецУбран == pos.asLong()
               && отметки.саженецКогда == level.getTime()
               && отметки.выросло.add(pos.asLong())) {
               отметки.markDirty();
            }

            if (!отметки.выросло.isEmpty() && !стало.isIn(BlockTags.LOGS) && отметки.выросло.remove(pos.asLong())) {
               отметки.markDirty();
            }

            if (отметки.есть(pos)) {
               if (было.isIn(BlockTags.SAPLINGS) && стало.isAir()) {
                  отметки.саженецУбран = pos.asLong();
                  отметки.саженецКогда = level.getTime();
               }

               if (было.isIn(BlockTags.SAPLINGS) && стало.isIn(BlockTags.LOGS) && отметки.выросло.add(pos.asLong())) {
                  отметки.markDirty();
               }

               if (стало.isAir()
                  || стало.getBlock() instanceof FluidBlock
                  || было.getCollisionShape(level, pos).isEmpty()
                  || стало.getCollisionShape(level, pos).isEmpty()) {
                  отметки.снять(pos);
               }
            }
         }
      }
   }

   public boolean есть(BlockPos pos) {
      LongOpenHashSet клетки = (LongOpenHashSet)this.куски.get(ChunkPos.toLong(pos.getX() >> 4, pos.getZ() >> 4));
      return клетки != null && клетки.contains(pos.asLong());
   }

   public boolean выросло(BlockPos pos) {
      return this.выросло.contains(pos.asLong());
   }

   void запомнить(BlockPos pos, long когда) {
      this.свежиеГде.add(pos.asLong());
      this.свежиеКогда.add(когда);
      int старых = 0;

      while (старых < this.свежиеКогда.size() && когда - this.свежиеКогда.getLong(старых) > 6000L) {
         старых++;
      }

      if (старых > 0) {
         this.свежиеГде.removeElements(0, старых);
         this.свежиеКогда.removeElements(0, старых);
      }
   }

   public List<BlockPos> свежие(BlockPos центр, int радиус, long сЧего) {
      List<BlockPos> найдено = new ArrayList<>();

      for (int i = 0; i < this.свежиеГде.size(); i++) {
         if (this.свежиеКогда.getLong(i) >= сЧего) {
            BlockPos p = BlockPos.fromLong(this.свежиеГде.getLong(i));
            if (Math.abs(p.getX() - центр.getX()) <= радиус && Math.abs(p.getY() - центр.getY()) <= радиус && Math.abs(p.getZ() - центр.getZ()) <= радиус) {
               найдено.add(p);
            }
         }
      }

      return найдено;
   }

   public boolean естьРядом(BlockPos центр, int радиус) {
      for (int dx = -радиус; dx <= радиус; dx++) {
         for (int dz = -радиус; dz <= радиус; dz++) {
            int x = центр.getX() + dx;
            int z = центр.getZ() + dz;
            LongOpenHashSet клетки = (LongOpenHashSet)this.куски.get(ChunkPos.toLong(x >> 4, z >> 4));
            if (клетки != null) {
               for (int dy = -радиус; dy <= радиус; dy++) {
                  if (клетки.contains(BlockPos.asLong(x, центр.getY() + dy, z))) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   public void отметить(BlockPos pos) {
      long кусок = ChunkPos.toLong(pos.getX() >> 4, pos.getZ() >> 4);
      if (((LongOpenHashSet)this.куски.computeIfAbsent(кусок, к -> new LongOpenHashSet())).add(pos.asLong())) {
         this.markDirty();
      }
   }

   public void снять(BlockPos pos) {
      long кусок = ChunkPos.toLong(pos.getX() >> 4, pos.getZ() >> 4);
      LongOpenHashSet клетки = (LongOpenHashSet)this.куски.get(кусок);
      if (клетки != null && клетки.remove(pos.asLong())) {
         if (клетки.isEmpty()) {
            this.куски.remove(кусок);
         }

         this.markDirty();
      }
   }

   public long[] рядом(BlockPos центр, int радиус) {
      LongArrayList найдено = new LongArrayList();
      int кx0 = центр.getX() - радиус >> 4;
      int кx1 = центр.getX() + радиус >> 4;
      int кz0 = центр.getZ() - радиус >> 4;
      int кz1 = центр.getZ() + радиус >> 4;

      for (int кx = кx0; кx <= кx1; кx++) {
         for (int кz = кz0; кz <= кz1; кz++) {
            LongOpenHashSet клетки = (LongOpenHashSet)this.куски.get(ChunkPos.toLong(кx, кz));
            if (клетки != null) {
               LongIterator var11 = клетки.iterator();

               while (var11.hasNext()) {
                  long к = (Long)var11.next();
                  if (Math.abs(BlockPos.unpackLongX(к) - центр.getX()) <= радиус
                     && Math.abs(BlockPos.unpackLongY(к) - центр.getY()) <= радиус
                     && Math.abs(BlockPos.unpackLongZ(к) - центр.getZ()) <= радиус) {
                     найдено.add(к);
                     if (найдено.size() >= 16384) {
                        return найдено.toLongArray();
                     }
                  }
               }
            }
         }
      }

      return найдено.toLongArray();
   }

   public NbtCompound writeNbt(NbtCompound nbt, WrapperLookup registryLookup) {
      NbtList список = new NbtList();
      ObjectIterator var4 = this.куски.values().iterator();

      while (var4.hasNext()) {
         LongOpenHashSet клетки = (LongOpenHashSet)var4.next();
         список.add(new NbtLongArray(клетки.toLongArray()));
      }

      nbt.put("cells", список);
      nbt.put("grown", new NbtLongArray(this.выросло.toLongArray()));
      return nbt;
   }

   public static Placed load(NbtCompound tag, WrapperLookup registries) {
      Placed отметки = new Placed();
      NbtList список = tag.getList("cells", 12);

      for (int i = 0; i < список.size(); i++) {
         for (long к : ((NbtLongArray)список.get(i)).getLongArray()) {
            отметки.отметить(BlockPos.fromLong(к));
         }
      }

      for (long к : tag.getLongArray("grown")) {
         отметки.выросло.add(к);
      }

      return отметки;
   }
}
