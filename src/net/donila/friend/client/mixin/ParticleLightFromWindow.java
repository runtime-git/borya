package net.donila.friend.client.mixin;

import net.donila.friend.client.okno.МирКопия;
import net.donila.friend.client.okno.ОкноБориScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(Particle.class)
public abstract class ParticleLightFromWindow {
   @Shadow
   protected double x;
   @Shadow
   protected double y;
   @Shadow
   protected double z;
   @Shadow
   @Final
   protected ClientWorld world;

   @Inject(method = "getBrightness", at = @At("HEAD"), cancellable = true)
   private void mcfriend$светОкна(float доля, CallbackInfoReturnable<Integer> ответ) {
      if (MinecraftClient.getInstance().currentScreen instanceof ОкноБориScreen) {
         BlockPos где = BlockPos.ofFloored(this.x, this.y, this.z);
         if (!this.world.isChunkLoaded(где) && МирКопия.ОН.есть(где)) {
            ответ.setReturnValue(WorldRenderer.getLightmapCoordinates(МирКопия.ОН, где));
         }
      }
   }
}
