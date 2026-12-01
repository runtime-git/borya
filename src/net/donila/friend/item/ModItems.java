package net.donila.friend.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.Slice;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Terrain;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Item.Settings;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public class ModItems {
   public static final Item WAND = (Item)Registry.register(Registries.ITEM, McFriend.id("wand"), new ModItems.Wand(new Settings().maxCount(1)));
   private static final RegistryKey<ItemGroup> TOOLS = RegistryKey.of(RegistryKeys.ITEM_GROUP, Identifier.ofVanilla("tools_and_utilities"));
   public static final Item MARKER = (Item)Registry.register(Registries.ITEM, McFriend.id("marker"), new Marker(new Settings().maxCount(1)));
   public static final Item GAUGE = (Item)Registry.register(Registries.ITEM, McFriend.id("gauge"), new Gauge(new Settings().maxCount(1)));
   public static final Item CHISEL = (Item)Registry.register(Registries.ITEM, McFriend.id("chisel"), new Chisel(new Settings().maxCount(1)));
   public static final Item FRAME = (Item)Registry.register(Registries.ITEM, McFriend.id("frame"), new Frame(new Settings().maxCount(1)));
   public static final Item STAMP = (Item)Registry.register(Registries.ITEM, McFriend.id("stamp"), new Stamp(new Settings().maxCount(1)));
   public static final Item CALL = (Item)Registry.register(Registries.ITEM, McFriend.id("call"), new Call(new Settings().maxCount(1)));
   public static final Item EXIT = (Item)Registry.register(Registries.ITEM, McFriend.id("exit"), new Exit(new Settings().maxCount(1)));
   public static final Item RECORDER = (Item)Registry.register(Registries.ITEM, McFriend.id("recorder"), new Recorder(new Settings().maxCount(1)));

   public static void register() {
      ItemGroupEvents.modifyEntriesEvent(TOOLS).register((ModifyEntries)entries -> {
         entries.add(WAND);
         entries.add(MARKER);
         entries.add(GAUGE);
         entries.add(CHISEL);
         entries.add(CALL);
         entries.add(EXIT);
         entries.add(RECORDER);
         entries.add(STAMP);
         entries.add(FRAME);
      });
   }

   public static class Wand extends Item {
      private static final double SEARCH = 256.0;
      private static final int LOG_MOVES = 80;
      private static final Map<UUID, BlockPos> STARTS = new HashMap<>();
      private static final Map<UUID, ModItems.Wand.Plan> PLANS = new HashMap<>();
      private static float millis;
      private static int cells;

      public static BlockPos[] lastPair(PlayerEntity player) {
         ModItems.Wand.Plan plan = PLANS.get(player.getUuid());
         return plan == null ? null : new BlockPos[]{plan.from(), plan.to()};
      }

      public static void watchTools(MinecraftServer server) {
         for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ModItems.Wand.Plan plan = PLANS.get(player.getUuid());
            if (plan != null) {
               ItemStack now = player.getOffHandStack();
               double mining = player.getAttributeValue(EntityAttributes.PLAYER_MINING_EFFICIENCY);
               if (now.getItem() != plan.tool() || !(Math.abs(mining - plan.mining()) < 1.0E-6)) {
                  replan(player, plan.from(), plan.to());
               }
            }
         }
      }

      private static void replan(ServerPlayerEntity player, BlockPos from, BlockPos to) {
         long began = System.nanoTime();
         ModItems.Wand.Found found = plan(player, from, to);
         double ms = (System.nanoTime() - began) / 1000000.0;
         Route route = found.route();
         remember(player, from, to);
         draw(player, from, to, route);
         ItemStack tool = player.getOffHandStack();
         player.sendMessage(
            Text.literal(
               String.format(
                  "[%s · %s] %d ходов, цена %.0f тиков",
                  tool.isEmpty() ? "рукой" : tool.getName().getString(),
                  found.run() ? "бегом" : "шагом",
                  route.size(),
                  route.cost()
               )
            ),
            true
         );
         McFriend.LOGGER
            .info(
               "Указка: переложила маршрут под «{}» {} — {} ходов, цена {}, {} мс",
               new Object[]{
                  tool.isEmpty() ? "рукой" : tool.getName().getString(),
                  found.run() ? "БЕГОМ" : "ШАГОМ",
                  route.size(),
                  String.format("%.1f", route.cost()),
                  String.format("%.1f", ms)
               }
            );
      }

      private static void remember(PlayerEntity player, BlockPos from, BlockPos to) {
         PLANS.put(
            player.getUuid(),
            new ModItems.Wand.Plan(from, to, player.getOffHandStack().getItem(), player.getAttributeValue(EntityAttributes.PLAYER_MINING_EFFICIENCY))
         );
      }

      public Wand(Settings properties) {
         super(properties);
      }

      public ActionResult useOnBlock(ItemUsageContext context) {
         World level = context.getWorld();
         if (level.isClient) {
            return ActionResult.SUCCESS;
         }

         PlayerEntity player = context.getPlayer();
         BlockPos spot = Terrain.footing(level, context.getBlockPos().offset(context.getSide()), 1.8);
         return player != null && player.isSneaking() ? this.plan(context, player, spot) : this.send(context, player, spot);
      }

      public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
         ItemStack held = user.getStackInHand(hand);
         if (world.isClient) {
            return TypedActionResult.success(held);
         } else if (!user.isSneaking()) {
            return TypedActionResult.pass(held);
         } else {
            List<WalkerEntity> walkers = world.getNonSpectatingEntities(WalkerEntity.class, user.getBoundingBox().expand(256.0));
            if (walkers.isEmpty()) {
               user.sendMessage(Text.literal("[ходок] Ходока рядом нет"), true);
               return TypedActionResult.fail(held);
            } else {
               walkers.sort(Comparator.comparingDouble(user::squaredDistanceTo));
               WalkerEntity.Mode became = walkers.get(0).flipMode();
               user.sendMessage(Text.literal("[ходок] Поиск: " + became.label()), true);
               return TypedActionResult.success(held);
            }
         }
      }

      private ActionResult plan(ItemUsageContext context, PlayerEntity player, BlockPos spot) {
         BlockPos start = STARTS.remove(player.getUuid());
         if (start == null) {
            STARTS.put(player.getUuid(), spot);
            say(context, "Начало: " + spot.toShortString() + ". Ткни с шифтом ещё раз — конец");
            clear(player);
            return ActionResult.CONSUME;
         } else {
            long began = System.nanoTime();
            ModItems.Wand.Found found = plan(player, start, spot);
            double ms = (System.nanoTime() - began) / 1000000.0;
            Route route = found.route();
            describe(context.getWorld(), start, spot, route, found.body(), ms);
            remember(player, start, spot);
            draw(player, start, spot, route);
            say(
               context,
               route.reached()
                  ? String.format("Маршрут %s: %d ходов, цена %.1f", found.run() ? "бегом" : "шагом", route.size(), route.cost())
                  : "До конца дороги нет. Дотянулся на " + route.size() + " ходов"
            );
            return ActionResult.CONSUME;
         }
      }

      private static void describe(World level, BlockPos start, BlockPos goal, Route route, Moves.Body body, double ms) {
         McFriend.LOGGER.info("=== МАРШРУТ {} -> {} ===", start.toShortString(), goal.toShortString());
         Moves.Digging digs = body.digging();
         McFriend.LOGGER
            .info(
               "тело: шаг блока {} тиков, переступает {}, рост {}, прыжок={}, копает {}",
               new Object[]{
                  String.format("%.2f", body.walkCost()),
                  String.format("%.2f", body.stepHeight()),
                  String.format("%.2f", body.height()),
                  body.canJump(),
                  !digs.allowed() ? "НЕТ" : (digs.tool().isEmpty() ? "РУКОЙ" : digs.tool().getName().getString())
               }
            );
         if (route.isEmpty()) {
            McFriend.LOGGER.info("ходов нет вообще. {} | просмотрено {} | за {} мс", new Object[]{route.why(), route.visited(), String.format("%.1f", ms)});
         } else {
            int shown = Math.min(route.size(), 80);

            for (int i = 0; i < shown; i++) {
               Move move = route.moves().get(i);
               McFriend.LOGGER
                  .info(
                     "{}. {} -> {}  {}  {} тиков",
                     new Object[]{i + 1, move.from().toShortString(), move.to().toShortString(), name(move.kind()), String.format("%.2f", move.cost())}
                  );
               if (move.kind() == Move.Kind.JUMP) {
                  McFriend.LOGGER.info(Slice.overJump(level, move.from(), move.to(), body));
               }
            }

            if (route.size() > shown) {
               McFriend.LOGGER.info("... и ещё {} ходов", route.size() - shown);
            }

            McFriend.LOGGER
               .info(
                  "итого: {} ходов, цена {} тиков, посчитал за {} мс",
                  new Object[]{route.size(), String.format("%.1f", route.cost()), String.format("%.1f", ms)}
               );
            McFriend.LOGGER.info("ПОЧЕМУ ЗАКОНЧИЛ: {} | просмотрено клеток {} | за радиусом {}", new Object[]{route.why(), route.visited(), route.clipped()});
         }
      }

      private static String name(Move.Kind kind) {
         return switch (kind) {
            case WALK -> "шаг     ";
            case DIAGONAL -> "наискось";
            case ASCEND -> "подъём  ";
            case DESCEND -> "спуск   ";
            case JUMP -> "ПРЫЖОК  ";
            case DROP -> "СХОД    ";
            case DIG -> "ПРОКОПАТЬ";
            case DOOR -> "ДВЕРЬ";
            case LADDER -> "ЛЕСТНИЦА";
            case SWIM -> "ЛИФТ    ";
            case BRIDGE -> "МОСТ    ";
            case PILLAR -> "СТОЛБ   ";
            case STEP_OUT -> "ИЗ ВОДЫ ";
            case DRY_SHAFT -> "СУХАЯ ШАХТА";
         };
      }

      private static void draw(PlayerEntity player, BlockPos start, BlockPos goal, Route route) {
         if (player instanceof ServerPlayerEntity server) {
            List<BlockPos> steps = route.isEmpty() ? List.of(start) : route.positions();
            List<Integer> kinds = new ArrayList<>(route.size());

            for (Move move : route.moves()) {
               kinds.add(move.kind().ordinal());
            }

            ServerPlayNetworking.send(server, new RouteReport(player.getId(), steps, kinds, -1, goal, 1, millis, cells));
         }
      }

      private static void clear(PlayerEntity player) {
         if (player instanceof ServerPlayerEntity server) {
            ServerPlayNetworking.send(server, new RouteReport(player.getId(), List.of(), List.of(), -1, null, 1));
         }
      }

      private static ModItems.Wand.Found plan(PlayerEntity player, BlockPos from, BlockPos to) {
         double far = Math.sqrt(from.getSquaredDistance(to));
         boolean run = WalkerEntity.runsFrom(far);
         Moves.Body body = bodyOf(player, run);
         long began = System.nanoTime();
         Route route = Router.find(player.getWorld(), from, to, body);
         if (!run && !WalkerEntity.walkFits(route, far, body)) {
            Moves.Body faster = bodyOf(player, true);
            Route again = Router.find(player.getWorld(), from, to, faster);
            millis = (float)((System.nanoTime() - began) / 1000000.0);
            cells = again.visited();
            return new ModItems.Wand.Found(again, faster, true);
         } else {
            millis = (float)((System.nanoTime() - began) / 1000000.0);
            cells = route.visited();
            return new ModItems.Wand.Found(route, body, run);
         }
      }

      public static Moves.Body bodyFor(PlayerEntity player, boolean run) {
         return bodyOf(player, run);
      }

      private static Moves.Body bodyOf(PlayerEntity player, boolean run) {
         List<WalkerEntity> walkers = player.getWorld().getNonSpectatingEntities(WalkerEntity.class, player.getBoundingBox().expand(256.0));
         Moves.Digging digs = new Moves.Digging(true, player.getOffHandStack(), Breaking.mining(player), Breaking.haste(player));
         return (walkers.isEmpty() ? WalkerEntity.defaultBody(run) : walkers.get(0).body(run)).jumping().honestly().digging(digs);
      }

      private ActionResult send(ItemUsageContext context, PlayerEntity player, BlockPos destination) {
         Box around = player != null ? player.getBoundingBox().expand(256.0) : new Box(context.getBlockPos()).expand(256.0);
         List<WalkerEntity> walkers = context.getWorld().getNonSpectatingEntities(WalkerEntity.class, around);
         if (walkers.isEmpty()) {
            say(context, "Ходока рядом нет");
            return ActionResult.FAIL;
         } else {
            walkers.sort(Comparator.comparingDouble(walkerx -> walkerx.squaredDistanceTo(destination.getX(), destination.getY(), destination.getZ())));
            WalkerEntity walker = walkers.get(0);
            walker.sendTo(destination, context.getPlayer());
            say(context, "Думаю, как дойти до " + destination.toShortString());
            return ActionResult.CONSUME;
         }
      }

      private static void say(ItemUsageContext context, String text) {
         if (context.getPlayer() != null) {
            context.getPlayer().sendMessage(Text.literal("[ходок] " + text), true);
         }
      }

      private record Found(Route route, Moves.Body body, boolean run) {
      }

      private record Plan(BlockPos from, BlockPos to, Item tool, double mining) {
      }
   }
}
