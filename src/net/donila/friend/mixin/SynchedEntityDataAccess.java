package net.donila.friend.mixin;

import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.DataTracker.Entry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(DataTracker.class)
public interface SynchedEntityDataAccess {
   @Accessor("entries")
   Entry<?>[] mcfriend$все();
}
