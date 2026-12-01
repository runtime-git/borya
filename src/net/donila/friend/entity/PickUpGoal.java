package net.donila.friend.entity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.Goal.Control;
import net.minecraft.util.math.Box;

public class PickUpGoal extends Goal {
   private static final double SEARCH_RANGE = 10.0;
   private static final double GRAB_RANGE = 3.2;
   private static final int GIVE_UP_TICKS = 100;
   private static final int CANDIDATES = 3;
   private final FriendEntity friend;
   private ItemEntity target;
   private int walkedTicks;
   private int failedMoves;

   public PickUpGoal(FriendEntity friend) {
      this.friend = friend;
      this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
   }

   public boolean canStart() {
      this.target = this.nearest();
      return this.target != null;
   }

   public boolean shouldContinue() {
      return this.target != null && this.target.isAlive() && !this.target.isRemoved() && this.walkedTicks < 100;
   }

   public void start() {
      this.walkedTicks = 0;
      this.failedMoves = 0;
   }

   public void stop() {
      this.target = null;
      this.friend.getNavigation().stop();
   }

   public boolean shouldRunEveryTick() {
      return true;
   }

   public void tick() {
      if (this.target != null) {
         this.friend.getLookControl().lookAt(this.target, 30.0F, 30.0F);
         if (this.friend.squaredDistanceTo(this.target) <= 10.240000000000002) {
            this.friend.collect(this.target);
            this.target = null;
         } else {
            this.walkedTicks++;
            if (this.friend.getNavigation().isNearPathStartPos()) {
               this.target = null;
            } else if (this.friend.getNavigation().isIdle()) {
               if (!this.friend.getNavigation().startMovingTo(this.target, 1.1) && ++this.failedMoves > 3) {
                  this.target = null;
               }
            }
         }
      }
   }

   private ItemEntity nearest() {
      Box around = this.friend.getBoundingBox().expand(10.0, 4.0, 10.0);
      List<ItemEntity> items = this.friend
         .getWorld()
         .getEntitiesByClass(
            ItemEntity.class,
            around,
            itemx -> itemx.isAlive() && !itemx.cannotPickup() && !itemx.getStack().isEmpty() && this.friend.canGather(itemx.getStack())
         );
      items.sort(Comparator.comparingDouble(this.friend::squaredDistanceTo));
      int checked = 0;

      for (ItemEntity item : items) {
         if (checked++ >= 3) {
            break;
         }

         if (this.friend.canWalkTo(item.getBlockPos())) {
            return item;
         }
      }

      return null;
   }
}
