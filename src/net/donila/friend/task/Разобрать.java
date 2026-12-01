package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Carved;
import net.donila.friend.move.Terrain;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

final class Разобрать implements Task {
   static final int RANK = 1;
   static final double ДОМ_БЛИЖЕ = 32.0;
   static final double СВОЙ_ДВОР = 48.0;
   static final int СТОЛБ = 3;
   static final double РЯДОМ_С_ВЕРХОМ = 8.0;
   static final double РУКА = 4.5;
   static final int ПАДАТЬ = 3;
   static final int ИДТИ_ДОЛЬШЕ = 400;
   static final int МЕСТ = 3;
   static final int ТЫ_НА_НЁМ = 1200;
   static final int СМОТРЕТЬ_КАЖДЫЕ = 20;
   private BlockPos цель;
   private BlockPos стать;
   private int мест;
   private final Set<BlockPos> неСтать = new HashSet<>();
   private int trip = -1;
   private long идтиДо;
   private boolean кончил;
   private final Map<BlockPos, Long> позже = new HashMap<>();
   private final Set<BlockPos> слезает = new HashSet<>();
   private long смотрелВ = -1L;
   private boolean было;
   static final int ДОЙТИ_КЛЕТОК = 4000;
   static final double ДОМ_РЯДОМ = 3.5;
   static final int ДОЙТИ_ЗА_ТИК = 500;
   private static final Set<BlockPos> ЕЩЁ_СЧИТАЮ = Collections.unmodifiableSet(new HashSet<>());
   private BlockPos дойдётДля;
   private Set<BlockPos> дойдётОткуда;
   private ArrayDeque<BlockPos> дойдётОчередь;
   private boolean дойдётГотово;
   private double дойдётМс;
   private double дойдётДолгийТик;
   private int дойдётТиков;

   @Override
   public String name() {
      return "разобрать стройку";
   }

   @Override
   public int rank() {
      return 1;
   }

   @Override
   public String doing() {
      return this.цель == null ? "разбирает своё" : "разбирает свой блок " + this.цель.toShortString();
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (!who.ordered() && !who.isSleeping() && !who.isTouchingWater() && !who.постройка().блоки().isEmpty() && who.getWorld() instanceof ServerWorld мир) {
         long var5 = мир.getTime();
         if (this.смотрелВ < 0L || var5 - this.смотрелВ >= 20L) {
            this.смотрелВ = var5;
            this.было = !this.что(who, мир).isEmpty();
         }

         return this.было;
      } else {
         return false;
      }
   }

   @Override
   public void begin(BoryaEntity who) {
      this.кончил = false;
      this.новая();
   }

   @Override
   public void tick(BoryaEntity who) {
      if (who.getWorld() instanceof ServerWorld мир) {
         long var8 = мир.getTime();
         if (this.цель != null && !Постройка.стоит(мир, this.цель)) {
            who.постройка().забыть(this.цель);
            this.новая();
         }

         if (this.цель == null) {
            if (!who.isOnGround()) {
               return;
            }

            List<BlockPos> вРаботе = this.что(who, мир);
            if (вРаботе.isEmpty()) {
               this.кончил = true;
               return;
            }

            this.цель = следующий(мир, вРаботе, new HashSet<>(who.постройка().блоки()));
         }

         BlockPos б = this.цель;

         for (PlayerEntity ты : мир.getPlayers()) {
            if (!ты.isSpectator() && ты.getBoundingBox().intersects(new Box(б).stretch(0.0, 1.0, 0.0))) {
               this.отложить(who, б, var8);
               return;
            }
         }

         Set<BlockPos> дойдёт = this.дойдёт(мир, who, б);
         if (дойдёт != ЕЩЁ_СЧИТАЮ) {
            if (who.isOnGround() && можно(мир, who.getPos(), who.getEyePos(), б, дойдёт)) {
               if (this.trip >= 0 && who.trip() == this.trip) {
                  who.stop();
               }

               this.trip = -1;
               if (Burrow.выкопать(who, мир, б, this)) {
                  who.постройка().забыть(б);
                  McFriend.LOGGER.info("Боря: разобрал свой блок {}, помню ещё {}", б.toShortString(), who.постройка().блоки().size());
                  this.новая();
               }
            } else if (this.trip < 0 || who.trip() != this.trip || var8 >= this.идтиДо) {
               if (this.стать != null) {
                  if (this.trip >= 0 && who.trip() == this.trip) {
                     who.stop();
                  }

                  this.неСтать.add(this.стать);
                  this.мест++;
               }

               this.trip = -1;
               this.стать = this.мест < 3 ? this.место(мир, who, б, дойдёт) : null;
               if (this.стать == null) {
                  this.оставить(who, б);
               } else {
                  who.строить(false);
                  who.вплавь(false);
                  who.sendTo(this.стать);
                  this.trip = who.trip();
                  this.идтиДо = var8 + 400L;
               }
            }
         }
      } else {
         this.кончил = true;
      }
   }

   @Override
   public void end(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      if (this.цель != null) {
         who.getWorld().setBlockBreakingInfo(who.getId(), this.цель, -1);
      }

      this.новая();
      this.слезает.clear();
      this.trip = -1;
      this.смотрелВ = -1L;
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   private void новая() {
      this.цель = null;
      this.стать = null;
      this.мест = 0;
      this.неСтать.clear();
      this.дойдётДля = null;
      this.дойдётОткуда = null;
      this.дойдётОчередь = null;
      this.дойдётГотово = false;
   }

   private Set<BlockPos> дойдёт(ServerWorld мир, BoryaEntity who, BlockPos б) {
      HomeMemory.Дом дом = who.дом().дом();
      if (дом == null || this.слезает.contains(б) || Math.hypot(б.getX() + 0.5 - дом.x(), б.getZ() + 0.5 - дом.z()) > 32.0) {
         return null;
      }

      if (б.equals(this.дойдётДля) && this.дойдётГотово) {
         return this.дойдётОткуда;
      }

      long начал = System.nanoTime();
      BlockView вид = new Carved(мир, Set.of(б));
      double рост = who.getHeight();
      boolean сНачала = !б.equals(this.дойдётДля) || this.дойдётОчередь == null;
      if (сНачала) {
         this.дойдётДля = б.toImmutable();
         this.дойдётОткуда = new HashSet<>();
         this.дойдётОчередь = new ArrayDeque<>();
         this.дойдётГотово = false;
         this.дойдётМс = 0.0;
         this.дойдётДолгийТик = 0.0;
         this.дойдётТиков = 0;
      }

      ArrayDeque<BlockPos> очередь = this.дойдётОчередь;
      Set<BlockPos> были = this.дойдётОткуда;

      for (int dx = -4; сНачала && dx <= 4; dx++) {
         for (int dz = -4; dz <= 4; dz++) {
            for (int dy = -1; dy <= 1; dy++) {
               BlockPos к = BlockPos.ofFloored(дом.x() + dx, дом.низ() + dy, дом.z() + dz);
               if (Math.hypot(к.getX() + 0.5 - дом.x(), к.getZ() + 0.5 - дом.z()) <= 3.5
                  && мир.isChunkLoaded(к)
                  && !Terrain.wet(мир, к)
                  && Terrain.standable(вид, к, рост)
                  && были.add(к)) {
                  очередь.add(к);
               }
            }
         }
      }

      int взято = 0;

      while (!очередь.isEmpty() && были.size() < 4000 && взято++ < 500) {
         BlockPos сюда = очередь.poll();

         for (Direction сторона : Type.HORIZONTAL) {
            for (int dy : new int[]{0, -1, 1, 2, 3}) {
               BlockPos оттуда = сюда.offset(сторона).up(dy);
               if (!были.contains(оттуда) && мир.isChunkLoaded(оттуда) && !Terrain.wet(мир, оттуда) && Terrain.standable(вид, оттуда, рост)) {
                  boolean пусто = true;

                  for (int y = 2; y <= dy + 1 && пусто; y++) {
                     BlockPos над = сюда.up(y);
                     пусто = вид.getBlockState(над).getCollisionShape(вид, над).isEmpty();
                  }

                  if (пусто) {
                     были.add(оттуда);
                     очередь.add(оттуда);
                  }
               }
            }
         }
      }

      double мс = (System.nanoTime() - начал) / 1000000.0;
      this.дойдётМс += мс;
      this.дойдётДолгийТик = Math.max(this.дойдётДолгийТик, мс);
      this.дойдётТиков++;
      if (!очередь.isEmpty() && были.size() < 4000) {
         return ЕЩЁ_СЧИТАЮ;
      }

      this.дойдётГотово = true;
      this.дойдётОчередь = null;
      McFriend.LOGGER
         .info(
            "Боря: разобрать — откуда дойду до дома без блока {}: клеток {}, сосчитано за {} мс в {} тиков (самый долгий тик {} мс)",
            new Object[]{
               б.toShortString(),
               были.size(),
               String.format(Locale.ROOT, "%.1f", this.дойдётМс),
               this.дойдётТиков,
               String.format(Locale.ROOT, "%.1f", this.дойдётДолгийТик)
            }
         );
      return были;
   }

   private static BlockPos окажется(ServerWorld мир, Vec3d ноги, BlockPos б, double рост) {
      BlockPos тут = BlockPos.ofFloored(ноги.x, ноги.y + 0.01, ноги.z);
      if (!BlockPos.ofFloored(ноги.x, ноги.y - 0.01, ноги.z).equals(б)) {
         return тут;
      }

      BlockView вид = new Carved(мир, Set.of(б));
      BlockPos к = б;

      for (int i = 0; i <= 3 && !Terrain.standable(вид, к, рост); i++) {
         к = к.down();
      }

      return к;
   }

   private List<BlockPos> что(BoryaEntity who, ServerWorld мир) {
      Постройка постройка = who.постройка();
      long сейчас = мир.getTime();
      List<BlockPos> есть = new ArrayList<>();

      for (BlockPos б : new ArrayList<>(постройка.блоки())) {
         if (мир.isChunkLoaded(б)) {
            if (!Постройка.стоит(мир, б)) {
               постройка.забыть(б);
            } else {
               Long до = this.позже.get(б);
               if (до == null || сейчас >= до) {
                  есть.add(б);
               }
            }
         }
      }

      List<BlockPos> вРаботе = new ArrayList<>();
      HomeMemory.Дом дом = who.дом().дом();
      if (дом != null && Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) <= 48.0) {
         for (BlockPos б : есть) {
            if (Math.hypot(б.getX() + 0.5 - дом.x(), б.getZ() + 0.5 - дом.z()) <= 32.0) {
               вРаботе.add(б);
            }
         }
      }

      this.слезает.addAll(наверху(who, есть));

      for (BlockPos б : есть) {
         if (this.слезает.contains(б) && !вРаботе.contains(б)) {
            вРаботе.add(б);
         }
      }

      return вРаботе;
   }

   private static List<BlockPos> наверху(BoryaEntity who, List<BlockPos> есть) {
      if (!who.isOnGround()) {
         return List.of();
      }

      Set<BlockPos> свои = new HashSet<>(есть);
      int ноги = MathHelper.floor(who.getY() + 0.01);

      for (BlockPos б : есть) {
         if (б.getY() <= ноги - 1
            && б.getY() >= ноги - 2
            && !свои.contains(б.up())
            && !(Math.abs(б.getX() + 0.5 - who.getX()) > 8.0)
            && !(Math.abs(б.getZ() + 0.5 - who.getZ()) > 8.0)) {
            List<BlockPos> столб = new ArrayList<>();

            for (BlockPos к = б; свои.contains(к); к = к.down()) {
               столб.add(к);
            }

            if (столб.size() >= 3) {
               return столб;
            }
         }
      }

      return List.of();
   }

   private static BlockPos следующий(ServerWorld мир, List<BlockPos> вРаботе, Set<BlockPos> свои) {
      Map<BlockPos, Integer> даль = отОпоры(мир, вРаботе, свои);
      return вРаботе.stream().max(Comparator.comparingInt(Vec3i::getY).thenComparingInt(б -> даль.getOrDefault(б, Integer.MAX_VALUE))).orElse(null);
   }

   private static Map<BlockPos, Integer> отОпоры(ServerWorld мир, List<BlockPos> вРаботе, Set<BlockPos> свои) {
      Map<BlockPos, Integer> даль = new HashMap<>();
      ArrayDeque<BlockPos> очередь = new ArrayDeque<>();
      Set<BlockPos> в = new HashSet<>(вРаботе);

      for (BlockPos б : вРаботе) {
         for (Direction сторона : Direction.values()) {
            BlockPos р = б.offset(сторона);
            if (!свои.contains(р) && !мир.getBlockState(р).getCollisionShape(мир, р).isEmpty()) {
               даль.put(б, 0);
               очередь.add(б);
               break;
            }
         }
      }

      while (!очередь.isEmpty()) {
         BlockPos б = очередь.poll();

         for (Direction сторона : Direction.values()) {
            BlockPos р = б.offset(сторона);
            if (в.contains(р) && !даль.containsKey(р)) {
               даль.put(р, даль.get(б) + 1);
               очередь.add(р);
            }
         }
      }

      return даль;
   }

   private static boolean можно(ServerWorld мир, Vec3d ноги, Vec3d глаза, BlockPos б, Set<BlockPos> дойдёт) {
      if (глаза.distanceTo(Vec3d.ofCenter(б)) > 4.5) {
         return false;
      } else if (дойдёт != null && !дойдёт.contains(окажется(мир, ноги, б, глаза.y - ноги.y + 0.2))) {
         return false;
      } else {
         return BlockPos.ofFloored(ноги.x, ноги.y - 0.01, ноги.z).equals(б)
            ? падать(мир, б) <= 3
            : (ноги.y <= б.getY() + 1.01 || дойдёт != null) && видно(мир, глаза, б);
      }
   }

   private static boolean видно(ServerWorld мир, Vec3d глаза, BlockPos б) {
      double[] к = new double[]{0.05, 0.5, 0.95};

      for (double x : к) {
         for (double y : к) {
            for (double z : к) {
               if ((x == 0.5 ? 0 : 1) + (y == 0.5 ? 0 : 1) + (z == 0.5 ? 0 : 1) != 2) {
                  Vec3d точка = new Vec3d(б.getX() + x, б.getY() + y, б.getZ() + z);
                  BlockHitResult луч = мир.raycast(new RaycastContext(глаза, точка, ShapeType.COLLIDER, FluidHandling.NONE, ShapeContext.absent()));
                  if (луч.getType() == net.minecraft.util.hit.HitResult.Type.MISS || луч.getBlockPos().equals(б)) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private static int падать(ServerWorld мир, BlockPos б) {
      for (int i = 1; i <= 4; i++) {
         BlockPos к = б.down(i);
         if (Terrain.burning(мир, к)) {
            return Integer.MAX_VALUE;
         }

         if (!мир.getBlockState(к).getCollisionShape(мир, к).isEmpty()) {
            return i;
         }
      }

      return 4;
   }

   private BlockPos место(ServerWorld мир, BoryaEntity who, BlockPos б, Set<BlockPos> дойдёт) {
      double рост = who.getHeight();
      double глаза = who.getStandingEyeHeight();
      BlockPos лучшее = null;
      double ближе = Double.MAX_VALUE;

      for (int dx = -4; dx <= 4; dx++) {
         for (int dz = -4; dz <= 4; dz++) {
            for (int dy = -4; dy <= (дойдёт != null ? 3 : 1); dy++) {
               BlockPos м = б.add(dx, dy, dz);
               if (!this.неСтать.contains(м) && мир.isChunkLoaded(м) && !Terrain.wet(мир, м) && Terrain.standable(мир, м, рост)) {
                  Vec3d ноги = Vec3d.ofBottomCenter(м);
                  if (можно(мир, ноги, ноги.add(0.0, глаза, 0.0), б, дойдёт)) {
                     double д = who.getPos().squaredDistanceTo(ноги);
                     if (д < ближе) {
                        ближе = д;
                        лучшее = м;
                     }
                  }
               }
            }
         }
      }

      return лучшее;
   }

   private void оставить(BoryaEntity who, BlockPos б) {
      Set<BlockPos> свои = new HashSet<>(who.постройка().блоки());
      int сколько = 0;

      for (BlockPos к = б; свои.contains(к); к = к.down()) {
         who.постройка().забыть(к);
         сколько++;
      }

      McFriend.LOGGER.info("Боря: свой блок {} не достать — оставляю его и под ним, {} бл", б.toShortString(), сколько);
      this.новая();
   }

   private void отложить(BoryaEntity who, BlockPos б, long сейчас) {
      Set<BlockPos> свои = new HashSet<>(who.постройка().блоки());

      for (BlockPos к = б; свои.contains(к); к = к.down()) {
         this.позже.put(к, сейчас + 1200L);
      }

      McFriend.LOGGER.info("Боря: ты стоишь на моём блоке {} — минуту не трогаю", б.toShortString());
      this.новая();
   }
}
