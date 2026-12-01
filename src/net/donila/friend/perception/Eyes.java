package net.donila.friend.perception;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.FriendEntity;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public final class Eyes {
   private static final int RADIUS = 6;
   private static final double FIELD_OF_VIEW = 0.5;
   private static final int MIN_LIGHT = 5;

   private Eyes() {
   }

   public static boolean isOre(BlockState state) {
      return state.isIn(ConventionalBlockTags.ORES);
   }

   public static Vec3d gaze(FriendEntity friend) {
      return friend.getRotationVector(friend.getPitch(), friend.getHeadYaw());
   }

   public static List<Eyes.Sighting> look(FriendEntity friend) {
      List<Eyes.Sighting> seen = new ArrayList<>();

      for (Eyes.Sighting sighting : inspect(friend)) {
         if (sighting.verdict() == Eyes.Verdict.SEEN) {
            seen.add(sighting);
         }
      }

      return seen;
   }

   public static List<Eyes.Sighting> inspect(FriendEntity friend) {
      World level = friend.getWorld();
      BlockPos center = friend.getBlockPos();
      Vec3d eye = friend.getEyePos();
      Vec3d look = gaze(friend);
      List<Eyes.Sighting> result = new ArrayList<>();

      for (BlockPos pos : BlockPos.iterate(center.add(-6, -6, -6), center.add(6, 6, 6))) {
         BlockState state = level.getBlockState(pos);
         if (isOre(state)) {
            BlockPos here = pos.toImmutable();
            Block block = state.getBlock();
            Vec3d target = Vec3d.ofCenter(here);
            double distance = eye.distanceTo(target);
            BlockPos air = exposedFace(level, here);
            if (air == null) {
               result.add(new Eyes.Sighting(here, block, Eyes.Verdict.BURIED, distance));
            } else {
               Vec3d toTarget = target.subtract(eye).normalize();
               if (look.dotProduct(toTarget) < 0.5) {
                  result.add(new Eyes.Sighting(here, block, Eyes.Verdict.OUT_OF_VIEW, distance));
               } else {
                  BlockHitResult hit = level.raycast(new RaycastContext(eye, target, ShapeType.COLLIDER, FluidHandling.NONE, friend));
                  if (hit.getType() != Type.BLOCK || !hit.getBlockPos().equals(here)) {
                     result.add(new Eyes.Sighting(here, block, Eyes.Verdict.BLOCKED, distance));
                  } else if (level.getLightLevel(air) < 5) {
                     result.add(new Eyes.Sighting(here, block, Eyes.Verdict.TOO_DARK, distance));
                  } else {
                     result.add(new Eyes.Sighting(here, block, Eyes.Verdict.SEEN, distance));
                  }
               }
            }
         }
      }

      return result;
   }

   private static BlockPos exposedFace(World level, BlockPos pos) {
      for (Direction dir : Direction.values()) {
         BlockPos side = pos.offset(dir);
         if (level.getBlockState(side).isAir()) {
            return side.toImmutable();
         }
      }

      return null;
   }

   public record Sighting(BlockPos pos, Block block, Eyes.Verdict verdict, double distance) {
   }

   public enum Verdict {
      SEEN,
      BURIED,
      OUT_OF_VIEW,
      BLOCKED,
      TOO_DARK;
   }
}
