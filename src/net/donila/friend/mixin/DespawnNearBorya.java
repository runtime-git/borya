package net.donila.friend.mixin;

import net.donila.friend.entity.ЗлыеВокругБори;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MobEntity.class)
public abstract class DespawnNearBorya {
   @Redirect(method = "checkDespawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;squaredDistanceTo(Lnet/minecraft/entity/Entity;)D"))
   private double mcfriend$иДоБори(Entity игрок, Entity я) {
      return ЗлыеВокругБори.ближе(игрок.squaredDistanceTo(я), я.getWorld(), я.getX(), я.getY(), я.getZ());
   }
}
