package net.donila.friend.place;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.minecraft.item.BlockItem;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class ЦелитсяВБорю {
   private ЦелитсяВБорю() {
   }

   public static void register() {
      UseBlockCallback.EVENT.register((UseBlockCallback)(игрок, мир, рука, куда) -> {
         if (!мир.isClient && мир instanceof ServerWorld сервер && игрок.getStackInHand(рука).getItem() instanceof BlockItem) {
            BlockPos клетка = сервер.getBlockState(куда.getBlockPos()).isReplaceable() ? куда.getBlockPos() : куда.getBlockPos().offset(куда.getSide());

            for (BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, new Box(клетка))) {
               боря.целишьсяВ(клетка);
            }

            return ActionResult.PASS;
         } else {
            return ActionResult.PASS;
         }
      });
      PlayerBlockBreakEvents.AFTER.register((After)(мир, игрок, где, что, блок) -> {
         if (мир instanceof ServerWorld сервер) {
            for (BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, new Box(где).expand(2.0))) {
               боря.сломалРядом(где);
            }
         }
      });
   }
}
