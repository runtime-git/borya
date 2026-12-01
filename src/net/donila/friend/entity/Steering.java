package net.donila.friend.entity;

import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.ai.control.MoveControl.State;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;

final class Steering extends MoveControl {
   private boolean свойХод;

   Steering(MobEntity mob) {
      super(mob);
   }

   void ходом(float вперёд, float вбок, double скорость) {
      this.forwardMovement = вперёд;
      this.sidewaysMovement = вбок;
      this.speed = скорость;
      this.state = State.STRAFE;
      this.свойХод = true;
   }

   public void moveTo(double x, double y, double z, double speed) {
      super.moveTo(x, y, z, speed);
      if (this.afloat()) {
         this.state = State.MOVE_TO;
      }
   }

   public void tick() {
      if (this.state == State.JUMPING && this.afloat()) {
         this.state = State.WAIT;
      }

      Hop hop = this.entity.getJumpControl() instanceof Hop own ? own : null;
      boolean ours = hop != null && hop.pressed();
      boolean moving = this.state == State.MOVE_TO;
      boolean вбок = this.state == State.STRAFE;
      if (вбок && this.свойХод) {
         this.entity.setMovementSpeed((float)(this.speed * this.entity.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED)));
         this.entity.setForwardSpeed(this.forwardMovement);
         this.entity.setSidewaysSpeed(this.sidewaysMovement);
         this.state = State.WAIT;
      } else {
         super.tick();
      }

      this.свойХод = false;
      if (!вбок) {
         this.entity.setSidewaysSpeed(0.0F);
      }

      if (hop != null && moving && !ours && this.state == State.JUMPING && Hop.needless(this.entity, this.targetY)) {
         hop.release();
         this.state = State.MOVE_TO;
      }
   }

   private boolean afloat() {
      return this.entity.isTouchingWater() || this.entity.isInLava() || this.entity.isClimbing();
   }
}
