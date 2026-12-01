package net.donila.friend.debug;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.task.RainTalk;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.world.biome.Biome.Precipitation;
import net.minecraft.world.level.ServerWorldProperties;

public final class WeatherPanel {
   private static final int ДОЛГО = 72000;
   private static final int СЛЕПОК = 10;
   private static final long СТАРЫЙ = 3000L;
   private static boolean включено;
   private static String код = "";
   private static int порт;
   private static List<String> сети = List.of();
   private static final AtomicReference<String> КНОПКА = new AtomicReference<>();
   private static volatile String мир = "{}";
   private static final Map<Integer, Object[]> БОРИ = new ConcurrentHashMap<>();
   private static final int МОЛНИЯ_ДАЛЬШЕ_НЕТ = 48;

   private WeatherPanel() {
   }

   public static void register() {
      if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
         включено = true;
         код = завестиКод();
         ServerTickEvents.END_SERVER_TICK.register(WeatherPanel::тик);
      }
   }

   public static void routes(HttpServer server) {
      if (включено) {
         server.createContext("/pogoda", WeatherPanel::страница);
         server.createContext("/pogoda/data", WeatherPanel::данные);
         server.createContext("/pogoda/set", WeatherPanel::кнопка);
      }
   }

   public static void адреса(int port, List<String> сети) {
      if (включено) {
         порт = port;
         WeatherPanel.сети = List.copyOf(сети);
         StringBuilder файл = new StringBuilder("Окно погоды. Код: " + код + "\n\n");
         String здесь = "http://127.0.0.1:" + port + "/pogoda";
         McFriend.LOGGER.info("Погода, окно на этом компьютере: {}", здесь);
         файл.append("На этом компьютере: ").append(здесь).append('\n');

         for (String host : сети) {
            String там = "http://" + host + ":" + port + "/pogoda?k=" + код;
            McFriend.LOGGER.info("Погода, окно с телефона (тот же вайфай): {}", там);
            файл.append("С телефона (тот же вайфай): ").append(там).append('\n');
         }

         try {
            Path путь = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("окно-погоды.txt");
            Files.createDirectories(путь.getParent());
            Files.writeString(путь, файл.toString(), StandardCharsets.UTF_8);
         } catch (IOException беда) {
            McFriend.LOGGER.warn("Погода: не записал окно-погоды.txt — {}", беда.getMessage());
         }
      }
   }

   private static String завестиКод() {
      try {
         Path путь = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("окно-погоды.txt");
         if (Files.exists(путь)) {
            String первая = Files.readAllLines(путь, StandardCharsets.UTF_8).get(0);
            String был = первая.replaceAll("\\D", "");
            if (был.length() == 4) {
               return был;
            }
         }
      } catch (Exception var3) {
      }

      return String.format(Locale.ROOT, "%04d", ThreadLocalRandom.current().nextInt(10000));
   }

   public static String кодОкна() {
      return код;
   }

   public static int порт() {
      return порт;
   }

   public static List<String> сети() {
      return сети;
   }

   private static void тик(MinecraftServer сервер) {
      ServerWorld верхний = сервер.getOverworld();
      String кнопка = КНОПКА.getAndSet(null);
      if (кнопка != null) {
         нажать(верхний, кнопка);
      }

      if (верхний.getTime() % 10L == 0L) {
         мир = слепокМира(верхний, (ServerWorldProperties)верхний.getLevelProperties());
      }
   }

   private static void нажать(ServerWorld верхний, String кнопка) {
      if (кнопка.startsWith("bolt-")) {
         молния(верхний, Integer.parseInt(кнопка.substring(5)));
      } else {
         switch (кнопка) {
            case "clear":
               верхний.setWeather(72000, 0, false, false);
               Weather.навязано = null;
               break;
            case "rain":
               верхний.setWeather(0, 72000, true, false);
               Weather.навязано = Precipitation.RAIN;
               break;
            case "thunder":
               верхний.setWeather(0, 72000, true, true);
               Weather.навязано = Precipitation.RAIN;
               break;
            case "snow":
               верхний.setWeather(0, 72000, true, false);
               Weather.навязано = Precipitation.SNOW;
               break;
            case "biome":
               Weather.навязано = null;
               break;
            default:
               return;
         }

         McFriend.LOGGER.info("Погода: из окна — {}", кнопка);
      }
   }

   private static void молния(ServerWorld мир, int даль) {
      даль = MathHelper.clamp(даль, 2, 48);
      PlayerEntity ты = мир.getPlayers().isEmpty() ? null : (PlayerEntity)мир.getPlayers().get(0);
      BoryaEntity боря = null;
      double лучше = Double.MAX_VALUE;

      for (Entity e : мир.iterateEntities()) {
         if (e instanceof BoryaEntity б && б.isAlive()) {
            double д = ты == null ? 0.0 : б.squaredDistanceTo(ты);
            if (д < лучше) {
               лучше = д;
               боря = б;
            }
         }
      }

      if (боря == null) {
         McFriend.LOGGER.info("Погода: молния из окна — Бори в мире нет, не бью");
      } else {
         Vec3d он = боря.getPos();
         Vec3d прочь = ты == null ? Vec3d.ZERO : new Vec3d(он.x - ты.getX(), 0.0, он.z - ты.getZ());
         Vec3d куда = он.add((прочь.lengthSquared() < 1.0 ? new Vec3d(1.0, 0.0, 0.0) : прочь.normalize()).multiply(даль));
         int x = MathHelper.floor(куда.x);
         int z = MathHelper.floor(куда.z);
         int y = мир.getTopY(Type.MOTION_BLOCKING, x, z);
         LightningEntity удар = (LightningEntity)EntityType.LIGHTNING_BOLT.create(мир);
         if (удар != null) {
            удар.refreshPositionAfterTeleport(x + 0.5, y, z + 0.5);
            удар.setCosmetic(true);
            мир.spawnEntity(удар);
            McFriend.LOGGER.info("Погода: молния из окна — {} блоков от Бори, в {} {} {}", new Object[]{даль, x, y, z});
         }
      }
   }

   private static String слепокМира(ServerWorld верхний, ServerWorldProperties данные) {
      Precipitation навязано = Weather.навязано;
      int ещё = данные.isRaining() ? данные.getRainTime() : данные.getClearWeatherTime();
      return String.format(
         Locale.ROOT,
         "{\"дождь\":%b,\"гроза\":%b,\"сила\":%.2f,\"силаГрозы\":%.2f,\"навязано\":%s,\"минут\":%d}",
         данные.isRaining(),
         данные.isThundering(),
         верхний.getRainGradient(1.0F),
         верхний.getThunderGradient(1.0F),
         Panel.quote(навязано == null ? "" : (навязано == Precipitation.SNOW ? "снег везде" : "дождь везде")),
         ещё / 1200
      );
   }

   public static void боря(BoryaEntity who) {
      if (включено && !who.getWorld().isClient && who.getWorld().getTime() % 10L == 0L) {
         Weather.Сводка с = who.погода().сейчас();
         BlockPos ноги = who.getBlockPos();
         BlockPos голова = Weather.голова(who);
         boolean игра = who.getWorld().hasRain(ноги) || who.getWorld().hasRain(голова);
         String биом = who.getWorld().getBiome(ноги).getKey().map(к -> к.getValue().getPath()).orElse("?");
         String json = String.format(
            Locale.ROOT,
            "{\"кто\":%d,\"словами\":%s,\"что\":%s,\"где\":%s,\"чем\":%s,\"даль\":%.0f,\"биом\":%s,\"игра\":%b,\"мокрый\":%b,\"уровень\":%d,\"укрытие\":%s,\"x\":%d,\"y\":%d,\"z\":%d}",
            who.getId(),
            Panel.quote(с.словами()),
            Panel.quote(с.что().слово),
            Panel.quote(с.где().слово),
            Panel.quote(с.чем().слово),
            с.даль(),
            Panel.quote(биом),
            игра,
            who.вода().мокрый(),
            who.вода().уровень(),
            Panel.quote(who.укрытие().словами()),
            ноги.getX(),
            ноги.getY(),
            ноги.getZ()
         );
         БОРИ.put(who.getId(), new Object[]{System.currentTimeMillis(), json});
      }
   }

   private static boolean свой(HttpExchange обмен) {
      InetAddress откуда = обмен.getRemoteAddress().getAddress();
      if (откуда != null && откуда.isLoopbackAddress()) {
         return true;
      }

      String запрос = обмен.getRequestURI().getRawQuery();
      return запрос != null && запрос.matches("(.*&)?k=" + код + "(&.*)?");
   }

   private static void страница(HttpExchange обмен) throws IOException {
      if (!"/pogoda".equals(обмен.getRequestURI().getPath()) && !"/pogoda/".equals(обмен.getRequestURI().getPath())) {
         отдать(обмен, 404, "text/plain; charset=utf-8", "нет такого".getBytes(StandardCharsets.UTF_8));
      } else if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код: ?k=…".getBytes(StandardCharsets.UTF_8));
      } else {
         try (InputStream in = WeatherPanel.class.getClassLoader().getResourceAsStream("assets/mcfriend/weather.html")) {
            if (in == null) {
               отдать(обмен, 404, "text/plain; charset=utf-8", "weather.html не нашлась".getBytes(StandardCharsets.UTF_8));
               return;
            }

            отдать(обмен, 200, "text/html; charset=utf-8", in.readAllBytes());
         }
      }
   }

   private static void данные(HttpExchange обмен) throws IOException {
      if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код".getBytes(StandardCharsets.UTF_8));
      } else {
         long сейчас = System.currentTimeMillis();
         StringBuilder json = new StringBuilder("{\"мир\":").append(мир).append(",\"бори\":[");
         boolean первый = true;

         for (Object[] слепок : БОРИ.values()) {
            if (сейчас - (Long)слепок[0] <= 3000L) {
               json.append(первый ? "" : ",").append((String)слепок[1]);
               первый = false;
            }
         }

         json.append("]}");
         отдать(обмен, 200, "application/json; charset=utf-8", json.toString().getBytes(StandardCharsets.UTF_8));
      }
   }

   private static void кнопка(HttpExchange обмен) throws IOException {
      if (!свой(обмен)) {
         отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код".getBytes(StandardCharsets.UTF_8));
      } else {
         String запрос = обмен.getRequestURI().getRawQuery();
         String как = "";

         for (String пара : запрос == null ? new String[0] : запрос.split("&")) {
            if (пара.startsWith("how=")) {
               как = пара.substring(4);
            }
         }

         if ("reset".equals(как)) {
            RainTalk.сброс();
            отдать(обмен, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
         } else if (!как.matches("bolt-\\d{1,2}") && !List.of("clear", "rain", "thunder", "snow", "biome").contains(как)) {
            отдать(обмен, 400, "text/plain; charset=utf-8", "не понял кнопку".getBytes(StandardCharsets.UTF_8));
         } else {
            КНОПКА.set(как);
            отдать(обмен, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
         }
      }
   }

   private static void отдать(HttpExchange обмен, int статус, String тип, byte[] тело) throws IOException {
      обмен.getResponseHeaders().add("Content-Type", тип);
      обмен.getResponseHeaders().add("Cache-Control", "no-store");
      обмен.sendResponseHeaders(статус, тело.length);

      try (OutputStream out = обмен.getResponseBody()) {
         out.write(тело);
      }
   }
}
