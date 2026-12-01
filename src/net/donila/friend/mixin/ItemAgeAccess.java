package net.donila.friend.mixin;

import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemEntity.class)
public interface ItemAgeAccess {
   @Accessor("itemAge")
   void mcfriend$возраст(int var1);
}
