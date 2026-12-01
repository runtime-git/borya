package net.donila.friend.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LookAtEntityGoal.class)
public interface LookAtPlayerGoalAccess {
   @Accessor("targetType")
   Class<? extends LivingEntity> mcfriend$наКого();

   @Accessor("range")
   float mcfriend$докуда();

   @Accessor("chance")
   float mcfriend$часто();

   @Accessor("lookForward")
   boolean mcfriend$толькоВбок();
}
