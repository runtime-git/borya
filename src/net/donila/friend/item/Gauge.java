package net.donila.friend.item;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.debug.JumpTest;
import net.donila.friend.debug.SpeedTest;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Item.Settings;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class Gauge extends Item {
   private static final Map<UUID, BlockPos> STARTS = new HashMap<>();
   private static final Map<UUID, BlockPos> FINISHES = new HashMap<>();

   public Gauge(Settings properties) {
      super(properties);
   }

   public ActionResult useOnBlock(ItemUsageContext context) {
      if (context.getWorld().isClient) {
         return ActionResult.SUCCESS;
      } else if (context.getPlayer() instanceof ServerPlayerEntity player) {
         BlockPos var4 = Terrain.footing(context.getWorld(), context.getBlockPos().offset(context.getSide()), 1.8);
         return player.isSneaking() ? this.begin(player) : this.mark(player, var4);
      } else {
         return ActionResult.PASS;
      }
   }

   private ActionResult mark(PlayerEntity player, BlockPos spot) {
      UUID id = player.getUuid();
      if (STARTS.get(id) == null) {
         STARTS.put(id, spot);
         FINISHES.remove(id);
         say(player, "Старт: " + spot.toShortString() + ". Теперь ткни в конец");
         return ActionResult.CONSUME;
      } else if (FINISHES.get(id) == null) {
         FINISHES.put(id, spot);
         double length = Math.sqrt(STARTS.get(id).getSquaredDistance(spot));
         say(player, "Финиш: " + spot.toShortString() + ", длина " + String.format("%.0f", length) + " бл. Шифт — поехали");
         return ActionResult.CONSUME;
      } else {
         STARTS.put(id, spot);
         FINISHES.remove(id);
         say(player, "Начинаю заново. Старт: " + spot.toShortString());
         return ActionResult.CONSUME;
      }
   }

   private ActionResult begin(ServerPlayerEntity player) {
      if (SpeedTest.running()) {
         SpeedTest.stop();
         say(player, "Прежний замер оборван");
         return ActionResult.CONSUME;
      } else {
         BlockPos start = STARTS.get(player.getUuid());
         BlockPos finish = FINISHES.get(player.getUuid());
         if (start != null && finish != null) {
            SpeedTest.start(player, start, finish);
            return ActionResult.CONSUME;
         } else {
            say(player, "Нужны обе точки: ткни в начало, потом в конец");
            return ActionResult.FAIL;
         }
      }
   }

   public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
      ItemStack held = user.getStackInHand(hand);
      if (!world.isClient && user instanceof ServerPlayerEntity server) {
         if (user.isSneaking()) {
            WalkerEntity.tracing = !WalkerEntity.tracing;
            say(user, WalkerEntity.tracing ? "След включён — теперь каждый тик пишется в лог" : "След выключен");
            return TypedActionResult.consume(held);
         } else if (JumpTest.running()) {
            JumpTest.stop();
            say(user, "Прежний замер прыжка оборван");
            return TypedActionResult.consume(held);
         } else {
            BlockPos start = STARTS.get(user.getUuid());
            BlockPos line = FINISHES.get(user.getUuid());
            if (start != null && line != null) {
               JumpTest.start(server, start, line);
               return TypedActionResult.consume(held);
            } else {
               say(user, "Нужны обе точки: начало разбега и черта, с которой прыгать");
               return TypedActionResult.fail(held);
            }
         }
      } else {
         return TypedActionResult.success(held);
      }
   }

   private static void say(PlayerEntity player, String text) {
      player.sendMessage(Text.literal("[мерка] " + text), true);
   }
}
