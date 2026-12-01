package net.donila.friend.mixin;

import net.donila.friend.okno.ЧастицыОкну;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerWorld.class)
public abstract class ServerLevelToWindow {
   @Inject(method = "spawnParticles(Lnet/minecraft/particle/ParticleEffect;DDDIDDDD)I", at = @At("HEAD"))
   private void mcfriend$частицыОкну(
      ParticleEffect что, double x, double y, double z, int сколько, double dx, double dy, double dz, double скорость, CallbackInfoReturnable<Integer> ответ
   ) {
      ЧастицыОкну.частицы((ServerWorld)this, что, x, y, z, сколько, dx, dy, dz, скорость);
   }

   @Inject(method = "syncWorldEvent", at = @At("HEAD"))
   private void mcfriend$событиеОкну(@Nullable PlayerEntity кто, int вид, BlockPos где, int данные, CallbackInfo ответ) {
      ЧастицыОкну.событие((ServerWorld)this, вид, где, данные);
   }
}
