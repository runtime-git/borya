package net.donila.friend.move;

import java.util.concurrent.CompletableFuture;
import net.minecraft.fluid.FluidState;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;

public final class Surface {
   public static final int NEAR = 48;
   private static final int FAR = 512;
   private static final int FAR_STEP = 16;
   static final int НЕБО_РЯДОМ = 6;

   private Surface() {
   }

   public static Surface.Exit find(ServerWorld level, BlockPos from) {
      Surface.Exit near = near(level, from);
      return near != null ? near : fromMap(level, from);
   }

   public static Surface.Exit near(ServerWorld level, BlockPos from) {
      Surface.Exit небо = небоРядом(level, from);
      if (небо != null) {
         return небо;
      }

      if (open(level, from.getX(), from.getZ(), from.getY())) {
         return new Surface.Exit(top(level, from.getX(), from.getZ()), "свой столб");
      }

      for (int d = 1; d <= 48; d++) {
         for (int dx = -d; dx <= d; dx++) {
            for (int dz = -d; dz <= d; dz++) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) == d) {
                  int x = from.getX() + dx;
                  int z = from.getZ() + dz;
                  if (level.getChunkManager().isChunkLoaded(x >> 4, z >> 4) && open(level, x, z, from.getY())) {
                     return new Surface.Exit(top(level, x, z), "сухой столб в " + d + " бл");
                  }
               }
            }
         }
      }

      return null;
   }

   private static Surface.Exit небоРядом(ServerWorld level, BlockPos from) {
      for (int d = 1; d <= 6; d++) {
         for (int dx = -d; dx <= d; dx++) {
            for (int dz = -d; dz <= d; dz++) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) == d) {
                  int x = from.getX() + dx;
                  int z = from.getZ() + dz;
                  if (level.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) {
                     for (int dy : new int[]{0, 1, -1}) {
                        BlockPos ноги = new BlockPos(x, from.getY() + dy, z);
                        if (outside(level, ноги) && Terrain.standable(level, ноги, 1.9)) {
                           return new Surface.Exit(ноги, "небо рядом в " + d + " бл");
                        }
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   public static CompletableFuture<Surface.Exit> farLater(ServerWorld level, BlockPos from) {
      BlockPos at = from.toImmutable();
      return CompletableFuture.supplyAsync(() -> fromMap(level, at), Util.getMainWorkerExecutor());
   }

   public static boolean outside(ServerWorld level, BlockPos feet) {
      return level.getFluidState(feet).isEmpty() && feet.getY() >= level.getSeaLevel() - 1
         ? feet.getY() >= level.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ())
         : false;
   }

   private static BlockPos top(ServerWorld level, int x, int z) {
      return new BlockPos(x, level.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
   }

   private static boolean open(ServerWorld level, int x, int z, int feetY) {
      int top = level.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z);
      if (!level.getFluidState(new BlockPos(x, top - 1, z)).isEmpty()) {
         return false;
      }

      for (int y = feetY + 1; y < top; y++) {
         BlockPos cell = new BlockPos(x, y, z);
         if (!level.getFluidState(cell).isEmpty()) {
            return false;
         }

         for (Direction side : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
            FluidState fluid = level.getFluidState(cell.offset(side));
            if (!fluid.isEmpty() && fluid.isStill()) {
               return false;
            }
         }
      }

      return true;
   }

   private static Surface.Exit fromMap(ServerWorld level, BlockPos from) {
      ServerChunkManager source = level.getChunkManager();
      ChunkGenerator generator = source.getChunkGenerator();
      NoiseConfig random = source.getNoiseConfig();
      int sea = level.getSeaLevel();

      for (int d = 64; d <= 512; d += 16) {
         BlockPos best = null;
         double bestGap = Double.MAX_VALUE;

         for (int dx = -d; dx <= d; dx += 16) {
            for (int dz = -d; dz <= d; dz += 16) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) == d) {
                  int x = from.getX() + dx;
                  int z = from.getZ() + dz;
                  int ground = generator.getHeight(x, z, Type.OCEAN_FLOOR_WG, level, random);
                  if (ground > sea) {
                     double gap = (double)dx * dx + (double)dz * dz;
                     if (gap < bestGap) {
                        bestGap = gap;
                        best = new BlockPos(x, ground, z);
                     }
                  }
               }
            }
         }

         if (best != null) {
            return new Surface.Exit(best, "суша по карте мира в " + d + " бл");
         }
      }

      return null;
   }

   public record Exit(BlockPos feet, String how) {
   }
}
