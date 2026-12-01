package net.donila.friend.mixin;

import net.minecraft.entity.ExperienceOrbEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ExperienceOrbEntity.class)
public interface OrbAccess {
   @Accessor("amount")
   @Mutable
   void mcfriend$опыт(int var1);
}
