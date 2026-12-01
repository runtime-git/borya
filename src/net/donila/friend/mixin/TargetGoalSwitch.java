package net.donila.friend.mixin;

import net.donila.friend.task.Enemies;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.TrackTargetGoal;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TrackTargetGoal.class)
public abstract class TargetGoalSwitch {
   @Shadow
   @Final
   protected MobEntity mob;
   @Unique
   private int mcfriend$проверял = -1073741824;

   @Inject(method = "shouldContinue", at = @At("HEAD"), cancellable = true)
   private void mcfriend$кБлижнему(CallbackInfoReturnable<Boolean> info) {
      if (this instanceof Enemies.Цель цель && цель.mcfriend$наИгрока() && !this.mob.getWorld().isClient && this.mob.age - this.mcfriend$проверял >= 10) {
         this.mcfriend$проверял = this.mob.age;
         LivingEntity сейчас = this.mob.getTarget();
         if (сейчас != null && Enemies.ближеДругой(this.mob, сейчас, цель.mcfriend$условия())) {
            info.setReturnValue(false);
         }
      }
   }
}
