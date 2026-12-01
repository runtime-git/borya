package net.donila.friend.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Environment(EnvType.CLIENT)
@Mixin(InGameHud.class)
public interface GuiTexts {
   @Accessor("heldItemTooltipFade")
   int mcfriend$таймерИмени();

   @Accessor("currentStack")
   ItemStack mcfriend$предметИмени();

   @Accessor("overlayRemaining")
   int mcfriend$таймерСтроки();
}
