package net.donila.friend.debug;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;

public final class PlayerTrace {
   private static final DateTimeFormatter ИМЯ = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
   private static final DateTimeFormatter ЧАСЫ = DateTimeFormatter.ofPattern("HH:mm:ss");
   private static final Map<UUID, BufferedWriter> ПИШЕМ = new HashMap<>();

   private PlayerTrace() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)CommandManager.literal("запись").executes(c -> {
                  ServerPlayerEntity кто = ((ServerCommandSource)c.getSource()).getPlayerOrThrow();
                  ((ServerCommandSource)c.getSource()).sendFeedback(() -> Text.literal(переключить(кто)), false);
                  return 1;
               })
            )
         );
      ServerTickEvents.END_SERVER_TICK.register(PlayerTrace::тик);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)сервер -> закрытьВсё());
      ServerPlayConnectionEvents.JOIN.register((Join)(связь, отправитель, сервер) -> {
         if (!ПИШЕМ.containsKey(связь.getPlayer().getUuid())) {
            начать(связь.getPlayer());
         }
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(связь, сервер) -> {
         BufferedWriter был = ПИШЕМ.remove(связь.getPlayer().getUuid());
         if (был != null) {
            закрыть(был);
         }
      });
      PlayerBlockBreakEvents.AFTER
         .register(
            (After)(мир, игрок, где, что, блок) -> {
               if (игрок instanceof ServerPlayerEntity кто) {
                  строка(
                     кто,
                     String.format(
                        Locale.ROOT, "ломает %d %d %d %d %s", кто.getServerWorld().getTime(), где.getX(), где.getY(), где.getZ(), имя(что.getBlock())
                     )
                  );
               }
            }
         );
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(игрок, мир, рука, удар) -> {
               if (!мир.isClient && игрок instanceof ServerPlayerEntity кто) {
                  BlockPos где = удар.getBlockPos();
                  строка(
                     кто,
                     String.format(
                        Locale.ROOT,
                        "ставит %d %s | нажал %d %d %d %s | там %s",
                        кто.getServerWorld().getTime(),
                        предмет(игрок.getStackInHand(рука)),
                        где.getX(),
                        где.getY(),
                        где.getZ(),
                        удар.getSide().getName(),
                        имя(мир.getBlockState(где).getBlock())
                     )
                  );
               }

               return ActionResult.PASS;
            }
         );
      UseItemCallback.EVENT.register((UseItemCallback)(игрок, мир, рука) -> {
         if (!мир.isClient && игрок instanceof ServerPlayerEntity кто) {
            строка(кто, String.format(Locale.ROOT, "жмёт %d %s", кто.getServerWorld().getTime(), предмет(игрок.getStackInHand(рука))));
         }

         return TypedActionResult.pass(игрок.getStackInHand(рука));
      });
   }

   private static String переключить(ServerPlayerEntity кто) {
      BufferedWriter был = ПИШЕМ.remove(кто.getUuid());
      if (был != null) {
         закрыть(был);
         return "Запись выключена.";
      } else {
         String файл = начать(кто);
         return файл.startsWith("Не вышло") ? файл : "Запись включена: " + файл + ". Выключить — /запись.";
      }
   }

   private static String начать(ServerPlayerEntity кто) {
      try {
         Path папка = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("игрок");
         Files.createDirectories(папка);
         Path файл = папка.resolve(LocalDateTime.now().format(ИМЯ) + ".txt");
         BufferedWriter в = Files.newBufferedWriter(файл, StandardCharsets.UTF_8);
         в.write(
            "# запись игрока "
               + кто.getName().getString()
               + ", мир "
               + кто.getServerWorld().getRegistryKey().getValue()
               + ", начало "
               + LocalDateTime.now()
               + "\n"
         );
         ПИШЕМ.put(кто.getUuid(), в);
         McFriend.LOGGER.info("Запись игрока: {}", файл);
         return файл.getFileName().toString();
      } catch (IOException ошибка) {
         return "Не вышло завести файл записи: " + ошибка.getMessage();
      }
   }

   private static void тик(MinecraftServer сервер) {
      if (!ПИШЕМ.isEmpty() && сервер.getTicks() % 2 == 0) {
         for (ServerPlayerEntity кто : сервер.getPlayerManager().getPlayerList()) {
            if (ПИШЕМ.containsKey(кто.getUuid())) {
               строка(
                  кто,
                  String.format(
                     Locale.ROOT,
                     "т %d %.2f %.2f %.2f %.0f %.0f | вода %s голова %s воздух %d земля %s крадётся %s бежит %s плывёт %s | хп %.1f | %s",
                     кто.getServerWorld().getTime(),
                     кто.getX(),
                     кто.getY(),
                     кто.getZ(),
                     кто.getYaw(),
                     кто.getPitch(),
                     да(кто.isTouchingWater()),
                     да(кто.isSubmergedIn(FluidTags.WATER)),
                     кто.getAir(),
                     да(кто.isOnGround()),
                     да(кто.isSneaking()),
                     да(кто.isSprinting()),
                     да(кто.isSwimming()),
                     кто.getHealth(),
                     предмет(кто.getMainHandStack())
                  )
               );
            }
         }
      }
   }

   private static void строка(ServerPlayerEntity кто, String текст) {
      BufferedWriter в = ПИШЕМ.get(кто.getUuid());
      if (в != null) {
         try {
            в.write(LocalTime.now().format(ЧАСЫ));
            в.write(32);
            в.write(текст);
            в.write(10);
            в.flush();
         } catch (IOException ошибка) {
            ПИШЕМ.remove(кто.getUuid());
            закрыть(в);
         }
      }
   }

   private static void закрытьВсё() {
      for (BufferedWriter в : ПИШЕМ.values()) {
         закрыть(в);
      }

      ПИШЕМ.clear();
   }

   private static void закрыть(BufferedWriter в) {
      try {
         в.close();
      } catch (IOException var2) {
      }
   }

   private static String да(boolean б) {
      return б ? "да" : "нет";
   }

   private static String имя(Block блок) {
      return Registries.BLOCK.getId(блок).getPath();
   }

   private static String предмет(ItemStack что) {
      return что.isEmpty() ? "пусто" : Registries.ITEM.getId(что.getItem()).getPath() + "×" + что.getCount();
   }
}
