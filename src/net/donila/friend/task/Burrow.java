package net.donila.friend.task;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Zones;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.GameEvent.Emitter;

public final class Burrow {
   static final double ДОМ_БЛИЖЕ = 16.0;
   static final int СТЕНА_БЛИЖЕ = 4;
   static final int ВНИЗ_БЛИЖЕ = 2;
   static final double КОПАТЬ_ДОЛЬШЕ = 60.0;
   static final int ИДТИ_ДОЛЬШЕ = 400;
   static final int СТАВИТЬ = 5;
   static final int ВЗМАХ = 6;
   final Burrow.Вид вид;
   final BlockPos стоять;
   final List<BlockPos> копать;
   final BlockPos лечь;
   final Direction вдоль;
   final List<BlockPos> закрыть;
   final List<BlockPos> открыть;
   Burrow.Шаг шаг = Burrow.Шаг.ИДЁТ;
   private int trip = -1;
   private int шёл;
   private int номер;
   private int пауза;
   static final double ЗЛОЙ_РЯДОМ = 5.0;
   private int толкнул;
   private long толкнутьВ;
   boolean лёг;
   private static final double ДОМ_НЕ_КОПАТЬ = 48.0;
   private static final Map<Object, Burrow.Ход> ХОДЫ = new WeakHashMap<>();

   private Burrow(Burrow.Вид вид, BlockPos стоять, List<BlockPos> копать, BlockPos лечь, Direction вдоль, List<BlockPos> закрыть, List<BlockPos> открыть) {
      this.вид = вид;
      this.стоять = стоять;
      this.копать = копать;
      this.лечь = лечь;
      this.вдоль = вдоль;
      this.закрыть = закрыть;
      this.открыть = открыть;
   }

   @Override
   public String toString() {
      return switch (this.вид) {
         case ДОМ -> "в дом, " + this.лечь.toShortString();
         case СТЕНА -> "ниша в стене у " + this.стоять.toShortString();
         case ВНИЗ -> "канава у " + this.стоять.toShortString();
      };
   }

   static Burrow найти(BoryaEntity who, ServerWorld мир) {
      Burrow дом = вДом(who, мир);
      return дом != null ? дом : найтиБезДома(who, мир);
   }

   static Burrow найтиБезДома(BoryaEntity who, ServerWorld мир) {
      Burrow стена = вСтену(who, мир);
      Burrow нора = стена != null ? стена : вниз(who, мир);
      return нора != null && нора.копаетДом(местаДома(who, мир, 48.0)) ? null : нора;
   }

   private boolean копаетДом(Set<BlockPos> дом) {
      if (дом.isEmpty()) {
         return false;
      }

      if (дом.contains(this.стоять)) {
         return true;
      }

      for (BlockPos к : this.копать) {
         if (дом.contains(к)) {
            return true;
         }

         for (Direction сторона : Direction.values()) {
            if (дом.contains(к.offset(сторона))) {
               return true;
            }
         }
      }

      return false;
   }

   public static Set<BlockPos> местаДома(BoryaEntity who, ServerWorld мир, double радиус) {
      HomeMemory.Дом дом = who.дом().дом();
      if (дом != null && дом.углыX().length >= 3 && !(Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > радиус)) {
         double[] x = new double[дом.углыX().length];
         double[] z = new double[дом.углыZ().length];

         for (int i = 0; i < x.length; i++) {
            x[i] = дом.углыX()[i];
            z[i] = дом.углыZ()[i];
         }

         Set<BlockPos> места = new LinkedHashSet<>();

         for (BlockPos p : HomeGuess.места(мир, new Zones.Зона(x, z, дом.низ(), дом.верх(), 0), who.getHeight())) {
            if (!(мир.getBlockState(p).getBlock() instanceof DoorBlock) && !(мир.getBlockState(p.up()).getBlock() instanceof DoorBlock)) {
               места.add(p.toImmutable());
            }
         }

         return места;
      } else {
         return Set.of();
      }
   }

   static BlockPos серединаДома(Set<BlockPos> места) {
      if (места.isEmpty()) {
         return null;
      }

      double сx = 0.0;
      double сz = 0.0;

      for (BlockPos p : места) {
         сx += p.getX() + 0.5;
         сz += p.getZ() + 0.5;
      }

      сx /= места.size();
      сz /= места.size();
      BlockPos лучше = null;
      double ближе = Double.MAX_VALUE;

      for (BlockPos p : места) {
         double даль = Math.pow(p.getX() + 0.5 - сx, 2.0) + Math.pow(p.getZ() + 0.5 - сz, 2.0);
         if (даль < ближе) {
            ближе = даль;
            лучше = p;
         }
      }

      return лучше;
   }

   private static Burrow вДом(BoryaEntity who, ServerWorld мир) {
      HomeMemory.Дом дом = who.дом().дом();
      if (дом != null && дом.углыX().length >= 3 && !(Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 32.0)) {
         double[] x = new double[дом.углыX().length];
         double[] z = new double[дом.углыZ().length];

         for (int i = 0; i < x.length; i++) {
            x[i] = дом.углыX()[i];
            z[i] = дом.углыZ()[i];
         }

         List<BlockPos> места = HomeGuess.места(мир, new Zones.Зона(x, z, дом.низ(), дом.верх(), 0), who.getHeight());
         BlockPos лучше = null;
         double ближе = 256.0;

         for (BlockPos p : места) {
            double даль = p.getSquaredDistance(who.getPos());
            if (даль < ближе) {
               ближе = даль;
               лучше = p;
            }
         }

         if (лучше == null) {
            return null;
         }

         Direction вдоль = Direction.NORTH;

         for (Direction d : Type.HORIZONTAL) {
            if (места.contains(лучше.offset(d))) {
               вдоль = d;
               break;
            }
         }

         return new Burrow(Burrow.Вид.ДОМ, лучше.toImmutable(), List.of(), лучше.toImmutable(), вдоль, List.of(), List.of());
      } else {
         return null;
      }
   }

   private static Burrow вСтену(BoryaEntity who, ServerWorld мир) {
      BlockPos у = who.getBlockPos();
      Burrow лучше = null;
      double дешевле = Double.MAX_VALUE;
      int есть = блоков(who);

      for (int dx = -4; dx <= 4; dx++) {
         for (int dz = -4; dz <= 4; dz++) {
            for (int dy = -1; dy <= 1; dy++) {
               BlockPos ф1 = у.add(dx, dy, dz);
               if (стоятьМожно(мир, ф1)) {
                  for (Direction вглубь : Type.HORIZONTAL) {
                     Direction вбок = вглубь.rotateYClockwise();
                     BlockPos ф2 = ф1.offset(вбок);
                     BlockPos н1 = ф1.offset(вглубь);
                     BlockPos н2 = н1.offset(вбок);
                     if (стоятьМожно(мир, ф2) && никого(мир, who, List.of(ф1, ф2, ф1.up(), ф2.up()))) {
                        List<BlockPos> копать = List.of(н1.up(), н1, н2.up(), н2);
                        double время = время(who, мир, копать);
                        if (!(время < 0.0)) {
                           List<BlockPos> вокруг = List.of(
                              н1.offset(вглубь),
                              н1.up().offset(вглубь),
                              н2.offset(вглубь),
                              н2.up().offset(вглубь),
                              н1.offset(вбок.getOpposite()),
                              н1.up().offset(вбок.getOpposite()),
                              н2.offset(вбок),
                              н2.up().offset(вбок),
                              н1.up(2),
                              н2.up(2),
                              н1.down(),
                              н2.down()
                           );
                           if (твёрдое(мир, вокруг) && сухо(мир, копать) && есть + выпадет(who, мир, копать) >= 4) {
                              double цена = время + Math.sqrt(ф1.getSquaredDistance(у)) * 5.0;
                              if (цена < дешевле) {
                                 дешевле = цена;
                                 лучше = new Burrow(
                                    Burrow.Вид.СТЕНА, ф1.toImmutable(), копать, н1.toImmutable(), вбок, List.of(ф1, ф2, ф1.up(), ф2.up()), List.of(ф1.up(), ф1)
                                 );
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return лучше;
   }

   private static Burrow вниз(BoryaEntity who, ServerWorld мир) {
      BlockPos у = who.getBlockPos();
      Burrow лучше = null;
      double дешевле = Double.MAX_VALUE;
      int есть = блоков(who);

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            for (int dy = -1; dy <= 1; dy++) {
               BlockPos р1 = у.add(dx, dy, dz);
               if (стоятьМожно(мир, р1)) {
                  for (Direction вдоль : Type.HORIZONTAL) {
                     Direction вбок = вдоль.rotateYClockwise();
                     BlockPos р2 = р1.offset(вдоль);
                     BlockPos т1 = р1.down();
                     BlockPos т2 = р2.down();
                     if (пусто(мир, р2) && пусто(мир, р2.up()) && никого(мир, who, List.of(р1, р2))) {
                        List<BlockPos> копать = List.of(т1, т2);
                        double время = время(who, мир, копать);
                        if (!(время < 0.0)) {
                           List<BlockPos> вокруг = List.of(
                              т1.offset(вдоль.getOpposite()),
                              т2.offset(вдоль),
                              т1.offset(вбок),
                              т1.offset(вбок.getOpposite()),
                              т2.offset(вбок),
                              т2.offset(вбок.getOpposite()),
                              т1.down(),
                              т2.down()
                           );
                           if (твёрдое(мир, вокруг) && сухо(мир, копать) && есть + выпадет(who, мир, копать) >= 2) {
                              double цена = время + Math.sqrt(р1.getSquaredDistance(у)) * 5.0;
                              if (цена < дешевле) {
                                 дешевле = цена;
                                 лучше = new Burrow(Burrow.Вид.ВНИЗ, р1.toImmutable(), копать, т1.toImmutable(), вдоль, List.of(р1, р2), List.of(р1, р2));
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return лучше;
   }

   boolean ниша() {
      return this.вид == Burrow.Вид.СТЕНА;
   }

   static boolean вРост(BoryaEntity who) {
      BlockPos ноги = who.getBlockPos();
      return who.getWorld().getBlockState(ноги).getCollisionShape(who.getWorld(), ноги).isEmpty()
         && who.getWorld().getBlockState(ноги.up()).getCollisionShape(who.getWorld(), ноги.up()).isEmpty();
   }

   void лицомКВыходу(BoryaEntity who) {
      for (Direction к : Type.HORIZONTAL) {
         if (this.лечь.offset(к).equals(this.стоять)) {
            уложить(who, this.лечь, к);
            return;
         }
      }
   }

   private static boolean стоятьМожно(ServerWorld мир, BlockPos p) {
      return пусто(мир, p) && пусто(мир, p.up()) && мир.getBlockState(p.down()).isSideSolidFullSquare(мир, p.down(), Direction.UP);
   }

   private static boolean никого(ServerWorld мир, BoryaEntity who, List<BlockPos> где) {
      for (BlockPos p : где) {
         if (!мир.getEntitiesByClass(LivingEntity.class, new Box(p), е -> е != who).isEmpty()) {
            return false;
         }
      }

      return true;
   }

   private static MobEntity злойВ(ServerWorld мир, BlockPos где) {
      List<MobEntity> злые = мир.getEntitiesByClass(MobEntity.class, new Box(где), кто -> кто.isAlive() && Enemies.злой(кто));
      return злые.isEmpty() ? null : злые.get(0);
   }

   private static boolean пусто(ServerWorld мир, BlockPos p) {
      BlockState s = мир.getBlockState(p);
      return s.getFluidState().isEmpty() && (s.isAir() || s.isReplaceable());
   }

   private static boolean твёрдое(ServerWorld мир, List<BlockPos> где) {
      for (BlockPos p : где) {
         BlockState s = мир.getBlockState(p);
         if (!s.getFluidState().isEmpty() || !s.isFullCube(мир, p)) {
            return false;
         }
      }

      return true;
   }

   private static boolean сухо(ServerWorld мир, List<BlockPos> где) {
      for (BlockPos p : где) {
         for (Direction d : Direction.values()) {
            if (!мир.getFluidState(p.offset(d)).isEmpty()) {
               return false;
            }
         }
      }

      return true;
   }

   private static double время(BoryaEntity who, ServerWorld мир, List<BlockPos> где) {
      double всего = 0.0;

      for (BlockPos p : где) {
         BlockState s = мир.getBlockState(p);
         if (s.isAir() || мир.getBlockEntity(p) != null || !s.isFullCube(мир, p)) {
            return -1.0;
         }

         double тиков = Breaking.ticks(мир, p, s, лучшийДля(who, s));
         if (тиков > 60.0) {
            return -1.0;
         }

         всего += тиков;
      }

      return всего;
   }

   static ItemStack лучшийДля(BoryaEntity who, BlockState s) {
      ItemStack лучше = who.getMainHandStack();
      double дешевле = Breaking.perHardness(s, лучше, 0.0, 1.0, true);
      boolean добыча = Breaking.сДобычей(s, лучше);

      for (int i = 0; i < who.bag().size(); i++) {
         ItemStack с = who.bag().getStack(i);
         double цена = Breaking.perHardness(s, с, 0.0, 1.0, true);
         boolean сДобычей = Breaking.сДобычей(s, с);
         if (Breaking.лучшеДляДобычи(сДобычей, цена, добыча, дешевле)) {
            дешевле = цена;
            лучше = с;
            добыча = сДобычей;
         }
      }

      return лучше;
   }

   private static int выпадет(BoryaEntity who, ServerWorld мир, List<BlockPos> где) {
      int всего = 0;

      for (BlockPos p : где) {
         BlockState s = мир.getBlockState(p);
         ItemStack чем = лучшийДля(who, s);
         if ((!s.isToolRequired() || чем.isSuitableFor(s)) && Moves.canLayWith(new ItemStack(s.getBlock().asItem()))) {
            всего++;
         }
      }

      return всего;
   }

   static int блоков(BoryaEntity who) {
      int всего = Moves.canLayWith(who.getMainHandStack()) ? who.getMainHandStack().getCount() : 0;

      for (int i = 0; i < who.bag().size(); i++) {
         ItemStack с = who.bag().getStack(i);
         if (Moves.canLayWith(с)) {
            всего += с.getCount();
         }
      }

      return всего;
   }

   boolean tick(BoryaEntity who, ServerWorld мир) {
      switch (this.шаг) {
         case ИДЁТ:
            return this.идёт(who);
         case КОПАЕТ:
            return this.копает(who, мир);
         case ЗАХОДИТ:
            return this.заходит(who);
         case ЗАКРЫВАЕТ:
            return this.закрывает(who, мир);
         default:
            return true;
      }
   }

   private boolean идёт(BoryaEntity who) {
      if (дошёл(who, this.стоять)) {
         if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
         }

         this.шаг = this.вид == Burrow.Вид.ДОМ ? Burrow.Шаг.ЗАХОДИТ : Burrow.Шаг.КОПАЕТ;
         this.номер = 0;
         return true;
      } else {
         if (this.trip < 0 || who.trip() != this.trip) {
            if (this.trip >= 0 || !who.sendTo(this.стоять)) {
               McFriend.LOGGER.info("Боря: прячусь — до {} не дойти", this);
               return false;
            }

            this.trip = who.trip();
         }

         if (++this.шёл > 400) {
            who.stop();
            McFriend.LOGGER.info("Боря: прячусь — до {} не дошёл за {} с", this, 20);
            return false;
         } else {
            return true;
         }
      }
   }

   private boolean копает(BoryaEntity who, ServerWorld мир) {
      while (this.номер < this.копать.size() && мир.getBlockState(this.копать.get(this.номер)).isAir()) {
         this.номер++;
      }

      if (this.номер >= this.копать.size()) {
         this.шаг = this.вид == Burrow.Вид.ВНИЗ ? Burrow.Шаг.ЗАКРЫВАЕТ : Burrow.Шаг.ЗАХОДИТ;
         this.номер = 0;
         this.trip = -1;
         this.шёл = 0;
         if (this.вид == Burrow.Вид.ВНИЗ) {
            уложить(who, this.лечь, this.вдоль);
            this.лёг = true;
         }

         return true;
      } else {
         BlockPos где = this.копать.get(this.номер);
         if (выкопать(who, мир, где, this)) {
            this.номер++;
         }

         return true;
      }
   }

   private boolean заходит(BoryaEntity who) {
      if (дошёл(who, this.лечь)) {
         if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
         }

         who.refreshPositionAndAngles(this.лечь.getX() + 0.5, this.лечь.getY(), this.лечь.getZ() + 0.5, who.getYaw(), who.getPitch());
         who.setVelocity(Vec3d.ZERO);
         if (this.вид == Burrow.Вид.ДОМ) {
            уложить(who, this.лечь, this.вдоль);
            this.лёг = true;
            this.шаг = Burrow.Шаг.ЛЕЖИТ;
         } else {
            this.шаг = Burrow.Шаг.ЗАКРЫВАЕТ;
            this.номер = 0;
         }

         return true;
      } else {
         if (this.trip < 0 || who.trip() != this.trip) {
            if (this.trip >= 0 || !who.sendTo(this.лечь)) {
               McFriend.LOGGER.info("Боря: прячусь — в {} не зайти", this);
               return false;
            }

            this.trip = who.trip();
         }

         if (++this.шёл > 400) {
            who.stop();
            return false;
         } else {
            return true;
         }
      }
   }

   private boolean закрывает(BoryaEntity who, ServerWorld мир) {
      if (this.пауза > 0) {
         this.пауза--;
         return true;
      }

      while (this.номер < this.закрыть.size() && !пусто(мир, this.закрыть.get(this.номер))) {
         this.номер++;
      }

      if (this.номер >= this.закрыть.size()) {
         who.нораОткрыть(this.открыть);
         who.нораВход(this.закрыть);
         if (!this.лёг) {
            уложить(who, this.лечь, this.вдоль);
            this.лёг = true;
         }

         this.шаг = Burrow.Шаг.ЛЕЖИТ;
         McFriend.LOGGER.info("Боря: спрятался — {}", this);
         return true;
      } else {
         BlockPos куда = null;

         for (int i = this.номер; i < this.закрыть.size() && куда == null; i++) {
            BlockPos где = this.закрыть.get(i);
            if (пусто(мир, где) && злойВ(мир, где) == null) {
               куда = где;
            }
         }

         if (куда == null) {
            long сейчас = мир.getTime();
            if (this.толкнул < 2 && сейчас >= this.толкнутьВ) {
               for (int i = this.номер; i < this.закрыть.size(); i++) {
                  MobEntity злой = злойВ(мир, this.закрыть.get(i));
                  if (злой != null) {
                     this.толкнул++;
                     this.толкнутьВ = сейчас + 12L;
                     Bunker.оттолкнуть(who, злой);
                     break;
                  }
               }
            }

            return true;
         } else {
            if (who.getBoundingBox().intersects(new Box(куда))) {
               BlockPos своя = who.getBlockPos();
               who.refreshPositionAndAngles(своя.getX() + 0.5, who.getY(), своя.getZ() + 0.5, who.getYaw(), who.getPitch());
               if (who.getBoundingBox().intersects(new Box(куда))) {
                  McFriend.LOGGER.info("Боря: прячусь — блок встал бы в меня, {}", this);
                  return false;
               }
            }

            if (!поставить(who, мир, куда)) {
               McFriend.LOGGER.info("Боря: закрыться нечем — лежу как есть, {}", this);
               who.нораОткрыть(this.открыть);
               who.нораВход(this.закрыть);
               this.шаг = Burrow.Шаг.ЛЕЖИТ;
               return true;
            } else {
               this.пауза = who.hurtTime <= 0 && !who.враги().рядом(who, 5.0) ? 5 : 0;
               return true;
            }
         }
      }
   }

   static boolean выкопать(BoryaEntity who, ServerWorld мир, BlockPos где, Object чей) {
      BlockState s = мир.getBlockState(где);
      if (!s.isAir() && !(s.getHardness(мир, где) < 0.0F)) {
         Burrow.Ход ход = ходы(чей);
         if (!где.equals(ход.где)) {
            ход.где = где;
            ход.сделано = 0.0;
            ход.взмах = 0;
            who.инструментДля(s);
         }

         Vec3d середина = Vec3d.ofCenter(где);
         Gaze.глазами(who, середина);
         if (ход.взмах++ % 6 == 0) {
            who.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup звук = s.getSoundGroup();
            мир.playSound(null, где, звук.getHitSound(), SoundCategory.BLOCKS, (звук.getVolume() + 1.0F) / 8.0F, звук.getPitch() * 0.5F);
            мир.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, s), середина.x, середина.y, середина.z, 6, 0.3, 0.3, 0.3, 0.02);
         }

         double тиков = Math.max(1.0, Breaking.ticksКакНаЗемле(мир, где, s, who));
         ход.сделано += 1.0 / тиков;
         мир.setBlockBreakingInfo(who.getId(), где, Math.min(9, (int)(ход.сделано * 10.0)));
         if (ход.сделано < 1.0) {
            return false;
         }

         мир.setBlockBreakingInfo(who.getId(), где, -1);
         мир.breakBlock(где, true, who);
         who.подобрать(где);
         ход.где = null;
         return true;
      } else {
         мир.setBlockBreakingInfo(who.getId(), где, -1);
         return true;
      }
   }

   private static Burrow.Ход ходы(Object чей) {
      return ХОДЫ.computeIfAbsent(чей, к -> new Burrow.Ход());
   }

   static boolean поставить(BoryaEntity who, ServerWorld мир, BlockPos где) {
      ItemStack чем = Moves.canLayWith(who.getMainHandStack()) ? who.getMainHandStack() : ItemStack.EMPTY;
      if (чем.isEmpty() && who.bag() instanceof МешокБори мешок) {
         мешок.дополнитьБлоки();

         for (int i : МешокБори.БЛОКИ) {
            if (чем.isEmpty() && Moves.canLayWith(мешок.getStack(i))) {
               чем = мешок.getStack(i);
            }
         }
      }

      for (int i = 0; чем.isEmpty() && i < who.bag().size(); i++) {
         if (Moves.canLayWith(who.bag().getStack(i))) {
            чем = who.bag().getStack(i);
         }
      }

      if (чем.isEmpty()) {
         return false;
      }

      BlockState s = ((BlockItem)чем.getItem()).getBlock().getDefaultState();
      мир.setBlockState(где, s, 3);
      мир.playSound(null, где, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 0.8F);
      мир.emitGameEvent(GameEvent.BLOCK_PLACE, где, Emitter.of(who, s));
      who.swingHand(Hand.MAIN_HAND);
      Gaze.глазами(who, Vec3d.ofCenter(где));
      чем.decrement(1);
      return true;
   }

   static void уложить(BoryaEntity who, BlockPos где, Direction вдоль) {
      who.stop();
      who.setVelocity(Vec3d.ZERO);
      who.refreshPositionAndAngles(где.getX() + 0.5, где.getY(), где.getZ() + 0.5, вдоль.asRotation(), 0.0F);
      who.setBodyYaw(вдоль.asRotation());
      who.setHeadYaw(вдоль.asRotation());
   }

   private static boolean дошёл(BoryaEntity who, BlockPos где) {
      double dx = who.getX() - (где.getX() + 0.5);
      double dz = who.getZ() - (где.getZ() + 0.5);
      return dx * dx + dz * dz <= 0.2025 && Math.abs(who.getY() - где.getY()) < 1.0;
   }

   static boolean открыть(BoryaEntity who, ServerWorld мир, Object чей) {
      List<BlockPos> что = new ArrayList<>(who.нораОткрыть());

      while (!что.isEmpty() && мир.getBlockState(что.get(0)).isAir()) {
         что.remove(0);
      }

      who.нораОткрыть(что);
      if (что.isEmpty()) {
         return true;
      }

      if (выкопать(who, мир, что.get(0), чей)) {
         что.remove(0);
         who.нораОткрыть(что);
      }

      return что.isEmpty();
   }

   enum Вид {
      ДОМ,
      СТЕНА,
      ВНИЗ;
   }

   private static final class Ход {
      BlockPos где;
      double сделано;
      int взмах;
   }

   enum Шаг {
      ИДЁТ,
      КОПАЕТ,
      ЗАХОДИТ,
      ЗАКРЫВАЕТ,
      ЛЕЖИТ;
   }
}
