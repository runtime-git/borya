package net.donila.friend.item;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Item.Settings;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class Stamp extends Item {
   private static final Path FOLDER = Path.of("Z:/polygon/следы");
   private static final Map<UUID, Integer> PICKED = new HashMap<>();
   private static final int MAX_BLOCKS = 20000;

   public Stamp(Settings properties) {
      super(properties);
   }

   public ActionResult useOnBlock(ItemUsageContext context) {
      World level = context.getWorld();
      PlayerEntity player = context.getPlayer();
      if (!level.isClient && player != null) {
         List<Path> worlds = worlds(player);
         if (worlds.isEmpty()) {
            return ActionResult.SUCCESS;
         } else if (player.isSneaking()) {
            next(player, worlds);
            return ActionResult.SUCCESS;
         } else {
            this.put(level, player, worlds.get(pick(player, worlds)), context.getBlockPos().up());
            return ActionResult.SUCCESS;
         }
      } else {
         return ActionResult.SUCCESS;
      }
   }

   public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
      ItemStack held = user.getStackInHand(hand);
      if (world.isClient) {
         return TypedActionResult.success(held);
      }

      List<Path> worlds = worlds(user);
      if (worlds.isEmpty()) {
         return TypedActionResult.success(held);
      }

      int now = pick(user, worlds);
      say(user, "Оттиск. Выбран: " + name(worlds.get(now)), Formatting.GOLD);

      for (int i = 0; i < worlds.size(); i++) {
         say(user, (i == now ? "  > " : "    ") + name(worlds.get(i)), i == now ? Formatting.YELLOW : Formatting.GRAY);
      }

      say(user, "тычок по блоку — поставить, шифт-тычок — следующий", Formatting.DARK_GRAY);
      return TypedActionResult.success(held);
   }

   private void put(World level, PlayerEntity player, Path file, BlockPos where) {
      JsonObject root;
      try {
         root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
      } catch (IOException e) {
         say(player, "не прочёлся файл: " + e.getMessage(), Formatting.RED);
         return;
      }

      JsonArray blocks = root.getAsJsonObject("мир").getAsJsonArray("блоки");
      if (blocks.size() > 20000) {
         say(player, "слишком большой мир: " + blocks.size() + " блоков, предел 20000", Formatting.RED);
      } else {
         int lowX = Integer.MAX_VALUE;
         int lowY = Integer.MAX_VALUE;
         int lowZ = Integer.MAX_VALUE;

         for (JsonElement each : blocks) {
            JsonArray at = each.getAsJsonObject().getAsJsonArray("м");
            lowX = Math.min(lowX, at.get(0).getAsInt());
            lowY = Math.min(lowY, at.get(1).getAsInt());
            lowZ = Math.min(lowZ, at.get(2).getAsInt());
         }

         int shiftX = where.getX() - lowX;
         int shiftY = where.getY() - lowY;
         int shiftZ = where.getZ() - lowZ;
         int placed = 0;
         int failed = 0;

         for (JsonElement each : blocks) {
            JsonObject block = each.getAsJsonObject();
            JsonArray at = block.getAsJsonArray("м");
            BlockPos to = new BlockPos(at.get(0).getAsInt() + shiftX, at.get(1).getAsInt() + shiftY, at.get(2).getAsInt() + shiftZ);
            BlockState state = state(block);
            if (state == null) {
               failed++;
            } else {
               level.setBlockState(to, state, 3);
               placed++;
            }
         }

         mark(level, root, "старт", shiftX, shiftY, shiftZ, Blocks.LIME_STAINED_GLASS);
         mark(level, root, "цель", shiftX, shiftY, shiftZ, Blocks.RED_STAINED_GLASS);
         say(player, "Поставлен «" + name(file) + "»: блоков " + placed + (failed > 0 ? ", не понял " + failed : ""), Formatting.GREEN);
         say(player, "зелёный столбик — начало, красный — цель", Formatting.GRAY);
         McFriend.LOGGER.info("Оттиск: {} — {} блоков в {}", new Object[]{name(file), placed, where});
      }
   }

   private static BlockState state(JsonObject block) {
      if (block.has("состояние")) {
         try {
            return BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), block.get("состояние").getAsString(), false).blockState();
         } catch (Exception e) {
            return null;
         }
      } else {
         if (!block.has("id")) {
            return null;
         }

         Optional<Block> found = Registries.BLOCK.getOrEmpty(Identifier.of(block.get("id").getAsString()));
         return found.<BlockState>map(Block::getDefaultState).orElse(null);
      }
   }

   private static void mark(World level, JsonObject root, String which, int shiftX, int shiftY, int shiftZ, Block glass) {
      JsonObject search = root.getAsJsonObject("поиск");
      if (search != null && search.has(which)) {
         JsonArray at = search.getAsJsonArray(which);
         BlockPos to = new BlockPos(at.get(0).getAsInt() + shiftX, at.get(1).getAsInt() + shiftY, at.get(2).getAsInt() + shiftZ);

         for (int up = 0; up < 3; up++) {
            BlockPos cell = to.up(up);
            if (level.getBlockState(cell).isAir()) {
               level.setBlockState(cell, glass.getDefaultState(), 3);
            }
         }
      }
   }

   private static List<Path> worlds(PlayerEntity player) {
      List<Path> out = new ArrayList<>();

      try (Stream<Path> list = Files.list(FOLDER)) {
         list.filter(each -> {
            String name = each.getFileName().toString();
            return name.startsWith("след-") && name.endsWith(".json");
         }).sorted().forEach(out::add);
      } catch (IOException e) {
         say(player, "не читается папка " + FOLDER + ": " + e.getMessage(), Formatting.RED);
      }

      if (out.isEmpty()) {
         say(player, "в " + FOLDER + " нет ни одного следа", Formatting.RED);
      }

      return out;
   }

   private static int pick(PlayerEntity player, List<Path> worlds) {
      return PICKED.getOrDefault(player.getUuid(), 0) % worlds.size();
   }

   private static void next(PlayerEntity player, List<Path> worlds) {
      int now = (pick(player, worlds) + 1) % worlds.size();
      PICKED.put(player.getUuid(), now);
      say(player, "Оттиск: выбран «" + name(worlds.get(now)) + "»", Formatting.YELLOW);
   }

   private static String name(Path file) {
      String full = file.getFileName().toString();
      return full.substring("след-".length(), full.length() - ".json".length());
   }

   private static void say(PlayerEntity player, String what, Formatting colour) {
      player.sendMessage(Text.literal(what).formatted(colour), false);
   }
}
