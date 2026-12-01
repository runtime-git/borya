package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Moves;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.world.Heightmap.Type;

public final class ЗлойВШахте {
   static final int ДАЛЬ = 20;
   static final int КЛЕТОК = 15000;
   static final int ШАГОВ = 40;
   static final int ШАГОВ_ОТСТАЛ = 80;
   static final int ВЕРИТ_СТЕНЕ = 200;
   static final int ДАЛЬ_ОТСТАЛ = 40;
   static final int КЛЕТОК_ОТСТАЛ = 20000;
   static final int СТЕНА_НЕ_БОЛЬШЕ = 4;
   static final int СТЕНА_ОТ = 2;
   static final int СТЕНА_ДО = 8;
   static final int РАНЬШЕ_ЗЛОГО = 3;
   static final double ХОД_ОТ = 40.0;
   static final int ПЕРЕСЧЁТ = 10;
   static final long В_КОРОБКЕ = 600L;
   static final int ОТСТУПИТЬ = 8;
   static final int ОТ_СТРЕЛКА = 3;
   static final int ОТ_СТРЕЛКА_ШАГОВ = 8;
   static final double РУДА_НЕ_БЛИЖЕ = 10.0;
   static final double ПЕЩЕРА_НЕ_БЛИЖЕ = 12.0;
   static final int СОГНАЛИ_ДОМОЙ = 3;
   static final long СОГНАЛИ_РАЗ_В = 600L;
   private static final Map<UUID, long[]> ДОСТАНЕТ = new HashMap<>();
   private static final Map<UUID, Integer> ЗА_СТЕНОЙ_ДО = new HashMap<>();
   private static final List<ХодЗлого> ХОДЫ = new ArrayList<>();
   static final int МНОГО = 2;
   static final double МНОГО_БЛИЖЕ = 16.0;
   static final int ПЕШКОМ_ШАГОВ = 40;
   static final int ПЕШКОМ_ВНИЗ = 8;
   static final int ПЕШКОМ_КЛЕТОК = 6000;
   static final int ПЕШКОМ_ДАЛЬ = 24;
   static final int ПЕШКОМ_РАЗ_В = 20;
   public static volatile boolean ПО_ВОЗДУХУ;
   private static final Map<UUID, long[]> ПЕШКОМ = new HashMap<>();
   static final int НЕ_ОТСТУПАТЬ = 200;
   static final int НЕ_ДОШЁЛ_РАЗ = 3;
   private static final Map<UUID, long[]> ОТСТУПАЛ = new HashMap<>();

   private ЗлойВШахте() {
   }

   public static boolean свои(BoryaEntity who) {
      if (!(who.getWorld() instanceof ServerWorld мир)) {
         return false;
      } else {
         СвояШахта ш = who.свояШахта();
         СвояШахта.Поход п = ш.поход();
         if (п != null && (п.шаг == СвояШахта.Шаг.ВНИЗ || п.шаг == СвояШахта.Шаг.НАВЕРХ) && ш.есть() && Foe.игрок(who, 32.0) == null) {
            BlockPos я = who.getBlockPos();
            return Where.подЗемлёй(мир, я)
               || я.getY() <= ш.вход().getY() - 3 && (вСвоёмХоде(ш, who) || мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, я.getX(), я.getZ()) > я.getY() + 2);
         } else {
            return false;
         }
      }
   }

   public static MobEntity злойУ(BoryaEntity who, BlockPos где, double r) {
      if (!свои(who)) {
         return null;
      }

      for (MobEntity м : who.враги().злые()) {
         if (м.isAlive() && who.враги().знает(м) && !Fight.возьмётся(who, м) && м.getBlockPos().isWithinDistance(где, r)) {
            return м;
         }
      }

      return null;
   }

   static boolean вСвоёмХоде(СвояШахта ш, BoryaEntity who) {
      return ш.место(who.getBlockPos()) || ш.гдеЯ(who) >= 0 || ш.этажГде(who) >= 0;
   }

   private static boolean открыта(ServerWorld мир, BlockPos к) {
      return мир.canSetBlock(к) && мир.getBlockState(к).getCollisionShape(мир, к).isEmpty();
   }

   private static boolean пролезет(ServerWorld мир, Mutable к) {
      if (!открыта(мир, к)) {
         return false;
      }

      int y = к.getY();
      boolean над = открыта(мир, к.setY(y + 1));
      boolean под = над || открыта(мир, к.setY(y - 1));
      к.setY(y);
      return под;
   }

   private static ЗлойВШахте.Поиск искать(ServerWorld мир, BoryaEntity who, Box цель, Set<Long> закрыто, int дальше, int неБольше, int шаговНеБольше) {
      BlockPos от = who.getBlockPos();
      Set<Long> цели = new HashSet<>();
      Box коробка = цель.contract(0.1);

      for (int x = MathHelper.floor(коробка.minX); x <= MathHelper.floor(коробка.maxX); x++) {
         for (int y = MathHelper.floor(коробка.minY); y <= MathHelper.floor(коробка.maxY); y++) {
            for (int z = MathHelper.floor(коробка.minZ); z <= MathHelper.floor(коробка.maxZ); z++) {
               цели.add(BlockPos.asLong(x, y, z));
            }
         }
      }

      int цx = MathHelper.floor((цель.minX + цель.maxX) / 2.0);
      int цy = MathHelper.floor(цель.minY);
      int цz = MathHelper.floor((цель.minZ + цель.maxZ) / 2.0);
      PriorityQueue<ЗлойВШахте.Узел> очередь = new PriorityQueue<>();
      Map<Long, Long> откуда = new HashMap<>();
      Map<Long, Integer> шаги = new HashMap<>();
      int номер = 0;

      for (BlockPos старт : new BlockPos[]{от, от.up()}) {
         long к = старт.asLong();
         if (!закрыто.contains(к)) {
            шаги.put(к, 0);
            очередь.add(new ЗлойВШахте.Узел(Math.abs(старт.getX() - цx) + Math.abs(старт.getY() - цy) + Math.abs(старт.getZ() - цz), 0, к, номер++));
         }
      }

      Mutable туда = new Mutable();
      int клеток = 0;

      while (!очередь.isEmpty()) {
         ЗлойВШахте.Узел у = очередь.poll();
         if (шаги.getOrDefault(у.где, Integer.MAX_VALUE) >= у.шагов) {
            if (цели.contains(у.где)) {
               List<BlockPos> путь = new ArrayList<>();

               for (Long к = у.где; к != null; к = откуда.get(к)) {
                  путь.add(BlockPos.fromLong(к));
               }

               Collections.reverse(путь);
               return new ЗлойВШахте.Поиск(ЗлойВШахте.Итог.ДА, путь);
            }

            if (клеток++ > неБольше) {
               return new ЗлойВШахте.Поиск(ЗлойВШахте.Итог.НЕ_ЗНАЮ, null);
            }

            int x = BlockPos.unpackLongX(у.где);
            int y = BlockPos.unpackLongY(у.где);
            int z = BlockPos.unpackLongZ(у.где);

            for (Direction d : Direction.values()) {
               int nx = x + d.getOffsetX();
               int ny = y + d.getOffsetY();
               int nz = z + d.getOffsetZ();
               if (Math.abs(nx - от.getX()) <= дальше && Math.abs(ny - от.getY()) <= дальше && Math.abs(nz - от.getZ()) <= дальше) {
                  long к = BlockPos.asLong(nx, ny, nz);
                  if (у.шагов + 1 <= шаговНеБольше && !закрыто.contains(к) && шаги.getOrDefault(к, Integer.MAX_VALUE) > у.шагов + 1) {
                     туда.set(nx, ny, nz);
                     if (цели.contains(к) || пролезет(мир, туда)) {
                        шаги.put(к, у.шагов + 1);
                        откуда.put(к, у.где);
                        очередь.add(new ЗлойВШахте.Узел(у.шагов + 1 + Math.abs(nx - цx) + Math.abs(ny - цy) + Math.abs(nz - цz), у.шагов + 1, к, номер++));
                     }
                  }
               }
            }
         }
      }

      return new ЗлойВШахте.Поиск(ЗлойВШахте.Итог.НЕТ, null);
   }

   public static boolean заСтеной(BoryaEntity who, MobEntity м) {
      if (м != null && м.isAlive() && свои(who)) {
         Integer верит = ЗА_СТЕНОЙ_ДО.get(м.getUuid());
         if (верит != null) {
            if (who.age < верит && верит - who.age <= 200) {
               return true;
            }

            ЗА_СТЕНОЙ_ДО.remove(м.getUuid());
         }

         long[] было = ДОСТАНЕТ.get(м.getUuid());
         if (было != null && who.age >= было[0] && who.age - было[0] < 10L) {
            return было[1] == 0L;
         }

         if (ДОСТАНЕТ.size() > 64) {
            ДОСТАНЕТ.clear();
         }

         ЗлойВШахте.Итог итог = искать((ServerWorld)who.getWorld(), who, м.getBoundingBox(), Set.of(), 20, 15000, 40).итог;
         ДОСТАНЕТ.put(м.getUuid(), new long[]{who.age, итог == ЗлойВШахте.Итог.НЕТ ? 0L : 1L});
         return итог == ЗлойВШахте.Итог.НЕТ;
      } else {
         return false;
      }
   }

   private static int блоков(BoryaEntity who) {
      int всего = Moves.canLayWith(who.getMainHandStack()) ? who.getMainHandStack().getCount() : 0;

      for (int i = 0; i < who.bag().size(); i++) {
         ItemStack с = who.bag().getStack(i);
         if (Moves.canLayWith(с)) {
            всего += с.getCount();
         }
      }

      return всего;
   }

   private static List<BlockPos> сечение(ServerWorld мир, BlockPos клетка, Axis ось) {
      List<BlockPos> стена = new ArrayList<>();
      Set<Long> было = new HashSet<>();
      стена.add(клетка.toImmutable());
      было.add(клетка.asLong());

      for (int i = 0; i < стена.size(); i++) {
         for (Direction d : Direction.values()) {
            if (d.getAxis() != ось) {
               BlockPos рядом = стена.get(i).offset(d);
               if (было.add(рядом.asLong()) && открыта(мир, рядом)) {
                  стена.add(рядом);
                  if (стена.size() > 4) {
                     return null;
                  }
               }
            }
         }
      }

      return стена;
   }

   private static List<BlockPos> стена(ServerWorld мир, BoryaEntity who, Box цель, int дальше, int неБольше, int шагов) {
      ЗлойВШахте.Поиск путь = искать(мир, who, цель, Set.of(), дальше, неБольше, шагов);
      if (путь.итог == ЗлойВШахте.Итог.НЕТ) {
         return List.of();
      }

      if (путь.итог != ЗлойВШахте.Итог.ДА) {
         return null;
      }

      int есть = блоков(who);
      BlockPos я = who.getBlockPos();
      List<BlockPos> лучшая = null;

      for (int i = 2; i <= Math.min(путь.путь.size() - 2, 8); i++) {
         BlockPos к = путь.путь.get(i);
         BlockPos пред = путь.путь.get(i - 1);
         Axis ось = к.getX() != пред.getX() ? Axis.X : (к.getY() != пред.getY() ? Axis.Y : Axis.Z);
         List<BlockPos> стена = сечение(мир, к, ось);
         if (стена != null && стена.size() <= есть && (лучшая == null || стена.size() < лучшая.size())) {
            Set<Long> закрыто = new HashSet<>();
            boolean занято = false;

            for (BlockPos с : стена) {
               закрыто.add(с.asLong());
               занято |= с.equals(я) || с.equals(я.up()) || !мир.getNonSpectatingEntities(LivingEntity.class, new Box(с)).isEmpty();
            }

            if (!занято && искать(мир, who, цель, закрыто, дальше, неБольше, шагов).итог == ЗлойВШахте.Итог.НЕТ) {
               лучшая = стена;
               if (стена.size() <= 2) {
                  break;
               }
            }
         }
      }

      if (лучшая == null) {
         return null;
      }

      лучшая.sort((а, б) -> Integer.compare(а.getY(), б.getY()));
      Placed твоё = Placed.of(мир);
      List<BlockPos> поставил = new ArrayList<>();

      for (BlockPos с : лучшая) {
         if (!Burrow.поставить(who, мир, с)) {
            break;
         }

         твоё.отметить(с);
         who.свояШахта().стена(с);
         поставил.add(с);
      }

      ДОСТАНЕТ.clear();
      return поставил.size() == лучшая.size() ? поставил : null;
   }

   public static boolean ходыЕсть() {
      return !ХОДЫ.isEmpty();
   }

   static Лаз лаз(BoryaEntity who, ServerWorld мир) {
      BlockPos я = who.getBlockPos();
      List<Vec3d> злые = new ArrayList<>();

      for (MobEntity м : who.враги().злые()) {
         if (м.isAlive() && who.враги().знает(м) && !Fight.возьмётся(who, м) && м.getBlockPos().isWithinDistance(я, 40.0)) {
            злые.add(м.getPos());
         }
      }

      return new Лаз(мир, who, who.свояШахта(), я, ХОДЫ, злые);
   }

   public static void ходЗлых(BoryaEntity who, ServerWorld мир, int камня) {
      СвояШахта ш = who.свояШахта();
      BlockPos я = who.getBlockPos();
      List<BlockPos> места = new ArrayList<>();

      for (MobEntity м : who.враги().злые()) {
         if (м.isAlive() && who.враги().знает(м) && !Fight.возьмётся(who, м) && м.getBlockPos().isWithinDistance(я, 40.0)) {
            места.add(м.getBlockPos());
         }
      }

      for (BlockPos о : ш.опасные()) {
         if (о.isWithinDistance(я, 40.0)) {
            места.add(о);
         }
      }

      Set<BlockPos> стенки = new HashSet<>();
      List<ХодЗлого> ходы = new ArrayList<>();
      int клеток = 0;
      int общих = 0;

      label69:
      for (BlockPos место : места) {
         for (ХодЗлого был : ходы) {
            if (был.есть(место) || был.есть(место.up())) {
               continue label69;
            }
         }

         ХодЗлого ход = ХодЗлого.от(мир, место, я);
         if (!ход.пуст()) {
            ходы.add(ход);
            if (ход.общий()) {
               общих++;
            } else {
               клеток += ход.клеток();
               ход.стенки(мир, камня, стенки);
            }
         }
      }

      boolean сменилось = стенки.size() != ш.неКопать().size();
      ш.запретить(стенки);
      ХОДЫ.clear();

      for (ХодЗлого ход : ходы) {
         if (!ход.общий()) {
            ХОДЫ.add(ход);
         }
      }

      if (сменилось) {
         McFriend.LOGGER
            .info(
               "Боря: своя шахта — ход злых: мест {}, ходов {} (в одном ходе со мной {}), клеток {}; камень у хода не ломаю: {} бл, держу {} бл; я в {}",
               new Object[]{места.size(), ходы.size(), общих, клеток, стенки.size(), камня, я.toShortString()}
            );
      }
   }

   private static String имя(MobEntity м) {
      return м.getType().getName().getString();
   }

   private static String даль(BoryaEntity who, MobEntity м) {
      return String.format(Locale.ROOT, "%.1f", м.distanceTo(who));
   }

   public static boolean заложить(BoryaEntity who, ServerWorld мир, MobEntity м) {
      if (м != null && м.isAlive() && свои(who)) {
         СвояШахта ш = who.свояШахта();
         Enemies враги = who.враги();
         if (враги.нацелился(who) != null || враги.стрелок(who) != null || !(м.squaredDistanceTo(who) > 256.0) && !заСтеной(who, м)) {
            List<BlockPos> стена = стена(мир, who, м.getBoundingBox(), 20, 15000, 40);
            if (стена == null) {
               return false;
            } else if (стена.isEmpty()) {
               McFriend.LOGGER
                  .info(
                     "Боря: своя шахта — {} в {} бл до меня не достанет (прохода нет): не бегу; я в {}",
                     new Object[]{имя(м), даль(who, м), who.getBlockPos().toShortString()}
                  );
               return true;
            } else {
               BlockPos где = м.getBlockPos();
               ш.опасно(где);
               ш.согнал(где, стена, мир.getTime());
               ЗА_СТЕНОЙ_ДО.put(м.getUuid(), who.age + 200);
               McFriend.LOGGER
                  .info(
                     "Боря: своя шахта — {} в {} бл, отбиться не могу: закладываю ход, блоков {}, в {}; злой в {}, я в {}",
                     new Object[]{имя(м), даль(who, м), стена.size(), стена.get(0).toShortString(), где.toShortString(), who.getBlockPos().toShortString()}
                  );
               who.eyes().выходка(5, 1.0F);
               return true;
            }
         } else {
            отстали(who, мир, м);
            return true;
         }
      } else {
         return false;
      }
   }

   public static BlockPos кудаБежать(BoryaEntity who, ServerWorld мир, MobEntity м) {
      return кудаБежать(who, мир, м, false);
   }

   public static BlockPos кудаБежать(BoryaEntity who, ServerWorld мир, MobEntity м, boolean рядом) {
      if (м != null && свои(who)) {
         long[] было = ОТСТУПАЛ.get(who.getUuid());
         if (было != null && who.age < было[5] && было[5] - who.age <= 200L) {
            return null;
         }

         СвояШахта ш = who.свояШахта();
         BlockPos я = who.getBlockPos();
         boolean стреляет = Enemies.стрелок(м) && м.isAlive() && м.canSee(who);
         boolean подСтрелами = рядом || стреляет;
         int последняя = ш.ступени().size() - 1;
         List<BlockPos> места = new ArrayList<>();
         if (!вСвоёмХоде(ш, who)) {
            BlockPos окно = ш.окно();
            if (окно != null) {
               int этаж = ш.этажКлетки(окно);
               int w = ш.ступени().indexOf(окно);
               if (этаж >= 0 && ш.этаж(этаж).начат()) {
                  места.add(ш.этаж(этаж).площадка());
               }

               if (w >= 0) {
                  if (подСтрелами) {
                     места.add(ш.ступени().get(Math.max(0, w - 3)));
                     места.add(ш.ступени().get(Math.min(последняя, w + 3)));
                  }

                  места.add(ш.ступени().get(Math.max(0, w - 8)));
                  места.add(ш.ступени().get(Math.min(последняя, w + 8)));
               }

               места.add(окно);
            }

            места.add(ш.ступени().get(ш.ближняя(who)));
         } else {
            int k = ш.гдеЯ(who);
            int этаж = k < 0 ? ш.этажГде(who) : -1;
            if (k < 0) {
               k = этаж >= 0 && ш.этаж(этаж).начат() ? ш.ступени().indexOf(ш.этаж(этаж).площадка()) : ш.ближняя(who);
            }

            if (k < 0) {
               return null;
            }

            if (подСтрелами) {
               места.add(ш.ступени().get(Math.max(0, k - 3)));
            }

            места.add(ш.ступени().get(Math.max(0, k - 8)));
            места.add(ш.ступени().get(Math.min(последняя, k + 8)));
            if (этаж >= 0 && ш.этаж(этаж).начат()) {
               места.add(ш.этаж(этаж).площадка());
            }
         }

         ХодЗлого ход = ХодЗлого.от(мир, м.getBlockPos(), я);
         BlockPos цель = null;
         int дальше = -1;

         label138:
         for (BlockPos место : места) {
            if (!место.isWithinDistance(я, 2.5)) {
               ЗлойВШахте.Поиск путь = искать(мир, who, new Box(место).contract(0.2), Set.of(), 20, 15000, 40);
               if (путь.итог == ЗлойВШахте.Итог.ДА && (!подСтрелами || путь.путь.size() <= 8)) {
                  for (int i = 0; i < путь.путь.size(); i++) {
                     int злому = ход.шагов(путь.путь.get(i));
                     if (злому >= 0 && злому < i + 3) {
                        continue label138;
                     }
                  }

                  int злому = ход.шагов(место);
                  int даль = злому < 0 ? Integer.MAX_VALUE : злому;
                  if (даль > дальше) {
                     цель = место;
                     дальше = даль;
                  }
               }
            }
         }

         if (цель == null) {
            if (стреляет) {
               McFriend.LOGGER
                  .info(
                     "Боря: своя шахта — {} в {} бл видит меня и стреляет: своего хода рядом нет, не бегу, закрываюсь тут; я в {}",
                     new Object[]{имя(м), даль(who, м), я.toShortString()}
                  );
            }

            return null;
         } else {
            McFriend.LOGGER
               .info(
                  стреляет
                     ? "Боря: своя шахта — {} в {} бл видит меня и стреляет: свой ход рядом — туда, к {}, и заложу за собой; я в {}"
                     : (
                        рядом
                           ? "Боря: своя шахта — злых рядом несколько, ближний {} в {} бл: в пещеру не выхожу, отхожу в свой ход, к {}, и заложу за собой; я в {}"
                           : "Боря: своя шахта — {} в {} бл, тут не заложить: отступаю в свой ход, к {}; я в {}"
                     ),
                  new Object[]{имя(м), даль(who, м), цель.toShortString(), я.toShortString()}
               );
            ОТСТУПАЛ.put(who.getUuid(), new long[]{who.age, я.getX(), я.getY(), я.getZ(), было == null ? 0L : было[4], 0L});
            return цель;
         }
      } else {
         return null;
      }
   }

   public static boolean домойОтВхода(BoryaEntity who, ServerWorld мир, MobEntity м, BlockPos куда) {
      СвояШахта ш = who.свояШахта();
      if (ш.есть() && куда.isWithinDistance(ш.вход(), 2.5)) {
         СвояШахта.Поход п = ш.поход();
         if (п != null && п.шаг == СвояШахта.Шаг.ВНИЗ) {
            BlockPos где = м.getBlockPos();
            ш.опасно(где);
            ш.согнал(где, List.of(), мир.getTime());
         }

         McFriend.LOGGER
            .info(
               "Боря: своя шахта — {} в {} бл, отступать по своей лестнице — до самого входа ({}): бегу домой, как на земле; я в {}",
               new Object[]{имя(м), даль(who, м), куда.toShortString(), who.getBlockPos().toShortString()}
            );
         return true;
      } else {
         return false;
      }
   }

   public static MobEntity многоЗлых(BoryaEntity who, ServerWorld мир) {
      if (!свои(who)) {
         return null;
      }

      List<MobEntity> рядом = new ArrayList<>();

      for (MobEntity м : who.враги().злые()) {
         if (вСчёт(who, мир, м)) {
            рядом.add(м);
         }
      }

      if (рядом.size() < 2) {
         return null;
      }

      рядом.sort(Comparator.comparingDouble(мx -> мx.squaredDistanceTo(who)));
      return рядом.get(0);
   }

   private static boolean вСчёт(BoryaEntity who, ServerWorld мир, MobEntity м) {
      return м.isAlive()
         && who.враги().знает(м)
         && !Fight.возьмётся(who, м)
         && м.squaredDistanceTo(who) <= 256.0
         && Where.подЗемлёй(мир, м.getBlockPos())
         && дойдёт(who, мир, м);
   }

   public static int злыхРядом(BoryaEntity who) {
      if (who.getWorld() instanceof ServerWorld мир) {
         int var5 = 0;

         for (MobEntity м : who.враги().злые()) {
            if (вСчёт(who, мир, м)) {
               var5++;
            }
         }

         return var5;
      } else {
         return 0;
      }
   }

   static boolean дойдёт(BoryaEntity who, ServerWorld мир, MobEntity м) {
      if (ПО_ВОЗДУХУ) {
         return !заСтеной(who, м);
      }

      if (Enemies.стрелок(м) && м.canSee(who)) {
         return true;
      }

      if (м instanceof SpiderEntity) {
         return !заСтеной(who, м);
      }

      long[] было = ПЕШКОМ.get(м.getUuid());
      if (было != null && who.age >= было[0] && who.age - было[0] < 20L) {
         return было[1] != 0L;
      }

      if (ПЕШКОМ.size() > 64) {
         ПЕШКОМ.clear();
      }

      boolean да = пешком(мир, м.getBlockPos(), who.getBlockPos());
      ПЕШКОМ.put(м.getUuid(), new long[]{who.age, да ? 1L : 0L});
      return да;
   }

   private static boolean стоять(ServerWorld мир, Mutable к) {
      int y = к.getY();
      boolean да = открыта(мир, к) && открыта(мир, к.setY(y + 1)) && !открыта(мир, к.setY(y - 1));
      к.setY(y);
      return да;
   }

   private static boolean пешком(ServerWorld мир, BlockPos от, BlockPos цель) {
      Mutable к = new Mutable();
      long старт = Long.MIN_VALUE;

      for (int dy = 0; dy <= 3 && старт == Long.MIN_VALUE; dy++) {
         if (стоять(мир, к.set(от.getX(), от.getY() - dy, от.getZ()))) {
            старт = к.asLong();
         }
      }

      if (старт == Long.MIN_VALUE) {
         return false;
      }

      Long2IntOpenHashMap шаги = new Long2IntOpenHashMap();
      LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
      шаги.defaultReturnValue(-1);
      шаги.put(старт, 0);
      очередь.enqueue(старт);

      while (!очередь.isEmpty() && шаги.size() < 6000) {
         long тут = очередь.dequeueLong();
         int шагов = шаги.get(тут);
         int x = BlockPos.unpackLongX(тут);
         int y = BlockPos.unpackLongY(тут);
         int z = BlockPos.unpackLongZ(тут);
         if (Math.abs(x - цель.getX()) + Math.abs(z - цель.getZ()) <= 1 && Math.abs(y - цель.getY()) <= 1) {
            return true;
         }

         if (шагов < 40) {
            boolean вверх = открыта(мир, к.set(x, y + 2, z));

            for (Direction d : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
               int nx = x + d.getOffsetX();
               int nz = z + d.getOffsetZ();
               if (Math.abs(nx - от.getX()) <= 24 && Math.abs(nz - от.getZ()) <= 24) {
                  if (вверх && стоять(мир, к.set(nx, y + 1, nz))) {
                     long туда = к.asLong();
                     if (!шаги.containsKey(туда)) {
                        шаги.put(туда, шагов + 1);
                        очередь.enqueue(туда);
                     }
                  } else if (открыта(мир, к.set(nx, y, nz)) && открыта(мир, к.set(nx, y + 1, nz))) {
                     for (int вниз = 0; вниз <= 8; вниз++) {
                        if (!открыта(мир, к.set(nx, y - вниз - 1, nz))) {
                           long туда = BlockPos.asLong(nx, y - вниз, nz);
                           if (!шаги.containsKey(туда)) {
                              шаги.put(туда, шагов + 1);
                              очередь.enqueue(туда);
                           }
                           break;
                        }
                     }
                  }
               }
            }
         }
      }

      return false;
   }

   public static void неДобежал(BoryaEntity who, BlockPos куда) {
      long[] было = ОТСТУПАЛ.get(who.getUuid());
      if (было != null && куда != null) {
         BlockPos я = who.getBlockPos();
         boolean наМесте = я.isWithinDistance(new BlockPos((int)было[1], (int)было[2], (int)было[3]), 1.5);
         if (!наМесте && куда.isWithinDistance(я, 2.5)) {
            было[4] = 0L;
         } else {
            было[4]++;
            if (наМесте || было[4] >= 3L) {
               было[4] = 0L;
               было[5] = who.age + 200;
               McFriend.LOGGER
                  .info(
                     "Боря: своя шахта — отступить не вышло ({}), до точки {} далеко: не отступаю, коробка тут; я в {}",
                     new Object[]{наМесте ? "дороги бегом нет" : "не дошёл который раз", куда.toShortString(), я.toShortString()}
                  );
            }
         }
      }
   }

   public static boolean наБегу(BoryaEntity who, ServerWorld мир, MobEntity моб) {
      if (!свои(who)) {
         return false;
      }

      СвояШахта ш = who.свояШахта();
      Enemies враги = who.враги();
      MobEntity гонится = враги.нацелился(who);
      MobEntity от = гонится != null ? гонится : моб;
      if (who.age % 5 == 0 && от != null && от.isAlive() && заложить(who, мир, от)) {
         ш.спокойноС(-1L);
         return true;
      }

      boolean рядом = моб != null && моб.isAlive() && моб.squaredDistanceTo(who) <= 100.0 && !заСтеной(who, моб);
      if (гонится == null && !рядом && (!who.ранен() || враги.ближний(who, 16.0) == null)) {
         long сейчас = мир.getTime();
         if (ш.спокойноС() < 0L) {
            ш.спокойноС(сейчас);
         }

         if (сейчас - ш.спокойноС() < 40L) {
            return false;
         }

         ш.спокойноС(-1L);
         отстали(who, мир, моб);
         return true;
      } else {
         ш.спокойноС(-1L);
         return false;
      }
   }

   private static void отстали(BoryaEntity who, ServerWorld мир, MobEntity м) {
      СвояШахта ш = who.свояШахта();
      if (м == null) {
         McFriend.LOGGER.info("Боря: своя шахта — за мной никто не гонится: останавливаюсь; я в {}", who.getBlockPos().toShortString());
      } else {
         BlockPos где = м.getBlockPos();
         List<BlockPos> стена = м.isAlive() ? стена(мир, who, м.getBoundingBox(), 40, 20000, 80) : null;
         if (стена != null && !стена.isEmpty()) {
            ЗА_СТЕНОЙ_ДО.put(м.getUuid(), who.age + 200);
         }

         ш.опасно(где);
         ш.согнал(где, стена, мир.getTime());
         McFriend.LOGGER
            .info(
               "Боря: своя шахта — {} отстал (до него {} бл): останавливаюсь, туда больше не пойду; {}; злой в {}, я в {}",
               new Object[]{
                  имя(м),
                  даль(who, м),
                  стена == null
                     ? "ход за собой заложить не вышло"
                     : (стена.isEmpty() ? "прохода ко мне и так нет" : "ход за собой заложил, блоков " + стена.size()),
                  где.toShortString(),
                  who.getBlockPos().toShortString()
               }
            );
      }
   }

   public static boolean изКоробкиНаверх(BoryaEntity who, ServerWorld мир, boolean тихо) {
      if (!свои(who)) {
         return false;
      }

      СвояШахта ш = who.свояШахта();
      long сейчас = мир.getTime();
      if (ш.коробкаС() < 0L || сейчас - ш.коробкаВидел() > 40L) {
         ш.коробкаС(сейчас);
      }

      ш.коробкаВидел(сейчас);
      if (!тихо && сейчас - ш.коробкаС() >= 600L) {
         СвояШахта.Поход п = ш.поход();
         ш.коробкаС(-1L);
         ш.опасно(who.getBlockPos());
         if (п.бросил.isEmpty()) {
            п.бросил = "злые";
         }

         п.шаг = СвояШахта.Шаг.НАВЕРХ;
         ш.наверхСам(true);
         McFriend.LOGGER
            .info(
               "Боря: своя шахта — {} с в коробке, злые не уходят: выкапываюсь наверх и домой; руды {} из {} ({}/{}/{}), я в {}",
               new Object[]{30L, п.всего(), п.норма, п.добыто[0], п.добыто[1], п.добыто[2], who.getBlockPos().toShortString()}
            );
         return true;
      } else {
         return false;
      }
   }

   private enum Итог {
      ДА,
      НЕТ,
      НЕ_ЗНАЮ;
   }

   private record Поиск(ЗлойВШахте.Итог итог, List<BlockPos> путь) {
   }

   private record Узел(int оценка, int шагов, long где, int номер) implements Comparable<ЗлойВШахте.Узел> {
      public int compareTo(ЗлойВШахте.Узел другой) {
         return this.оценка != другой.оценка ? Integer.compare(this.оценка, другой.оценка) : Integer.compare(this.номер, другой.номер);
      }
   }
}
