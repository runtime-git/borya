package net.donila.friend.entity;

import java.util.EnumSet;
import net.minecraft.entity.ai.FuzzyTargeting;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.Goal.Control;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class SearchGoal extends Goal {
   private static final int RANGE_H = 12;
   private static final int RANGE_V = 5;
   private static final int WALK_BEFORE_PAUSE = 160;
   private static final int TURN_STEPS = 5;
   private static final float TURN_SPEED = 7.0F;
   private static final float HEAD_SIDE = 60.0F;
   private final FriendEntity friend;
   private Vec3d destination;
   private int walkTicks;
   private boolean pausing;
   private int turnStep;
   private float wantedBodyYaw;
   private int holdTicks;
   private float headOffset;
   private float headPitch;
   private int aimTicks;
   private boolean looked;

   public SearchGoal(FriendEntity friend) {
      this.friend = friend;
      this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
   }

   public boolean canStart() {
      return this.friend.isWorking() && this.friend.getMiningTarget() == null;
   }

   public boolean shouldContinue() {
      return this.canStart();
   }

   public boolean shouldRunEveryTick() {
      return true;
   }

   public void start() {
      this.pausing = false;
      this.walkTicks = 0;
      this.aimTicks = 0;
      this.headOffset = 0.0F;
      this.headPitch = 10.0F;
      this.pickDestination();
   }

   public void stop() {
      this.friend.getNavigation().stop();
      this.destination = null;
   }

   public void tick() {
      if (this.pausing) {
         this.lookAround();
      } else {
         this.walk();
      }

      this.holdGaze();
   }

   private void walk() {
      this.walkTicks++;
      if ((this.destination == null || this.friend.getNavigation().isIdle()) && !this.pickDestination()) {
         this.beginLookAround();
      } else if (this.walkTicks > 160) {
         this.beginLookAround();
      } else {
         if (--this.aimTicks <= 0) {
            this.headOffset = (this.friend.getRandom().nextFloat() - 0.5F) * 2.0F * 60.0F;
            this.headPitch = tilt(this.friend);
            this.aimTicks = 12 + this.friend.getRandom().nextInt(10);
            this.looked = false;
         }
      }
   }

   private boolean pickDestination() {
      Vec3d pos = FuzzyTargeting.find(this.friend, 12, 5);
      if (pos == null) {
         pos = FuzzyTargeting.find(this.friend, 4, 2);
      }

      if (pos == null) {
         this.destination = null;
         return false;
      } else {
         this.destination = pos;
         this.friend.getNavigation().startMovingTo(pos.x, pos.y, pos.z, 1.0);
         return true;
      }
   }

   private void beginLookAround() {
      this.pausing = true;
      this.turnStep = 0;
      this.holdTicks = 0;
      this.headOffset = 0.0F;
      this.friend.getNavigation().stop();
      this.nextTurn();
   }

   private void lookAround() {
      float current = this.friend.getYaw();
      float diff = MathHelper.subtractAngles(current, this.wantedBodyYaw);
      if (Math.abs(diff) > 2.0F) {
         float next = current + MathHelper.clamp(diff, -7.0F, 7.0F);
         this.friend.setYaw(next);
         this.friend.setBodyYaw(next);
         this.looked = false;
      } else if (--this.holdTicks <= 0) {
         this.turnStep++;
         if (this.turnStep >= 5) {
            this.walkTicks = 0;
            this.aimTicks = 0;
            if (this.pickDestination()) {
               this.pausing = false;
            } else {
               this.turnStep = 0;
            }
         } else {
            this.nextTurn();
         }
      }
   }

   private void nextTurn() {
      float jitter = (this.friend.getRandom().nextFloat() - 0.5F) * 24.0F;
      this.wantedBodyYaw = this.friend.getYaw() + 72.0F + jitter;
      this.headPitch = tilt(this.friend);
      this.holdTicks = 8 + this.friend.getRandom().nextInt(8);
      this.looked = false;
   }

   private static float tilt(FriendEntity friend) {
      return switch (friend.getRandom().nextInt(4)) {
         case 0 -> -8.0F;
         case 1 -> 30.0F;
         default -> 14.0F;
      };
   }

   private void holdGaze() {
      float yaw = this.friend.getYaw() + this.headOffset;
      double radYaw = Math.toRadians(yaw);
      double radPitch = Math.toRadians(this.headPitch);
      double horizontal = Math.cos(radPitch);
      Vec3d eye = this.friend.getEyePos();
      this.friend
         .getLookControl()
         .lookAt(eye.x - Math.sin(radYaw) * horizontal * 8.0, eye.y - Math.sin(radPitch) * 8.0, eye.z + Math.cos(radYaw) * horizontal * 8.0);
      if (!this.looked) {
         float actual = MathHelper.subtractAngles(this.friend.getHeadYaw(), yaw);
         if (Math.abs(actual) < 12.0F) {
            this.looked = true;
            this.friend.requestLook();
         }
      }
   }
}
