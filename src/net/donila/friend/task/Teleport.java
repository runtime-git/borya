package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Появление;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.okno.ОкноБори;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap.Type;

public final class Teleport {
   public static final double ДАЛЬ = 60.0;
   public static final double ДАЛЬ_НА_БЕГУ = 20.0;
   public static volatile boolean НА_БЕГУ_ТОЛЬКО_РЯДОМ = true;
   static final double БЕЖИШЬ_ОТ = 4.0;
   static final double БЕЖИШЬ_ДО = 12.0;
   static final double БЕЖИШЬ_ЗА_3С = 15.0;
   static final long НА_БЕГУ_НЕ_ЧАЩЕ = 60L;
   public static final double ДОМОЙ_ДАЛЬ = 120.0;
   private static final int ДОМОЙ_ВОКРУГ = 6;
   static final double БЛИЖЕ = 10.0;
   static final double ДАЛЬШЕ = 16.0;
   static final int ПЕРЕПАД = 4;
   static final double ОБЗОР = 80.0;
   static final int ПРОВЕРЯТЬ = 20;
   private static final int ПОПЫТОК = 32;
   private static final Map<UUID, String> ОТКАЗ = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> ОТКАЗ_В = new ConcurrentHashMap<>();
   static final long ОТКАЗ_РАЗ_В = 200L;
   private static final Map<UUID, ArrayDeque<Teleport.Был>> ТЫ_БЫЛ = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> НА_БЕГУ_В = new ConcurrentHashMap<>();
   static final double ЗА_СПИНУ_НЕ_БЛИЖЕ = 1.5;
   private static final int ЗА_СПИНУ_ОБХОД = 300;
   static final int ВЫБРАТЬСЯ_ОТ = 16;
   static final int ВЫБРАТЬСЯ_ДО = 64;
   static final double ЭКРАН = 40.0;
   public static volatile boolean НЕ_НА_ГЛАЗАХ = true;
   private static final int ОБХОД = 2000;
   private static final int[] ТУДА_И_ОБРАТНО = new int[]{0, 1, -1};
   static final double ВНИЗУ_БЛИЖЕ = 3.0;
   static final double ВНИЗУ_ДАЛЬШЕ = 7.5;

   static boolean держитсяРядом(BoryaEntity who) {
      return !НА_БЕГУ_ТОЛЬКО_РЯДОМ || who.switched("ходить за мной") || Появление.первыеДни(who.getWorld()) || who.шахта().сам().тренировочнаяНочь(who);
   }

   private Teleport() {
   }

   public static void tick(BoryaEntity who) {
      if (who.age % 20 == 0 && who.getWorld() instanceof ServerWorld мир && !who.ordered() && !who.isSleeping() && !who.кровать().несёт() && !окноОткрыто(who)) {
         if (Sleep.ночь(мир)) {
            who.кровать().проверить(who);
         }

         if (!Sleep.пораСпать(who)) {
            Task дело = who.tasks().current();
            PlayerEntity ты = мир.getClosestPlayer(
               who.getX(), who.getY(), who.getZ(), -1.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive()
            );
            boolean неДойти = дело instanceof Follow следом && следом.неДойти(who);
            boolean бежишь = ты != null && тыБежишь(who, мир, ты);
            boolean наБегу = бежишь
               && !неДойти
               && держитсяРядом(who)
               && who.distanceTo(ты) > 20.0
               && who.distanceTo(ты) <= 60.0
               && наБегуМожно(who, мир, ты, дело instanceof Follow);
            if (ты != null && (!(who.distanceTo(ты) <= 60.0) || неДойти || наБегу)) {
               if (дело != null && !(дело instanceof NothingToDo) && !(дело instanceof Follow)) {
                  отказ(who, мир, "занят делом «" + дело.name() + "»");
               } else if (who.уДома()) {
                  отказ(who, мир, "живёт у дома без тебя");
               } else if (who.свояШахта().вПоходе()) {
                  отказ(who, мир, "в походе в свою шахту");
               } else if (who.шахта().нельзяЗаТобой()) {
                  отказ(who, мир, "ты в шахте, ему туда нельзя — ждёт, пока выйдешь");
               } else if (who.пешкомПослеСмерти()) {
                  if (неДойти && !who.естьКирка() && Where.подЗемлёй(мир, who.getBlockPos())) {
                     int x = who.getBlockX();
                     int z = who.getBlockZ();
                     мир.getChunk(x >> 4, z >> 4);
                     BlockPos над = new BlockPos(x, мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                     if (наверх(who, над)) {
                        who.tasks().прервать(who, "наверх после твоей смерти");
                        McFriend.LOGGER.info("Боря: после твоей смерти под землёй дороги нет, кирки нет — наверх над собой, дальше пешком");
                     } else {
                        отказ(who, мир, "после смерти под землёй без кирки — наверху над ним места не нашлось");
                     }
                  } else {
                     отказ(who, мир, "после твоей смерти — пешком, пока не ближе 60");
                  }
               } else if (who.погода().вУкрытии()) {
                  отказ(who, мир, "в укрытии от дождя");
               } else if (!who.былРядом() && !who.шахта().можноПрыгнуть(who)) {
                  отказ(who, мир, "рядом с тобой не был — сперва дойдёт сам");
               } else if (видишь(ты, who.getPos(), who.getHeight())) {
                  отказ(who, мир, "ты смотришь в его сторону");
               } else {
                  boolean тыПодЗемлёй = Теснота.подЗемлёй(мир, ты.getBlockPos());
                  if (тыПодЗемлёй && !OpenSkills.шахта()) {
                     отказ(who, мир, "ты под землёй, а навыка «Шахта» нет");
                  } else {
                     BlockPos куда = неДойти ? кТебе(мир, who, ты) : куда(мир, who, ты);
                     if (куда == null && !неДойти && тыПодЗемлёй) {
                        куда = кТебе(мир, who, ты);
                     }

                     if (куда == null) {
                        отказ(who, мир, "места рядом с тобой, где ты не видишь, не нашлось");
                     } else {
                        double было = who.distanceTo(ты);
                        who.tasks().прервать(who, "телепорт к тебе");
                        who.stop();
                        who.requestTeleport(куда.getX() + 0.5, Terrain.footHeight(мир, куда), куда.getZ() + 0.5);
                        who.setVelocity(Vec3d.ZERO);
                        who.onLanding();
                        if (наБегу) {
                           НА_БЕГУ_В.put(who.getUuid(), мир.getTime());
                        }

                        McFriend.LOGGER
                           .info(
                              "Боря: {} — был в {} бл, стал в {} бл, {}",
                              new Object[]{
                                 неДойти ? "дороги нет, телепорт к тебе" : (наБегу ? "ты бежишь, телепорт к тебе" : "телепорт к тебе"),
                                 String.format("%.0f", было),
                                 String.format("%.1f", who.distanceTo(ты)),
                                 куда.toShortString()
                              }
                           );
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean поближе(BoryaEntity who, PlayerEntity ты) {
      if (who.getWorld() instanceof ServerWorld мир
         && ты != null
         && ты.getWorld() == мир
         && !видишь(ты, who.getPos(), who.getHeight())
         && !who.шахта().нельзяЗаТобой()
         && !who.пешкомПослеСмерти()
         && !окноОткрыто(who)) {
         BlockPos куда = куда(мир, who, ты);
         if (куда == null && Теснота.подЗемлёй(мир, ты.getBlockPos())) {
            if (!OpenSkills.шахта()) {
               отказ(who, мир, "поближе: ты под землёй, а навыка «Шахта» нет");
               return false;
            }

            куда = кТебе(мир, who, ты);
         }

         if (куда == null) {
            отказ(who, мир, "поближе: места рядом с тобой, где ты не видишь, не нашлось");
            return false;
         } else {
            double было = who.distanceTo(ты);
            who.stop();
            who.requestTeleport(куда.getX() + 0.5, Terrain.footHeight(мир, куда), куда.getZ() + 0.5);
            who.setVelocity(Vec3d.ZERO);
            who.onLanding();
            McFriend.LOGGER
               .info(
                  "Боря: поближе к тебе по делу — был в {} бл, стал в {} бл, {}",
                  new Object[]{String.format("%.0f", было), String.format("%.1f", who.distanceTo(ты)), куда.toShortString()}
               );
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean заСпину(BoryaEntity who, PlayerEntity ты, double радиус) {
      if (who.getWorld() instanceof ServerWorld мир
         && ты != null
         && !видишь(ты, who.getPos(), who.getHeight())
         && !who.пешкомПослеСмерти()
         && !окноОткрыто(who)) {
         double рост = who.getHeight();
         BlockPos от = Terrain.footing(мир, ты.getBlockPos(), рост);
         if (!Terrain.standable(мир, от, рост)) {
            return false;
         }

         Vec3d взгляд = ты.getRotationVec(1.0F);
         double вперёдX = взгляд.x;
         double вперёдZ = взгляд.z;
         double длина = Math.hypot(вперёдX, вперёдZ);
         Random жребий = who.getRandom();
         List<Teleport.Место> места = new ArrayList<>();
         Heat жар = Heat.of(мир);
         Дорога.обойти(
            мир,
            от,
            рост,
            ТУДА_И_ОБРАТНО,
            300,
            false,
            клетка -> Math.hypot(клетка.getX() + 0.5 - ты.getX(), клетка.getZ() + 0.5 - ты.getZ()) <= радиус,
            туда -> {
               double dx = туда.getX() + 0.5 - ты.getX();
               double dz = туда.getZ() + 0.5 - ты.getZ();
               double даль = Math.hypot(dx, dz);
               if (даль >= 1.5 && !Terrain.climbable(мир, туда) && !Terrain.door(мир, туда) && безопасно(мир, туда, жар)) {
                  double сзади = длина < 0.01 ? 0.0 : -(вперёдX * dx + вперёдZ * dz) / (длина * даль);
                  места.add(new Teleport.Место(туда, сзади + жребий.nextDouble() * 0.1));
               }

               return false;
            }
         );
         места.sort(Comparator.comparingDouble(Teleport.Место::цена).reversed());

         for (Teleport.Место место : места) {
            BlockPos где = место.где();
            if (!видишь(ты, new Vec3d(где.getX() + 0.5, Terrain.footHeight(мир, где), где.getZ() + 0.5), рост)) {
               double было = who.distanceTo(ты);
               who.stop();
               who.requestTeleport(где.getX() + 0.5, Terrain.footHeight(мир, где), где.getZ() + 0.5);
               who.setVelocity(Vec3d.ZERO);
               who.onLanding();
               McFriend.LOGGER
                  .info(
                     "Боря: к тебе за спину — был в {} бл, стал в {} бл, {}",
                     new Object[]{String.format("%.0f", было), String.format("%.1f", who.distanceTo(ты)), где.toShortString()}
                  );
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean кТебеНетДороги(BoryaEntity who, PlayerEntity ты, String почему) {
      if (!(who.getWorld() instanceof ServerWorld мир && ты != null && ты.getWorld() == мир && !окноОткрыто(who))) {
         return false;
      } else if (who.пешкомПослеСмерти()) {
         отказ(who, мир, почему + ": после твоей смерти — пешком");
         return false;
      } else if (видишь(ты, who.getPos(), who.getHeight())) {
         отказ(who, мир, почему + ": ты смотришь в его сторону");
         return false;
      } else if (Теснота.подЗемлёй(мир, ты.getBlockPos()) && !OpenSkills.шахта()) {
         отказ(who, мир, почему + ": ты под землёй, а навыка «Шахта» нет");
         return false;
      } else {
         BlockPos куда = кТебе(мир, who, ты);
         if (куда == null) {
            отказ(who, мир, почему + ": места рядом с тобой, где ты не видишь, не нашлось");
            return false;
         } else {
            double было = who.distanceTo(ты);
            who.stop();
            who.requestTeleport(куда.getX() + 0.5, Terrain.footHeight(мир, куда), куда.getZ() + 0.5);
            who.setVelocity(Vec3d.ZERO);
            who.onLanding();
            McFriend.LOGGER
               .info(
                  "Боря: {} — дороги нет, перенёсся к тебе: был в {} бл, стал в {} бл, {}",
                  new Object[]{почему, String.format("%.0f", было), String.format("%.1f", who.distanceTo(ты)), куда.toShortString()}
               );
            return true;
         }
      }
   }

   private static boolean тыБежишь(BoryaEntity who, ServerWorld мир, PlayerEntity ты) {
      long сейчас = мир.getTime();
      ArrayDeque<Teleport.Был> было = ТЫ_БЫЛ.computeIfAbsent(who.getUuid(), кто -> new ArrayDeque<>());
      if (!было.isEmpty() && (!было.peekLast().кто().equals(ты.getUuid()) || сейчас - было.peekLast().когда() > 25L)) {
         было.clear();
      }

      было.addLast(new Teleport.Был(сейчас, ты.getUuid(), ты.getPos()));

      while (было.size() > 4) {
         было.removeFirst();
      }

      if (было.size() < 4) {
         return false;
      }

      Vec3d прошлая = null;

      for (Teleport.Был точка : было) {
         if (прошлая != null) {
            double шаг = Math.hypot(точка.где().x - прошлая.x, точка.где().z - прошлая.z);
            if (шаг < 4.0 || шаг > 12.0) {
               return false;
            }
         }

         прошлая = точка.где();
      }

      Vec3d первая = было.peekFirst().где();
      Vec3d последняя = было.peekLast().где();
      return Math.hypot(последняя.x - первая.x, последняя.z - первая.z) >= 15.0;
   }

   private static boolean наБегуМожно(BoryaEntity who, ServerWorld мир, PlayerEntity ты, boolean бежитСам) {
      Long был = НА_БЕГУ_В.get(who.getUuid());
      return бежитСам && был != null && мир.getTime() - был < 60L ? false : !Where.подЗемлёй(мир, ты.getBlockPos()) && !Where.подЗемлёй(мир, who.getBlockPos());
   }

   static void отказ(BoryaEntity who, ServerWorld мир, String почему) {
      long сейчас = мир.getTime();
      String было = ОТКАЗ.get(who.getUuid());
      Long когда = ОТКАЗ_В.get(who.getUuid());
      if (!почему.equals(было) || когда == null || сейчас - когда >= 200L) {
         ОТКАЗ.put(who.getUuid(), почему);
         ОТКАЗ_В.put(who.getUuid(), сейчас);
         McFriend.LOGGER.info("Боря: перенос к тебе не вышел — {}", почему);
      }
   }

   public static boolean домой(BoryaEntity who, HomeMemory.Дом дом) {
      if (who.getWorld() instanceof ServerWorld мир && !who.пешкомПослеСмерти()) {
         PlayerEntity ты = ближний(мир, who);
         return ты != null && !(who.distanceTo(ты) <= 120.0)
            ? перенести(мир, who, ты, BlockPos.ofFloored(дом.x(), дом.низ(), дом.z()), "ты далеко, сразу домой")
            : false;
      } else {
         return false;
      }
   }

   public static boolean вМир(BoryaEntity who, BlockPos около, String почему) {
      if (!(who.getWorld() instanceof ServerWorld мир)) {
         return false;
      } else {
         if (перенести(мир, who, null, около, почему)) {
            return true;
         }

         Heat жар = Heat.of(мир);

         for (int r = 8; r <= 48; r += 8) {
            for (int шаг = 0; шаг < 16; шаг++) {
               double угол = шаг * Math.PI / 8.0;
               int x = около.getX() + (int)Math.round(Math.cos(угол) * r);
               int z = около.getZ() + (int)Math.round(Math.sin(угол) * r);
               мир.getChunk(x >> 4, z >> 4);
               BlockPos ноги = new BlockPos(x, мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
               if (Terrain.standable(мир, ноги, who.getHeight())
                  && мир.getFluidState(ноги).isEmpty()
                  && мир.getFluidState(ноги.down()).isEmpty()
                  && безопасно(мир, ноги, жар)) {
                  who.stop();
                  who.requestTeleport(ноги.getX() + 0.5, Terrain.footHeight(мир, ноги), ноги.getZ() + 0.5);
                  who.setVelocity(Vec3d.ZERO);
                  who.onLanding();
                  McFriend.LOGGER.info("Боря: {}, {} (в {} бл от места: ближе встать негде)", new Object[]{почему, ноги.toShortString(), r});
                  return true;
               }
            }
         }

         return false;
      }
   }

   public static boolean наверх(BoryaEntity who, BlockPos куда) {
      return who.getWorld() instanceof ServerWorld мир && !окноОткрыто(who) ? перенести(мир, who, ближний(мир, who), куда, "застрял внизу, сам наверх") : false;
   }

   public static boolean окноОткрыто(BoryaEntity who) {
      if (who.getServer() == null) {
         return false;
      }

      for (ServerPlayerEntity п : who.getServer().getPlayerManager().getPlayerList()) {
         if (п.currentScreenHandler instanceof ОкноБори окно && окно.чей() == who) {
            return true;
         }
      }

      return false;
   }

   public static boolean выбраться(BoryaEntity who, HomeMemory.Дом дом) {
      if (who.getWorld() instanceof ServerWorld мир && дом != null && !окноОткрыто(who)) {
         PlayerEntity ты = ближний(мир, who);
         if (ты != null && видишь(ты, who.getPos(), who.getHeight())) {
            return false;
         }

         int x = who.getBlockX();
         int z = who.getBlockZ();
         if (Where.подЗемлёй(мир, who.getBlockPos())) {
            мир.getChunk(x >> 4, z >> 4);
            return перенести(
               мир, who, ты, new BlockPos(x, мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z), z), "застрял под землёй по дороге домой, сам наверх"
            );
         }

         double dx = дом.x() - who.getX();
         double dz = дом.z() - who.getZ();
         double до = Math.hypot(dx, dz);
         Heat жар = Heat.of(мир);
         if (до < 1.0) {
            return false;
         }

         for (int r = 16; r <= Math.min(64.0, до); r += 8) {
            for (double угол : new double[]{0.0, 0.35, -0.35, 0.7, -0.7}) {
               double c = Math.cos(угол);
               double s = Math.sin(угол);
               int tx = MathHelper.floor(who.getX() + (dx * c - dz * s) / до * r);
               int tz = MathHelper.floor(who.getZ() + (dx * s + dz * c) / до * r);
               мир.getChunk(tx >> 4, tz >> 4);
               BlockPos ноги = new BlockPos(tx, мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, tx, tz), tz);
               if (Terrain.standable(мир, ноги, who.getHeight())
                  && мир.getFluidState(ноги).isEmpty()
                  && мир.getFluidState(ноги.down()).isEmpty()
                  && безопасно(мир, ноги, жар)
                  && (ты == null || !видишь(ты, Vec3d.ofBottomCenter(ноги), who.getHeight()))) {
                  who.stop();
                  who.requestTeleport(ноги.getX() + 0.5, Terrain.footHeight(мир, ноги), ноги.getZ() + 0.5);
                  who.setVelocity(Vec3d.ZERO);
                  who.onLanding();
                  McFriend.LOGGER.info("Боря: застрял по дороге домой — выбрался в сторону дома на {} бл, {}", r, ноги.toShortString());
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean наЭкране(PlayerEntity ты, BoryaEntity who) {
      Vec3d ноги = who.getPos();
      double рост = who.getHeight();
      return вКонусе(ты, ноги.add(0.0, 0.2, 0.0)) || вКонусе(ты, ноги.add(0.0, рост / 2.0, 0.0)) || вКонусе(ты, ноги.add(0.0, рост - 0.1, 0.0));
   }

   private static boolean вКонусе(PlayerEntity ты, Vec3d точка) {
      Vec3d глаза = ты.getEyePos();
      Vec3d до = точка.subtract(глаза);
      double длина = до.length();
      if (длина < 0.01) {
         return true;
      } else {
         return ты.getRotationVec(1.0F).dotProduct(до) / длина < Math.cos(Math.toRadians(40.0)) ? false : Sights.видноТочку(ты, глаза, точка);
      }
   }

   private static PlayerEntity ближний(ServerWorld мир, BoryaEntity who) {
      return мир.getClosestPlayer(who.getX(), who.getY(), who.getZ(), -1.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
   }

   private static boolean перенести(ServerWorld мир, BoryaEntity who, PlayerEntity ты, BlockPos около, String почему) {
      if (ты != null && видишь(ты, who.getPos(), who.getHeight())) {
         return false;
      }

      for (int dx = -6; dx <= 6; dx += 6) {
         for (int dz = -6; dz <= 6; dz += 6) {
            мир.getChunk(около.add(dx, 0, dz));
         }
      }

      Heat жар = Heat.of(мир);
      double рост = who.getHeight();
      BlockPos куда = Spots.near(
         мир,
         Spots.of(мир),
         около,
         0,
         6,
         3,
         3,
         около,
         рост,
         место -> безопасно(мир, место, жар)
            && (ты == null || !НЕ_НА_ГЛАЗАХ || !видишь(ты, new Vec3d(место.getX() + 0.5, Terrain.footHeight(мир, место), место.getZ() + 0.5), рост))
      );
      if (куда == null) {
         return false;
      }

      who.stop();
      who.requestTeleport(куда.getX() + 0.5, Terrain.footHeight(мир, куда), куда.getZ() + 0.5);
      who.setVelocity(Vec3d.ZERO);
      who.onLanding();
      McFriend.LOGGER.info("Боря: {}, {}", почему, куда.toShortString());
      return true;
   }

   private static BlockPos куда(ServerWorld мир, BoryaEntity who, PlayerEntity ты) {
      Random жребий = who.getRandom();
      Heat жар = Heat.of(мир);
      double кБоре = Math.atan2(who.getZ() - ты.getZ(), who.getX() - ты.getX());

      for (int попытка = 0; попытка < 32; попытка++) {
         double угол = кБоре + (жребий.nextDouble() - 0.5) * Math.PI;
         double даль = 10.0 + жребий.nextDouble() * 6.0;
         int x = MathHelper.floor(ты.getX() + Math.cos(угол) * даль);
         int z = MathHelper.floor(ты.getZ() + Math.sin(угол) * даль);
         if (мир.isChunkLoaded(new BlockPos(x, ты.getBlockY(), z))) {
            int поверх = мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(поверх - ты.getBlockY()) <= 4) {
               BlockPos ноги = Spots.ground(мир, x, z, поверх, 0, 0, who.getHeight());
               if (ноги != null && безопасно(мир, ноги, жар) && !видишь(ты, new Vec3d(x + 0.5, Terrain.footHeight(мир, ноги), z + 0.5), who.getHeight())) {
                  return ноги;
               }
            }
         }
      }

      return null;
   }

   private static BlockPos кТебе(ServerWorld мир, BoryaEntity who, PlayerEntity ты) {
      double рост = who.getHeight();
      boolean низ = Теснота.подЗемлёй(мир, ты.getBlockPos());
      BlockPos от = Terrain.footing(мир, ты.getBlockPos(), рост);
      if (!Terrain.standable(мир, от, рост)) {
         return null;
      }

      Random жребий = who.getRandom();
      List<Teleport.Место> места = new ArrayList<>();
      Heat жар = Heat.of(мир);
      Дорога.обойти(
         мир, от, рост, ТУДА_И_ОБРАТНО, 2000, false, клетка -> Math.hypot(клетка.getX() + 0.5 - ты.getX(), клетка.getZ() + 0.5 - ты.getZ()) <= 16.0, туда -> {
            if (!Terrain.climbable(мир, туда) && !Terrain.door(мир, туда) && безопасно(мир, туда, жар)) {
               места.add(new Teleport.Место(туда, низ ? ценаВнизу(who, ты, туда, жребий) : цена(who, ты, туда, жребий)));
            }

            return false;
         }
      );
      места.sort(Comparator.comparingDouble(Teleport.Место::цена).reversed());

      for (Teleport.Место место : места) {
         BlockPos где = место.где();
         if (!видишь(ты, new Vec3d(где.getX() + 0.5, Terrain.footHeight(мир, где), где.getZ() + 0.5), рост)) {
            return где;
         }
      }

      return null;
   }

   private static double цена(BoryaEntity who, PlayerEntity ты, BlockPos где, Random жребий) {
      double dx = где.getX() + 0.5 - ты.getX();
      double dz = где.getZ() + 0.5 - ты.getZ();
      double даль = Math.hypot(dx, dz);
      if (даль < 10.0) {
         return даль;
      }

      boolean своя = dx * (who.getX() - ты.getX()) + dz * (who.getZ() - ты.getZ()) > 0.0;
      return (своя ? 200.0 : 100.0) + жребий.nextDouble();
   }

   private static double ценаВнизу(BoryaEntity who, PlayerEntity ты, BlockPos где, Random жребий) {
      double dx = где.getX() + 0.5 - ты.getX();
      double dz = где.getZ() + 0.5 - ты.getZ();
      double даль = Math.hypot(dx, dz);
      if (даль < 3.0) {
         return даль;
      }

      if (даль > 7.5) {
         return 50.0 - даль;
      }

      boolean своя = dx * (who.getX() - ты.getX()) + dz * (who.getZ() - ты.getZ()) > 0.0;
      return (своя ? 200.0 : 100.0) + жребий.nextDouble();
   }

   private static boolean безопасно(ServerWorld мир, BlockPos ноги, Heat жар) {
      BlockState под = мир.getBlockState(ноги.down());
      BlockState тут = мир.getBlockState(ноги);
      return !Terrain.burning(мир, ноги)
         && !Terrain.burning(мир, ноги.down())
         && !под.isOf(Blocks.MAGMA_BLOCK)
         && !под.isOf(Blocks.CAMPFIRE)
         && !под.isOf(Blocks.SOUL_CAMPFIRE)
         && !под.isOf(Blocks.CACTUS)
         && !тут.isOf(Blocks.FIRE)
         && !тут.isOf(Blocks.SOUL_FIRE)
         && !тут.isOf(Blocks.POWDER_SNOW)
         && !тут.isOf(Blocks.SWEET_BERRY_BUSH)
         && !тут.isOf(Blocks.COBWEB)
         && жар.body(ноги) >= 3;
   }

   private static boolean видишь(PlayerEntity ты, Vec3d ноги, double рост) {
      return видишь(ты, ноги.add(0.0, 0.2, 0.0)) || видишь(ты, ноги.add(0.0, рост / 2.0, 0.0)) || видишь(ты, ноги.add(0.0, рост - 0.1, 0.0));
   }

   private static boolean видишь(PlayerEntity ты, Vec3d точка) {
      Vec3d глаза = ты.getEyePos();
      Vec3d до = точка.subtract(глаза);
      double длина = до.length();
      if (длина < 0.01) {
         return true;
      } else {
         return ты.getRotationVec(1.0F).dotProduct(до) / длина < Math.cos(Math.toRadians(80.0)) ? false : Sights.видноТочку(ты, глаза, точка);
      }
   }

   private record Был(long когда, UUID кто, Vec3d где) {
   }

   private record Место(BlockPos где, double цена) {
   }
}
