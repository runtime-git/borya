package net.donila.friend.mixin;

import net.donila.friend.home.Placed;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.ActionResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class BlockItemPlacing {
   @Inject(method = "place(Lnet/minecraft/item/ItemPlacementContext;)Lnet/minecraft/util/ActionResult;", at = @At("HEAD"))
   private void mcfriend$начал(ItemPlacementContext context, CallbackInfoReturnable<ActionResult> cir) {
      if (context.getPlayer() != null && !context.getWorld().isClient()) {
         Placed.ставитНачал();
      }
   }

   @Inject(method = "place(Lnet/minecraft/item/ItemPlacementContext;)Lnet/minecraft/util/ActionResult;", at = @At("RETURN"))
   private void mcfriend$кончил(ItemPlacementContext context, CallbackInfoReturnable<ActionResult> cir) {
      if (context.getPlayer() != null && !context.getWorld().isClient()) {
         Placed.ставитКончил();
      }
   }
}
