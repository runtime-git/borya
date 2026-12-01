package net.donila.friend.debug;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Meter;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;

public final class ЛогБеты {
   static final int КАЖДЫЕ = 6000;
   static final long НОВЫЙ = 1200L;

   private ЛогБеты() {
   }

   public static void подключить() {
      ServerLifecycleEvents.SERVER_STARTED.register(ЛогБеты::вошёл);
      ServerTickEvents.END_SERVER_TICK.register(ЛогБеты::тик);
   }

   static String сборка() {
      try (InputStream в = ЛогБеты.class.getClassLoader().getResourceAsStream("assets/mcfriend/beta.txt")) {
         return в == null ? "не записана (сборка разработки)" : new String(в.readAllBytes(), StandardCharsets.UTF_8).strip();
      } catch (Exception e) {
         return "не прочиталась: " + e;
      }
   }

   private static void вошёл(MinecraftServer сервер) {
      String версия = FabricLoader.getInstance().getModContainer("mcfriend").map(м -> м.getMetadata().getVersion().getFriendlyString()).orElse("?");
      McFriend.LOGGER.info("ВЕРСИЯ | мод {}; сборка для ребят: {}", версия, сборка());
      ServerWorld верх = сервер.getOverworld();
      long играли = верх.getTime();
      McFriend.LOGGER
         .info(
            "МИР | «{}», зерно {}; в нём уже играли {} мин (день {}); {}",
            new Object[]{
               сервер.getSaveProperties().getLevelName(),
               верх.getSeed(),
               играли / 1200L,
               верх.getTimeOfDay() / 24000L + 1L,
               играли < 1200L ? "новый мир" : "старый мир"
            }
         );
   }

   private static void тик(MinecraftServer сервер) {
      if (сервер.getTicks() % 6000 == 0) {
         for (ServerWorld мир : сервер.getWorlds()) {
            for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, кто -> true)) {
               McFriend.LOGGER.info("СОСТОЯНИЕ | {}", строка(мир, боря));
            }
         }
      }
   }

   public static String строка(ServerWorld мир, BoryaEntity боря) {
      HomeMemory.Дом дом = боря.дом().дом();
      StringBuilder показатели = new StringBuilder();

      for (Meter показатель : боря.meters().all()) {
         показатели.append(String.format(Locale.ROOT, " %s %.0f", показатель.name(), показатель.value()));
      }

      PlayerEntity ты = мир.getClosestPlayer(боря, 512.0);
      return String.format(
         Locale.ROOT,
         "Боря %.0f %.0f %.0f, %s, дело «%s»; дом в памяти: %s; показатели:%s; молчит %d с; ты %s",
         боря.getX(),
         боря.getY(),
         боря.getZ(),
         мир.getRegistryKey().getValue(),
         боря.tasks().now(),
         дом == null ? "нет" : String.format(Locale.ROOT, "%s, %.0f %%, середина %.0f %.0f", дом.ступень().слово, 100.0 * дом.вероятность(), дом.x(), дом.z()),
         показатели,
         боря.bubble().молчит() / 20L,
         ты == null ? "далеко" : String.format(Locale.ROOT, "в %.0f бл", боря.distanceTo(ты))
      );
   }
}
