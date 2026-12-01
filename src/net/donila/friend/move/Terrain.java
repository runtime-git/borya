package net.donila.friend.move;

import net.minecraft.block.AbstractPressurePlateBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.InfestedBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.Direction.AxisDirection;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

public final class Terrain {
   private static final double FULL = 0.99;
   private static final double SHALLOW = 0.4;
   private static final double SIDEWAYS = 0.05;
   public static final int FALLING_STACK = 32;
   public static final double SLIPPERY = 0.61;
   private static final int CLIMB_COLUMN = 64;
   private static final int RANK_PLATE = 0;
   private static final int RANK_LEVER = 1;
   private static final int RANK_BUTTON = 2;
   private static final int RANK_NONE = 3;

   private Terrain() {
   }

   public static boolean passable(BlockView level, BlockPos pos) {
      return passable(level, pos, level.getBlockState(pos));
   }

   public static boolean passable(BlockView level, BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return true;
      } else if (state.isIn(BlockTags.CLIMBABLE)) {
         return true;
      } else if (burning(level, pos) || hurts(state)) {
         return false;
      } else if (litCampfire(state)) {
         return false;
      } else if (state.isOf(Blocks.STONE_PRESSURE_PLATE) && tntBelow(level, pos)) {
         return false;
      } else if (!wet(level, pos) && !state.getFluidState().isEmpty()) {
         return false;
      } else if (openableDoor(state)) {
         return true;
      } else {
         return openableGate(state) ? true : top(level, pos, state) < 0.99;
      }
   }

   public static boolean fits(BlockView level, BlockPos feet, double height) {
      return fits(level, feet, height, level.getBlockState(feet));
   }

   public static boolean fits(BlockView level, BlockPos feet, double height, BlockState state) {
      return litCampfire(state) ? false : enters(level, feet, footHeight(level, feet, state) + height, state);
   }

   public static boolean litCampfire(BlockState state) {
      return state.getBlock() instanceof CampfireBlock && (Boolean)state.get(CampfireBlock.LIT);
   }

   public static boolean enters(BlockView level, BlockPos feet, double head) {
      return enters(level, feet, head, level.getBlockState(feet));
   }

   public static boolean enters(BlockView level, BlockPos feet, double head, BlockState feetState) {
      if (!passable(level, feet, feetState)) {
         return false;
      }

      for (int y = feet.getY() + 1; y < head; y++) {
         BlockPos cell = new BlockPos(feet.getX(), y, feet.getZ());
         BlockState state = level.getBlockState(cell);
         if (hurts(state) || burning(level, cell)) {
            return false;
         }

         if (!wet(level, cell) && !state.getFluidState().isEmpty()) {
            return false;
         }

         if (!openableDoor(state) && !state.isIn(BlockTags.CLIMBABLE) && bottom(level, cell, state) < head - y) {
            return false;
         }
      }

      return true;
   }

   public static double footHeight(BlockView level, BlockPos feet) {
      return footHeight(level, feet, level.getBlockState(feet));
   }

   public static double footHeight(BlockView level, BlockPos feet, BlockState state) {
      double inside = top(level, feet, state);
      if (inside > 0.0 && inside < 0.99) {
         return feet.getY() + inside;
      }

      double under = top(level, feet.down());
      return under > 1.0 ? feet.getY() + (under - 1.0) : feet.getY();
   }

   public static boolean supported(BlockView level, BlockPos feet) {
      return supported(level, feet, level.getBlockState(feet));
   }

   public static boolean unknown(BlockState state) {
      return state.isOf(Blocks.BARRIER);
   }

   public static boolean supported(BlockView level, BlockPos feet, BlockState state) {
      return holds(level, feet, state) && top(level, feet, state) < 0.99
         ? !drowned(level, feet, state)
         : holds(level, feet.down()) && top(level, feet.down()) >= 0.99;
   }

   private static boolean drowned(BlockView level, BlockPos feet, BlockState state) {
      BlockPos above = feet.up();
      FluidState water = level.getFluidState(above);
      return !water.isIn(FluidTags.WATER) ? false : 1.0 + water.getHeight(level, above) - top(level, feet, state) > 0.4;
   }

   private static boolean holds(BlockView level, BlockPos pos) {
      return holds(level, pos, level.getBlockState(pos));
   }

   private static boolean holds(BlockView level, BlockPos pos, BlockState state) {
      if (unknown(state)) {
         return false;
      } else if (state.isAir() || hurts(state) || burns(state)) {
         return false;
      } else if (!wet(level, pos) && !state.getFluidState().isEmpty()) {
         return false;
      } else {
         return state.isIn(BlockTags.CLIMBABLE) ? false : top(level, pos, state) > 0.0;
      }
   }

   public static boolean clearBand(BlockView level, BlockPos column, double low, double high) {
      for (int y = (int)Math.floor(low); y <= (int)Math.floor(high); y++) {
         if (intrudes(level, new BlockPos(column.getX(), y, column.getZ()), low, high)) {
            return false;
         }
      }

      return true;
   }

   public static boolean intrudes(BlockView level, BlockPos cell, double low, double high) {
      BlockState state = level.getBlockState(cell);
      if (state.isAir()) {
         return false;
      } else if (hurts(state) || burning(level, cell)) {
         return true;
      } else if (!wet(level, cell) && !state.getFluidState().isEmpty()) {
         return true;
      } else {
         return state.isIn(BlockTags.CLIMBABLE) ? false : cell.getY() + bottom(level, cell, state) < high && cell.getY() + top(level, cell, state) > low;
      }
   }

   public static BlockPos footing(BlockView level, BlockPos pos, double height) {
      for (int drop = 0; drop <= 2; drop++) {
         BlockPos cell = pos.down(drop);
         if (standable(level, cell, height)) {
            return cell;
         }
      }

      return pos;
   }

   public static boolean standable(BlockView level, BlockPos feet, double height) {
      return standable(level, feet, height, level.getBlockState(feet));
   }

   public static boolean standable(BlockView level, BlockPos feet, double height, BlockState state) {
      if (climbable(state) && !hanging(level, feet)) {
         return fits(level, feet, height, state);
      } else if (wet(state)) {
         return !wet(level, feet.up())
            ? fits(level, feet, height, state)
            : Moves.ВОДА_ЧИНИТЬ && подСтруёй(level, feet, state) && fits(level, feet, height, state);
      } else {
         return fits(level, feet, height, state) && supported(level, feet, state);
      }
   }

   public static boolean подСтруёй(BlockView level, BlockPos feet, BlockState state) {
      FluidState тут = state.getFluidState();
      if (тут.isIn(FluidTags.WATER) && !тут.isStill()) {
         FluidState над = level.getFluidState(feet.up());
         if (над.isIn(FluidTags.WATER) && !над.isStill()) {
            BlockPos низ = feet.down();
            BlockState пол = level.getBlockState(низ);
            return !wet(пол) && holds(level, низ, пол) && top(level, низ, пол) >= 0.99;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean wet(BlockView level, BlockPos pos) {
      return level.getFluidState(pos).isIn(FluidTags.WATER);
   }

   public static boolean wet(BlockState state) {
      return state.getFluidState().isIn(FluidTags.WATER);
   }

   public static boolean flowing(BlockView level, BlockPos pos) {
      Vec3d flow = sweep(level, pos);
      return flow.x * flow.x + flow.z * flow.z > 0.0025000000000000005;
   }

   public static Vec3d sweep(BlockView level, BlockPos pos) {
      FluidState fluid = level.getFluidState(pos);
      if (fluid.isIn(FluidTags.WATER) && !fluid.isStill()) {
         Vec3d flow = fluid.getVelocity(level, pos);
         return new Vec3d(flow.x, 0.0, flow.z);
      } else {
         return Vec3d.ZERO;
      }
   }

   public static boolean burning(BlockView level, BlockPos pos) {
      return level.getFluidState(pos).isIn(FluidTags.LAVA);
   }

   public static boolean surface(BlockView level, BlockPos pos) {
      return wet(level, pos) && !wet(level, pos.up());
   }

   public static boolean pocket(BlockView level, BlockPos feet) {
      if (!(level.getBlockState(feet).getBlock() instanceof DoorBlock)) {
         return false;
      }

      if (wet(level, feet.up(2))) {
         return true;
      }

      int around = 0;

      for (Direction side : Type.HORIZONTAL) {
         if (wet(level, feet.offset(side))) {
            around++;
         }
      }

      return around >= 3;
   }

   public static boolean natural(BlockState state) {
      return state.isIn(BlockTags.DIRT)
         || state.isIn(BlockTags.SAND)
         || state.isIn(BlockTags.BASE_STONE_OVERWORLD)
         || state.isIn(BlockTags.BASE_STONE_NETHER)
         || state.isIn(BlockTags.LEAVES)
         || state.isIn(BlockTags.SNOW)
         || state.isOf(Blocks.GRAVEL)
         || state.isOf(Blocks.CLAY);
   }

   public static boolean leaky(BlockView level, BlockPos pos, BlockState state) {
      if (state.isOf(Blocks.ICE) || state.getBlock() instanceof InfestedBlock) {
         return true;
      }

      if (sides(level, pos)) {
         return true;
      }

      BlockPos up = pos.up();

      for (int i = 0; i < 32 && level.getBlockState(up).getBlock() instanceof FallingBlock; i++) {
         if (sides(level, up)) {
            return true;
         }

         up = up.up();
      }

      if (!(level.getBlockState(up).getBlock() instanceof DoorBlock)) {
         return leaks(level, up, true);
      }

      BlockPos top = up.up();
      return sides(level, up) || sides(level, top) || leaks(level, top.up(), true);
   }

   private static boolean sides(BlockView level, BlockPos pos) {
      return leaks(level, pos.east(), false) || leaks(level, pos.west(), false) || leaks(level, pos.south(), false) || leaks(level, pos.north(), false);
   }

   private static boolean leaks(BlockView level, BlockPos pos, boolean above) {
      BlockState state = level.getBlockState(pos);
      if (!above && state.getBlock() instanceof FallingBlock && FallingBlock.canFallThrough(level.getBlockState(pos.down()))) {
         return true;
      } else {
         FluidState fluid = state.getFluidState();
         if (fluid.isEmpty()) {
            return false;
         } else {
            return !above && !fluid.isStill() ? level.getFluidState(pos.down()).isEmpty() : true;
         }
      }
   }

   public static boolean climbable(BlockView level, BlockPos pos) {
      return climbable(level.getBlockState(pos));
   }

   public static boolean slippery(BlockView level, BlockPos feet) {
      return level.getBlockState(feet.down()).getBlock().getSlipperiness() > 0.61;
   }

   public static boolean climbable(BlockState state) {
      return state.isIn(BlockTags.CLIMBABLE);
   }

   public static boolean climbTop(BlockView level, BlockPos pos) {
      return climbSafe(level, pos) && !climbable(level, pos.up());
   }

   public static boolean climbFoot(BlockView level, BlockPos pos) {
      return climbSafe(level, pos) && !climbable(level, pos.down());
   }

   public static boolean climbSafe(BlockView level, BlockPos pos) {
      return climbable(level, pos) && !hanging(level, pos);
   }

   public static boolean hanging(BlockView level, BlockPos pos) {
      BlockPos foot = pos;

      for (int i = 0; i < 64 && climbable(level, foot.down()); i++) {
         foot = foot.down();
      }

      for (int depth = 0; depth <= 3; depth++) {
         BlockPos feet = foot.down(depth);
         BlockState state = level.getBlockState(feet);
         if (wet(state) || supported(level, feet, state)) {
            return false;
         }
      }

      return true;
   }

   public static BlockPos support(BlockView level, BlockPos feet) {
      return holds(level, feet) ? feet : feet.down();
   }

   public static double edgeHeight(BlockView level, BlockPos pos, Direction from) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return 0.0;
      }

      VoxelShape shape = state.getCollisionShape(level, pos);
      if (shape.isEmpty()) {
         return 0.0;
      }

      double highest = 0.0;
      boolean reaches = false;

      for (Box box : shape.getBoundingBoxes()) {
         if (touches(box, from)) {
            reaches = true;
            highest = Math.max(highest, box.maxY);
         }
      }

      return reaches ? highest : shape.getMax(Axis.Y);
   }

   public static double supportReach(BlockView level, BlockPos pos, double ux, double uz, double top) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return 0.0;
      }

      VoxelShape shape = state.getCollisionShape(level, pos);
      if (shape.isEmpty()) {
         return 0.0;
      }

      double furthest = 0.0;

      for (Box box : shape.getBoundingBoxes()) {
         if (!(box.maxY < top - 1.0E-4)) {
            double x = (ux > 0.0 ? box.maxX : box.minX) - 0.5;
            double z = (uz > 0.0 ? box.maxZ : box.minZ) - 0.5;
            furthest = Math.max(furthest, x * ux + z * uz);
         }
      }

      return furthest;
   }

   public static double footingReach(BlockView level, BlockPos feet, double ux, double uz) {
      BlockPos stands = support(level, feet);
      double top = footHeight(level, feet) - stands.getY();
      return supportReach(level, stands, ux, uz, top);
   }

   public static double supportReach(BlockView level, BlockPos pos, double ux, double uz) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return 0.0;
      }

      VoxelShape shape = state.getCollisionShape(level, pos);
      return shape.isEmpty() ? 0.0 : supportReach(level, pos, ux, uz, shape.getMax(Axis.Y));
   }

   private static boolean touches(Box box, Direction side) {
      double edge = 1.0E-4;

      return switch (side) {
         case NORTH -> box.minZ <= edge;
         case SOUTH -> box.maxZ >= 1.0 - edge;
         case WEST -> box.minX <= edge;
         case EAST -> box.maxX >= 1.0 - edge;
         default -> true;
      };
   }

   static double top(BlockView level, BlockPos pos) {
      return top(level, pos, level.getBlockState(pos));
   }

   private static double top(BlockView level, BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return 0.0;
      }

      VoxelShape shape = state.getCollisionShape(level, pos);
      return shape.isEmpty() ? 0.0 : shape.getMax(Axis.Y);
   }

   private static double bottom(BlockView level, BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return Double.MAX_VALUE;
      }

      VoxelShape shape = state.getCollisionShape(level, pos);
      return shape.isEmpty() ? Double.MAX_VALUE : shape.getMin(Axis.Y);
   }

   public static boolean openableDoor(BlockState state) {
      return state.getBlock() instanceof DoorBlock && DoorBlock.canOpenByHand(state);
   }

   public static boolean door(BlockView level, BlockPos pos) {
      return level.getBlockState(pos).getBlock() instanceof DoorBlock;
   }

   public static boolean openableGate(BlockState state) {
      return state.getBlock() instanceof FenceGateBlock;
   }

   public static boolean shutGate(BlockView level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return openableGate(state) && !(Boolean)state.get(FenceGateBlock.OPEN);
   }

   public static BlockPos mechPos(BlockView level, BlockPos door, BlockPos from) {
      if (!door(level, door)) {
         return null;
      }

      BlockPos found = null;
      int best = 3;

      for (int dy = 0; dy <= 1; dy++) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               if (dx != 0 || dz != 0) {
                  BlockPos cell = door.add(dx, dy, dz);
                  if (onSide(cell, from)) {
                     int rank = rank(level.getBlockState(cell));
                     if ((rank != 0 || cell.equals(from)) && rank < best) {
                        best = rank;
                        found = cell;
                     }
                  }
               }
            }
         }
      }

      return found;
   }

   private static int rank(BlockState state) {
      if (state.getBlock() instanceof AbstractPressurePlateBlock) {
         return 0;
      } else if (state.getBlock() instanceof LeverBlock) {
         return 1;
      } else {
         return state.getBlock() instanceof ButtonBlock ? 2 : 3;
      }
   }

   public static boolean tntBelow(BlockView level, BlockPos plate) {
      for (int dy = 1; dy <= 3; dy++) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               if (level.getBlockState(plate.add(dx, -dy, dz)).isOf(Blocks.TNT)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public static boolean plate(BlockState state) {
      return state.getBlock() instanceof AbstractPressurePlateBlock;
   }

   private static boolean onSide(BlockPos mech, BlockPos from) {
      int dy = mech.getY() - from.getY();
      return Math.abs(mech.getX() - from.getX()) <= 1 && Math.abs(mech.getZ() - from.getZ()) <= 1 && dy >= 0 && dy <= 1;
   }

   public static boolean mechNear(BlockView level, BlockPos door) {
      if (!door(level, door)) {
         return false;
      }

      for (int dy = 0; dy <= 1; dy++) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               if ((dx != 0 || dz != 0) && mechanism(level.getBlockState(door.add(dx, dy, dz)))) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public static boolean mechanism(BlockState state) {
      return state.getBlock() instanceof AbstractPressurePlateBlock || state.getBlock() instanceof ButtonBlock || state.getBlock() instanceof LeverBlock;
   }

   public static BlockPos doorTwin(BlockView level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (!(state.getBlock() instanceof DoorBlock)) {
         return null;
      } else {
         return state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down();
      }
   }

   public static boolean shut(BlockState state) {
      return state.getBlock() instanceof DoorBlock && !(Boolean)state.get(DoorBlock.OPEN);
   }

   public static boolean doorBars(BlockView level, BlockPos cell, Direction side, boolean entering, double width) {
      BlockState state = level.getBlockState(cell);
      if (!(state.getBlock() instanceof DoorBlock)) {
         return false;
      } else {
         VoxelShape shape = state.getCollisionShape(level, cell);
         if (shape.isEmpty()) {
            return false;
         } else {
            double half = width / 2.0;
            Axis aside = side.rotateYClockwise().getAxis();
            if (!(shape.getMax(aside) <= 0.5 - half) && !(shape.getMin(aside) >= 0.5 + half)) {
               Axis along = side.getAxis();
               boolean forward = side.getDirection() == AxisDirection.POSITIVE;
               boolean low = entering == forward;
               double from = low ? 0.0 : 0.5 - half;
               double to = low ? 0.5 + half : 1.0;
               return shape.getMax(along) > from && shape.getMin(along) < to;
            } else {
               return false;
            }
         }
      }
   }

   public static boolean narrow(BlockView level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return false;
      }

      VoxelShape shape = state.getCollisionShape(level, pos);
      if (shape.isEmpty()) {
         return false;
      }

      double wide = shape.getMax(Axis.X) - shape.getMin(Axis.X);
      double deep = shape.getMax(Axis.Z) - shape.getMin(Axis.Z);
      return Math.min(wide, deep) < 0.5;
   }

   public static boolean uneven(BlockView level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return false;
      }

      VoxelShape shape = state.getCollisionShape(level, pos);
      if (shape.isEmpty()) {
         return false;
      }

      double high = shape.getMax(Axis.Y);

      for (Box part : shape.getBoundingBoxes()) {
         if (part.maxY < high - 1.0E-6) {
            return true;
         }
      }

      return false;
   }

   private static boolean hurts(BlockState state) {
      return state.isOf(Blocks.COBWEB)
         || state.isOf(Blocks.BIG_DRIPLEAF)
         || state.isOf(Blocks.SWEET_BERRY_BUSH)
         || state.isOf(Blocks.POWDER_SNOW)
         || state.isOf(Blocks.FIRE)
         || state.isOf(Blocks.SOUL_FIRE)
         || state.isOf(Blocks.END_PORTAL)
         || state.isOf(Blocks.NETHER_PORTAL)
         || state.isOf(Blocks.BUBBLE_COLUMN)
         || state.isOf(Blocks.POINTED_DRIPSTONE);
   }

   public static boolean ранит(BlockView level, BlockPos cell) {
      BlockState state = level.getBlockState(cell);
      return !state.isAir() && (hurts(state) || burning(level, cell));
   }

   private static boolean burns(BlockState state) {
      return state.isOf(Blocks.MAGMA_BLOCK)
         || state.isOf(Blocks.CAMPFIRE)
         || state.isOf(Blocks.SOUL_CAMPFIRE)
         || state.isOf(Blocks.CACTUS)
         || state.isOf(Blocks.HONEY_BLOCK);
   }
}
