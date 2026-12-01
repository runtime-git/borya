package net.donila.friend.place;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

public final class Watch {
   private static final List<Watch.Pending> waiting = new ArrayList<>();

   private Watch() {
   }

   public static void register() {
      UseBlockCallback.EVENT.register((UseBlockCallback)(player, level, hand, hit) -> {
         if (!level.isClient && level instanceof ServerWorld server) {
            ItemStack held = player.getStackInHand(hand);
            if (held.getItem() instanceof BlockItem item && item.getBlock() instanceof BlockEntityProvider) {
               watch(server, hit.getBlockPos(), player);
               watch(server, hit.getBlockPos().offset(hit.getSide()), player);
               return ActionResult.PASS;
            } else {
               return ActionResult.PASS;
            }
         } else {
            return ActionResult.PASS;
         }
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> look());
   }

   private static void watch(ServerWorld level, BlockPos where, PlayerEntity who) {
      if (box(level, where) == null) {
         waiting.add(new Watch.Pending(level, where.toImmutable(), who));
      }
   }

   private static void look() {
      if (!waiting.isEmpty()) {
         for (Watch.Pending one : waiting) {
            if (box(one.level(), one.where()) != null) {
               Book.of(one.level()).own(one.where(), Book.Whose.OWN);
               McFriend.LOGGER.info("Места: {} поставил ящик в {} — теперь он хозяйский", one.who().getName().getString(), one.where().toShortString());
            }
         }

         waiting.clear();
      }
   }

   private static Inventory box(ServerWorld level, BlockPos where) {
      return level.getBlockEntity(where) instanceof Inventory container ? container : null;
   }

   private record Pending(ServerWorld level, BlockPos where, PlayerEntity who) {
   }
}
