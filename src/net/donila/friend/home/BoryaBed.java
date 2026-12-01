package net.donila.friend.home;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.BedItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.world.biome.Biome.Precipitation;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.GameEvent.Emitter;
import net.minecraft.world.poi.PointOfInterestTypes;
import net.minecraft.world.poi.PointOfInterestStorage.OccupationStatus;

public final class BoryaBed {
   public static final String МОЯ = "моя кровать";
   public static final String ЗАНЯЛ = "ты лёг в мою кровать";
   public static final String СЛОМАЛИ = "сломали мою кровать";
   private static final Object ГДЕ_БЫЛА = new Object();
   private static final Object НОВАЯ = new Object();
   public static final String ПЕРЕНЁС = "перенёс кровать";
   public static final String МОКНУ = "сплю под дождём";
   public static final int ПЕРЕНОСОВ = 2;
   private static final int РЯДОМ = 4;
   private static final int ИСКАТЬ = 48;
   private BlockPos где;
   private boolean назначена;
   private BlockPos недоступна;
   private long ночьНедоступна = -1L;
   private Block несу;
   private BlockPos взялОтсюда;
   private BlockPos несуВ;
   private Direction несуСмотрит;
   private double мимоСнял = -1.0;
   private double мимоПоставил = -1.0;
   private BlockPos уступил;
   private long уступилДо = -1L;
   private double мимоВорча = -1.0;
   private int трещины = -1;
   private int переносов;
   private long ночьПереносов = -1L;
   static final double ВИДИТ_МЕСТО = 16.0;
   private long целаВидел = -1L;
   static final int НА_ГЛАЗАХ = 40;
   static final double ВПЛОТНУЮ = 2.5;
   private boolean новуюСказать;
   private long новуюС;
   private static final long НОВУЮ_ПОМНИТ = 6000L;
   private static final double НОВУЮ_БЛИЖЕ = 6.0;
   private static final double НОВУЮ_ТЫ_БЛИЖЕ = 16.0;
   private BlockPos замена;
   private long ночьЗамены = -1L;
   private long ночьВорчал = -1L;

   public BlockPos где() {
      return this.где;
   }

   public void уступил(BlockPos где, long до) {
      this.уступил = где == null ? null : где.toImmutable();
      this.уступилДо = до;
   }

   public boolean уступлена(BlockPos где, long сейчас) {
      return this.уступил != null && this.уступил.equals(где) && сейчас < this.уступилДо;
   }

   public double мимоСнял() {
      return this.мимоСнял;
   }

   public double мимоПоставил() {
      return this.мимоПоставил;
   }

   public void мимоСнял(double градусов) {
      this.мимоСнял = градусов;
   }

   public void мимоПоставил(double градусов) {
      this.мимоПоставил = градусов;
   }

   public double мимоВорча() {
      return this.мимоВорча;
   }

   public void мимоВорча(double градусов) {
      this.мимоВорча = градусов;
   }

   public int трещины() {
      return this.трещины;
   }

   public void трещины(int стадия) {
      this.трещины = стадия;
   }

   public void недоступна(BlockPos кровать, ServerWorld мир) {
      this.недоступна = кровать.toImmutable();
      this.ночьНедоступна = мир.getTimeOfDay() / 24000L;
   }

   public boolean доступна(BlockPos кровать, ServerWorld мир) {
      return !кровать.equals(this.недоступна) || мир.getTimeOfDay() / 24000L != this.ночьНедоступна;
   }

   public boolean назначена() {
      return this.назначена;
   }

   public void назначить(BoryaEntity who, BlockPos изголовье) {
      this.где = изголовье.toImmutable();
      this.назначена = true;
      this.новуюСказать = false;
      McFriend.LOGGER.info("Боря: моя кровать — {} (назначили)", this.где.toShortString());
      записать(who, "моя кровать", "назначили");
   }

   public void проверить(BoryaEntity who) {
      if (who.getWorld() instanceof ServerWorld мир && this.несу == null) {
         Set<BlockPos> игроков = кроватиИгроков(мир);
         HomeMemory.Дом дом = who.дом().дом();
         if (this.где != null) {
            if (!изголовье(мир, this.где)) {
               if (заметилПропажу(who, this.где, this.целаВидел)) {
                  this.потерял(who, "сломали мою кровать", "сломали");
               }
            } else if (this.назначена || дом != null && вДоме(дом, this.где)) {
               if (!this.назначена && кроватейВДоме(мир, дом) < 2) {
                  this.потерял(who, null, "кровать в доме одна — твоя");
               }
            } else {
               this.потерял(who, null, "она не в главном доме");
            }
         }

         if (this.где == null && дом != null) {
            BlockPos новая = выбрать(мир, дом, игроков);
            if (новая != null) {
               this.где = новая;
               this.назначена = false;
               this.новуюСказать = true;
               this.новуюС = мир.getTime();
               McFriend.LOGGER.info("Боря: моя кровать — {} (твоя вторая в доме)", новая.toShortString());
               записать(who, "моя кровать", "вторая в доме");
            }
         }
      }
   }

   public static boolean заметилПропажу(BoryaEntity who, BlockPos где, long целаВидел) {
      double даль = who.getEyePos().distanceTo(Vec3d.ofCenter(где));
      return даль <= 2.5 ? true : целаВидел >= 0L && who.getWorld().getTime() - целаВидел <= 40L && видитМесто(who, где);
   }

   public void глядеть(BoryaEntity who) {
      if (who.getWorld() instanceof ServerWorld мир && this.где != null && this.несу == null) {
         if (изголовье(мир, this.где)) {
            if (видитМесто(who, this.где)) {
               this.целаВидел = мир.getTime();
            }
         } else {
            if (заметилПропажу(who, this.где, this.целаВидел)) {
               this.потерял(who, "сломали мою кровать", "сломали");
            }
         }
      }
   }

   public static boolean видитМесто(BoryaEntity who, BlockPos где) {
      Vec3d середина = Vec3d.ofCenter(где);
      double даль = who.getEyePos().distanceTo(середина);
      return даль <= 2.5 ? true : даль <= 16.0 && Sights.передГлазами(who, середина) && Sights.видноВКлетке(who, где);
   }

   public void нетНаМесте(BoryaEntity who) {
      if (this.где != null && who.getWorld() instanceof ServerWorld мир && !изголовье(мир, this.где)) {
         this.потерял(who, "сломали мою кровать", "сломали — пришёл, а её нет");
      }
   }

   private void потерял(BoryaEntity who, String событие, String почему) {
      McFriend.LOGGER.info("Боря: кровать {} больше не моя — {}", this.где.toShortString(), почему);
      if (событие != null) {
         записать(who, событие, почему);
      }

      if ("сломали мою кровать".equals(событие) && !who.isSleeping() && Remark.сказать(who, Lines.КРОВАТЬ_СЛОМАЛИ, ГДЕ_БЫЛА)) {
         who.смотретьПокаГоворит(new Vec3d(this.где.getX() + 0.5, this.где.getY() + 0.3, this.где.getZ() + 0.5), ГДЕ_БЫЛА);
      }

      this.где = null;
      this.назначена = false;
      this.новуюСказать = false;
   }

   public void сказатьПроНовую(BoryaEntity who) {
      if (this.новуюСказать && this.где != null) {
         if (this.где.equals(who.getSleepingPosition().orElse(null)) || who.getWorld().getTime() - this.новуюС > 6000L) {
            this.новуюСказать = false;
         } else if (!who.isSleeping() && !who.вОбмороке() && !who.bubble().говорит()) {
            Task дело = who.tasks().current();
            if (!who.злится()
               && !who.fleeing()
               && (дело == null || дело instanceof NothingToDo || дело instanceof Sleep || "ходить за мной".equals(дело.name()))) {
               if (!(this.где.getSquaredDistance(who.getPos()) > 36.0) && who.getWorld().getClosestPlayer(who, 16.0) != null) {
                  if (Remark.сказать(who, Lines.НОВАЯ_КРОВАТЬ, НОВАЯ, Set.of("сам"))) {
                     this.новуюСказать = false;
                     who.смотретьПокаГоворит(new Vec3d(this.где.getX() + 0.5, this.где.getY() + 0.3, this.где.getZ() + 0.5), НОВАЯ);
                  }
               }
            }
         }
      }
   }

   private static void записать(BoryaEntity who, String событие, String как) {
      who.diary().write(who.getWorld().getTime(), событие, как, "кровать", 1, "кровать");
   }

   static int кроватейВДоме(ServerWorld мир, HomeMemory.Дом дом) {
      Placed поставил = Placed.of(мир);
      return (int)мир.getPointOfInterestStorage()
         .getSortedTypesAndPositions(
            тип -> тип.matchesKey(PointOfInterestTypes.HOME),
            где -> поставил.есть(где) && изголовье(мир, где) && вДоме(дом, где),
            BlockPos.ofFloored(дом.x(), дом.низ(), дом.z()),
            48,
            OccupationStatus.ANY
         )
         .count();
   }

   public static Set<BlockPos> кроватиТвои(ServerWorld мир, BoryaEntity who) {
      Set<BlockPos> твои = new HashSet<>(кроватиИгроков(мир));
      HomeMemory.Дом дом = who.дом().дом();
      if (дом == null) {
         return твои;
      }

      BlockPos своя = who.кровать().где();
      Placed поставил = Placed.of(мир);
      мир.getPointOfInterestStorage()
         .getSortedTypesAndPositions(
            тип -> тип.matchesKey(PointOfInterestTypes.HOME),
            где -> поставил.есть(где) && изголовье(мир, где) && вДоме(дом, где) && !где.equals(своя),
            BlockPos.ofFloored(дом.x(), дом.низ(), дом.z()),
            48,
            OccupationStatus.ANY
         )
         .forEach(пара -> твои.add((BlockPos)пара.getSecond()));
      return твои;
   }

   static BlockPos выбрать(ServerWorld мир, HomeMemory.Дом дом, Set<BlockPos> игроков) {
      if (кроватейВДоме(мир, дом) < 2) {
         return null;
      }

      BlockPos от = null;

      for (BlockPos к : игроков) {
         if (вДоме(дом, к)) {
            от = к;
            break;
         }
      }

      if (от == null) {
         от = BlockPos.ofFloored(дом.x(), дом.низ(), дом.z());
      }

      Placed поставил = Placed.of(мир);
      return мир.getPointOfInterestStorage()
         .getSortedTypesAndPositions(
            тип -> тип.matchesKey(PointOfInterestTypes.HOME),
            где -> !игроков.contains(где) && поставил.есть(где) && изголовье(мир, где) && вДоме(дом, где),
            от,
            48,
            OccupationStatus.ANY
         )
         .map(пара -> (BlockPos)пара.getSecond())
         .findFirst()
         .orElse(null);
   }

   public BlockPos замена(ServerWorld мир) {
      return мир.getTimeOfDay() / 24000L == this.ночьЗамены ? this.замена : null;
   }

   public void замена(ServerWorld мир, BlockPos где) {
      this.замена = где.toImmutable();
      this.ночьЗамены = мир.getTimeOfDay() / 24000L;
   }

   public void ворчит(BoryaEntity who, ServerWorld мир, String кто) {
      long ночь = мир.getTimeOfDay() / 24000L;
      if (ночь != this.ночьВорчал) {
         this.ночьВорчал = ночь;
         McFriend.LOGGER.info("Боря: в моей кровати {} — ворчу, лягу в другую", кто);
         записать(who, "ты лёг в мою кровать", кто);
      }
   }

   public static String ктоВней(ServerWorld мир, BlockPos где) {
      for (ServerPlayerEntity игрок : мир.getPlayers()) {
         if (игрок.isSleeping() && где.equals(игрок.getSleepingPosition().orElse(null))) {
            return "ты";
         }
      }

      return мир.getEntitiesByClass(LivingEntity.class, new Box(где).expand(1.0), е -> е.isSleeping() && где.equals(е.getSleepingPosition().orElse(null)))
         .stream()
         .map(е -> е.getName().getString())
         .findFirst()
         .orElse(null);
   }

   public static Set<BlockPos> кроватиИгроков(ServerWorld мир) {
      Set<BlockPos> все = new HashSet<>();

      for (ServerPlayerEntity игрок : мир.getServer().getPlayerManager().getPlayerList()) {
         if (игрок.getSpawnPointPosition() != null && игрок.getSpawnPointDimension() == мир.getRegistryKey()) {
            все.add(игрок.getSpawnPointPosition());
         }
      }

      return все;
   }

   public static boolean изголовье(ServerWorld мир, BlockPos где) {
      BlockState s = мир.getBlockState(где);
      return s.getBlock() instanceof BedBlock && s.get(BedBlock.PART) == BedPart.HEAD;
   }

   public static boolean вДоме(HomeMemory.Дом дом, BlockPos p) {
      if (p.getY() >= дом.низ() - 1 && p.getY() <= дом.верх()) {
         float[] x = дом.углыX();
         float[] z = дом.углыZ();
         int n = x.length;
         double px = p.getX() + 0.5;
         double pz = p.getZ() + 0.5;
         if (n < 3) {
            return false;
         }

         for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            if ((x[j] - x[i]) * (pz - z[i]) - (z[j] - z[i]) * (px - x[i]) < -1.0E-9) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean подДождём(ServerWorld мир, BlockPos голова) {
      BlockState s = мир.getBlockState(голова);
      if (!(s.getBlock() instanceof BedBlock)) {
         return false;
      }

      BlockPos ноги = голова.offset(((Direction)s.get(BedBlock.FACING)).getOpposite());
      return Weather.падает(мир, голова.up()) == Precipitation.RAIN || Weather.падает(мир, ноги.up()) == Precipitation.RAIN;
   }

   public boolean несёт() {
      return this.несу != null;
   }

   public Block несу() {
      return this.несу;
   }

   public BlockPos взялОтсюда() {
      return this.взялОтсюда;
   }

   public BlockPos несуВ() {
      return this.несуВ;
   }

   public Direction несуСмотрит() {
      return this.несуСмотрит;
   }

   public void несуВ(BlockPos голова, Direction смотрит) {
      this.несуВ = голова.toImmutable();
      this.несуСмотрит = смотрит;
   }

   public boolean можноПеренести(ServerWorld мир) {
      return мир.getTimeOfDay() / 24000L != this.ночьПереносов || this.переносов < 2;
   }

   public void взял(BoryaEntity who, ServerWorld мир, BlockPos куда, Direction смотрит) {
      if (this.где != null && изголовье(мир, this.где)) {
         BlockPos голова = this.где;
         BlockState s = мир.getBlockState(голова);
         BlockPos ноги = голова.offset(((Direction)s.get(BedBlock.FACING)).getOpposite());
         BlockState н = мир.getBlockState(ноги);
         long ночь = мир.getTimeOfDay() / 24000L;
         if (ночь != this.ночьПереносов) {
            this.ночьПереносов = ночь;
            this.переносов = 0;
         }

         this.переносов++;
         this.несу = s.getBlock();
         this.взялОтсюда = голова.toImmutable();
         this.несуВ(куда, смотрит);
         this.где = null;
         this.назначена = false;
         who.equipStack(EquipmentSlot.OFFHAND, new ItemStack(this.несу));
         who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 2.0F);
         who.swingHand(Hand.MAIN_HAND);
         мир.breakBlock(голова, false, who);
         if (н.getBlock() instanceof BedBlock) {
            мир.syncWorldEvent(2001, ноги, Block.getRawIdFromState(н));
            if (мир.getBlockState(ноги).getBlock() instanceof BedBlock) {
               мир.removeBlock(ноги, false);
            }
         }

         McFriend.LOGGER.info("Боря: снял кровать {} — несу под навес в {}", голова.toShortString(), куда.toShortString());
      }
   }

   public void поставил(BoryaEntity who, BlockPos голова, String как) {
      this.где = голова.toImmutable();
      this.назначена = true;
      this.несу = null;
      this.взялОтсюда = null;
      this.несуВ = null;
      this.несуСмотрит = null;
      изРук(who);
      McFriend.LOGGER.info("Боря: поставил кровать {} — {}", голова.toShortString(), как);
      записать(who, "перенёс кровать", как);
   }

   public void мокну(BoryaEntity who, String почему) {
      McFriend.LOGGER.info("Боря: сплю под дождём — {}", почему);
      записать(who, "сплю под дождём", почему);
   }

   public static void поставить(ServerWorld мир, BoryaEntity who, Block кровать, BlockPos голова, Direction смотрит) {
      BlockState s = (BlockState)кровать.getDefaultState().with(BedBlock.FACING, смотрит);
      BlockPos ноги = голова.offset(смотрит.getOpposite());
      мир.setBlockState(ноги, (BlockState)s.with(BedBlock.PART, BedPart.FOOT), 3);
      мир.setBlockState(голова, (BlockState)s.with(BedBlock.PART, BedPart.HEAD), 3);
      BlockSoundGroup звук = s.getSoundGroup();
      мир.playSound(null, голова, звук.getPlaceSound(), SoundCategory.BLOCKS, (звук.getVolume() + 1.0F) / 2.0F, звук.getPitch() * 0.8F);
      мир.emitGameEvent(GameEvent.BLOCK_PLACE, голова, Emitter.of(who, s));
   }

   public static Vec3d середина(BlockPos голова, Direction смотрит) {
      return Vec3d.of(голова).add(0.5 - смотрит.getOffsetX() * 0.5, 0.5625, 0.5 - смотрит.getOffsetZ() * 0.5);
   }

   public static boolean никого(ServerWorld мир, BoryaEntity who, BlockPos голова, BlockPos ноги) {
      Box где = new Box(голова).union(new Box(ноги));
      return мир.getEntitiesByClass(LivingEntity.class, где, е -> е != who).isEmpty();
   }

   public void положитьРядом(BoryaEntity who, ServerWorld мир, String почему) {
      if (this.несу != null) {
         BoryaBed.Место место = местоРядом(who, мир);
         if (место != null) {
            who.swingHand(Hand.OFF_HAND);
            поставить(мир, who, this.несу, место.голова(), место.смотрит());
            this.поставил(who, место.голова(), "рядом с собой — " + почему);
         } else {
            изРук(who);
            ItemStack осталось = who.stow(new ItemStack(this.несу));
            if (осталось.isEmpty()) {
               McFriend.LOGGER.info("Боря: кровать поставить негде — убрал в мешок, поставлю, как найду место ({})", почему);
            } else {
               who.dropStack(осталось);
               McFriend.LOGGER.info("Боря: кровать поставить негде, мешок полон — бросил под ноги ({})", почему);
            }

            this.несу = null;
            this.взялОтсюда = null;
            this.несуВ = null;
            this.несуСмотрит = null;
         }
      }
   }

   public boolean изМешка(BoryaEntity who, ServerWorld мир) {
      if (this.где == null && this.несу == null && !мир.isDay()) {
         int слот = -1;

         for (int i = 0; i < who.bag().size(); i++) {
            if (who.bag().getStack(i).getItem() instanceof BedItem) {
               слот = i;
               break;
            }
         }

         if (слот < 0) {
            return false;
         }

         BoryaBed.Место место = местоРядом(who, мир);
         if (место == null) {
            return false;
         }

         ItemStack кровать = who.bag().getStack(слот);
         Block какая = ((BedItem)кровать.getItem()).getBlock();
         who.swingHand(Hand.MAIN_HAND);
         поставить(мир, who, какая, место.голова(), место.смотрит());
         кровать.decrement(1);
         who.bag().setStack(слот, кровать.isEmpty() ? ItemStack.EMPTY : кровать);
         this.поставил(who, место.голова(), "из мешка");
         return true;
      } else {
         return false;
      }
   }

   private static BoryaBed.Место местоРядом(BoryaEntity who, ServerWorld мир) {
      BlockPos у = who.getBlockPos();
      BlockPos лучшая = null;
      Direction лучшаяСмотрит = null;
      double лучше = Double.MAX_VALUE;

      for (int dy = -1; dy <= 1; dy++) {
         for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
               BlockPos голова = у.add(dx, dy, dz);

               for (Direction смотрит : Type.HORIZONTAL) {
                  BlockPos ноги = голова.offset(смотрит.getOpposite());
                  if (влезет(мир, голова) && влезет(мир, ноги) && никого(мир, who, голова, ноги)) {
                     boolean сухо = !подДождёмКлетка(мир, голова) && !подДождёмКлетка(мир, ноги);
                     double даль = голова.getSquaredDistance(у) - (сухо ? 10000.0 : 0.0);
                     if (даль < лучше) {
                        лучше = даль;
                        лучшая = голова;
                        лучшаяСмотрит = смотрит;
                     }
                  }
               }
            }
         }
      }

      return лучшая == null ? null : new BoryaBed.Место(лучшая.toImmutable(), лучшаяСмотрит);
   }

   private static void изРук(BoryaEntity who) {
      if (who.getOffHandStack().getItem() instanceof BedItem) {
         who.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
      }
   }

   private static boolean влезет(ServerWorld мир, BlockPos к) {
      BlockState s = мир.getBlockState(к);
      BlockPos под = к.down();
      return s.getFluidState().isEmpty() && (s.isAir() || s.isReplaceable()) && мир.getBlockState(под).isSideSolidFullSquare(мир, под, Direction.UP);
   }

   private static boolean подДождёмКлетка(ServerWorld мир, BlockPos к) {
      return Weather.падает(мир, к) == Precipitation.RAIN;
   }

   public void save(NbtCompound tag) {
      if (this.где != null || this.несу != null) {
         NbtCompound к = new NbtCompound();
         if (this.где != null) {
            к.putLong("где", this.где.asLong());
            к.putBoolean("назначена", this.назначена);
         }

         if (this.несу != null) {
            к.putString("несу", Registries.BLOCK.getId(this.несу).toString());
            if (this.взялОтсюда != null) {
               к.putLong("откуда", this.взялОтсюда.asLong());
            }

            if (this.несуВ != null && this.несуСмотрит != null) {
               к.putLong("куда", this.несуВ.asLong());
               к.putInt("смотрит", this.несуСмотрит.getHorizontal());
            }
         }

         tag.put("Кровать", к);
      }
   }

   public void load(NbtCompound tag) {
      if (tag.contains("Кровать")) {
         NbtCompound к = tag.getCompound("Кровать");
         this.где = к.contains("где") ? BlockPos.fromLong(к.getLong("где")) : null;
         this.назначена = к.getBoolean("назначена");
         if (к.contains("несу")) {
            Block какая = (Block)Registries.BLOCK.get(Identifier.of(к.getString("несу")));
            this.несу = какая instanceof BedBlock ? какая : Blocks.RED_BED;
            this.взялОтсюда = к.contains("откуда") ? BlockPos.fromLong(к.getLong("откуда")) : null;
            if (к.contains("куда")) {
               this.несуВ = BlockPos.fromLong(к.getLong("куда"));
               this.несуСмотрит = Direction.fromHorizontal(к.getInt("смотрит"));
            }
         }
      }
   }

   static {
      Diary.класс("моя кровать", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("ты лёг в мою кровать", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("сломали мою кровать", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("перенёс кровать", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("сплю под дождём", Diary.Класс.ВПЕЧАТЛЕНИЯ);
   }

   private record Место(BlockPos голова, Direction смотрит) {
   }
}
