package net.donila.friend.move;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

public final class Campfires implements Hazard {
   private final BlockView level;

   public Campfires(BlockView level) {
      this.level = level;
   }

   @Override
   public int body(BlockPos feet) {
      return !Terrain.litCampfire(this.level.getBlockState(feet)) && !Terrain.litCampfire(this.level.getBlockState(feet.up())) ? 1 : 0;
   }

   @Override
   public double toll(BlockPos feet, double walkCost) {
      return 0.0;
   }
}
