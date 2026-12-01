package net.donila.friend.move;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.world.BlockView;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public final class Flood implements Hazard {
   public static final int CLEAR = 3;
   public static final int COLD = 4;
   private static final int RADIUS = 8;
   private static final int AHEAD_TICKS = 40;
   public static final Flood NONE = new Flood(Map.of());
   private static final double[] TOLL = new double[]{10.0, 5.0, 2.0};
   private final Map<Long, Byte> levels;

   private Flood(Map<Long, Byte> levels) {
      this.levels = levels;
   }

   public boolean flowing() {
      return !this.levels.isEmpty();
   }

   public static Hazard wet(BlockView level) {
      return new Hazard() {
         @Override
         public int body(BlockPos feet) {
            return !Terrain.wet(level, feet) && !Terrain.wet(level, feet.up()) ? 4 : 0;
         }

         @Override
         public double toll(BlockPos feet, double walkCost) {
            return 0.0;
         }
      };
   }

   @Override
   public int body(BlockPos feet) {
      return Math.min(this.at(feet), this.at(feet.up()));
   }

   @Override
   public double toll(BlockPos feet, double walkCost) {
      int level = this.body(feet);
      return level >= 3 ? 0.0 : TOLL[level] * walkCost;
   }

   private int at(BlockPos pos) {
      Byte level = this.levels.get(pos.asLong());
      return level == null ? 4 : level;
   }

   public static Flood around(ServerWorld level, BlockPos centre) {
      List<BlockPos> flowing = new ArrayList<>();
      Mutable cell = new Mutable();
      int fromX = centre.getX() - 8 >> 4;
      int toX = centre.getX() + 8 >> 4;
      int fromY = centre.getY() - 8 >> 4;
      int toY = centre.getY() + 8 >> 4;
      int fromZ = centre.getZ() - 8 >> 4;
      int toZ = centre.getZ() + 8 >> 4;

      for (int sx = fromX; sx <= toX; sx++) {
         for (int sz = fromZ; sz <= toZ; sz++) {
            Chunk chunk = level.getChunkManager().getWorldChunk(sx, sz, false);
            if (chunk instanceof WorldChunk full) {
               for (int sy = fromY; sy <= toY; sy++) {
                  int index = full.sectionCoordToIndex(sy);
                  if (index >= 0 && index < full.getSectionArray().length) {
                     ChunkSection section = full.getSectionArray()[index];
                     if (section != null && !section.isEmpty() && section.hasAny(statex -> statex.getFluidState().isIn(FluidTags.WATER))) {
                        int baseX = ChunkSectionPos.getBlockCoord(sx);
                        int baseY = ChunkSectionPos.getBlockCoord(sy);
                        int baseZ = ChunkSectionPos.getBlockCoord(sz);

                        for (int y = 0; y < 16; y++) {
                           for (int z = 0; z < 16; z++) {
                              for (int x = 0; x < 16; x++) {
                                 FluidState fluid = section.getBlockState(x, y, z).getFluidState();
                                 if (fluid.isIn(FluidTags.WATER)) {
                                    cell.set(baseX + x, baseY + y, baseZ + z);
                                    if (Math.abs(cell.getX() - centre.getX()) <= 8
                                       && Math.abs(cell.getY() - centre.getY()) <= 8
                                       && Math.abs(cell.getZ() - centre.getZ()) <= 8
                                       && (
                                          level.getFluidTickScheduler().isQueued(cell, Fluids.WATER)
                                             || level.getFluidTickScheduler().isQueued(cell, Fluids.FLOWING_WATER)
                                       )
                                       && moves(level, cell, fluid)) {
                                       flowing.add(cell.toImmutable());
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      if (flowing.isEmpty()) {
         return NONE;
      }

      Map<Long, Byte> levels = new HashMap<>();
      List<BlockPos> wave = new ArrayList<>();

      for (BlockPos pos : flowing) {
         if (levels.put(pos.asLong(), (byte)0) == null) {
            wave.add(pos);
         }
      }

      spread(level, flowing, levels, wave);

      for (int step = 1; step <= 2 && !wave.isEmpty(); step++) {
         List<BlockPos> next = new ArrayList<>();

         for (BlockPos from : wave) {
            for (int ox = -1; ox <= 1; ox++) {
               for (int oy = -1; oy <= 1; oy++) {
                  for (int oz = -1; oz <= 1; oz++) {
                     BlockPos to = from.add(ox, oy, oz);
                     long key = to.asLong();
                     if (!levels.containsKey(key)) {
                        BlockState state = level.getBlockState(to);
                        if (state.getCollisionShape(level, to).isEmpty()) {
                           levels.put(key, (byte)step);
                           next.add(to);
                        }
                     }
                  }
               }
            }
         }

         wave = next;
      }

      return new Flood(levels);
   }

   private static void spread(ServerWorld level, List<BlockPos> flowing, Map<Long, Byte> levels, List<BlockPos> wave) {
      List<Flood.Flow> frontier = new ArrayList<>();

      for (BlockPos pos : flowing) {
         FluidState fluid = level.getFluidState(pos);
         frontier.add(new Flood.Flow(pos, fluid.isStill() ? 8 : fluid.getLevel(), fluid.isStill()));
      }

      for (int step = 0; step < 8 && !frontier.isEmpty(); step++) {
         List<Flood.Flow> next = new ArrayList<>();
         Iterator var17 = frontier.iterator();

         label52:
         while (true) {
            if (var17.hasNext()) {
               Flood.Flow flow = (Flood.Flow)var17.next();
               BlockPos below = flow.pos().down();
               boolean falls = holds(level, below);
               if (falls) {
                  reach(below, 8, levels, wave, next);
               }

               if (falls && !flow.source()) {
                  continue;
               }

               int left = flow.amount() - 1;
               if (left <= 0) {
                  continue;
               }

               Iterator var12 = Type.HORIZONTAL.iterator();

               while (true) {
                  if (!var12.hasNext()) {
                     continue label52;
                  }

                  Direction side = (Direction)var12.next();
                  BlockPos aside = flow.pos().offset(side);
                  if (holds(level, aside)) {
                     reach(aside, left, levels, wave, next);
                  }
               }
            }

            frontier = next;
            break;
         }
      }
   }

   private static void reach(BlockPos pos, int amount, Map<Long, Byte> levels, List<BlockPos> wave, List<Flood.Flow> next) {
      if (!levels.containsKey(pos.asLong())) {
         levels.put(pos.asLong(), (byte)0);
         wave.add(pos);
         next.add(new Flood.Flow(pos, amount, false));
      }
   }

   private static boolean moves(ServerWorld level, BlockPos pos, FluidState fluid) {
      if (holds(level, pos.down())) {
         return true;
      }

      if (!fluid.isStill() && fluid.getLevel() <= 1) {
         return false;
      }

      for (Direction side : Type.HORIZONTAL) {
         if (holds(level, pos.offset(side))) {
            return true;
         }
      }

      return false;
   }

   private static boolean holds(ServerWorld level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return state.getFluidState().isEmpty() && state.canBucketPlace(Fluids.WATER);
   }

   private record Flow(BlockPos pos, int amount, boolean source) {
   }
}
