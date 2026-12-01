package net.donila.friend.mixin;

import java.util.List;
import net.donila.friend.home.NightSkip;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.world.SleepManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerWorld.class)
public abstract class SkipNightWithBorya {
   @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/SleepManager;canResetTime(ILjava/util/List;)Z"))
   private boolean mcfriend$иБоряСпит(SleepManager статус, int процент, List<ServerPlayerEntity> игроки) {
      boolean игрокиСпят = статус.canResetTime(процент, игроки);
      boolean боряСпит = NightSkip.можно((ServerWorld)this);
      return игрокиСпят && боряСпит;
   }
}
