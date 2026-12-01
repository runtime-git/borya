package net.donila.friend.mixin;

import net.donila.friend.task.Enemies;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.sound.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public abstract class MobVoice implements Enemies.Голос {
   @Unique
   private long mcfriend$звучал = Long.MIN_VALUE;

   @Shadow
   protected abstract SoundEvent getAmbientSound();

   @Inject(method = "playAmbientSound", at = @At("HEAD"))
   private void mcfriend$подалГолос(CallbackInfo info) {
      MobEntity сам = (MobEntity)this;
      if (!сам.getWorld().isClient && !сам.isSilent() && this.getAmbientSound() != null) {
         this.mcfriend$звучал = сам.getWorld().getTime();
      }
   }

   @Inject(method = "playHurtSound", at = @At("HEAD"))
   private void mcfriend$крикнул(DamageSource откуда, CallbackInfo info) {
      MobEntity сам = (MobEntity)this;
      if (!сам.getWorld().isClient && !сам.isSilent()) {
         this.mcfriend$звучал = сам.getWorld().getTime();
      }
   }

   @Override
   public long mcfriend$звучал() {
      return this.mcfriend$звучал;
   }
}
