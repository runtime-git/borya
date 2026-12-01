package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

final class Мастерская {
   static final int СТУКОВ = 3;
   static final int МЕЖДУ = 7;
   static final int ПОКАЗ = 20;
   static final int ФРАЗА_ЖДЁТ = 200;
   static final double ВПЛОТНУЮ = 2.0;
   static final int ДОЙТИ = 1200;
   private final BlockPos верстак;
   private final ArrayDeque<ДеревянныеВещи.Изделие> очередь;
   final List<ДеревянныеВещи.Изделие> сделал = new ArrayList<>();
   private Мастерская.Шаг шаг = Мастерская.Шаг.ИДТИ;
   private int тиков;
   private int стуков;
   private boolean показывает;
   private ItemStack былоВЛевой = ItemStack.EMPTY;
   private ItemStack сделанная = ItemStack.EMPTY;
   private int trip = -1;
   private BlockPos послан;
   private long идтиНеРаньше;
   private long дойтиДо = -1L;
   private int неВышло;
   String почему = "";
   private Object фраза;
   private int фразуЖдёт;
   private Vec3d рука;
   boolean безФразы;

   Мастерская(BlockPos верстак, List<? extends ДеревянныеВещи.Изделие> что) {
      this.верстак = верстак.toImmutable();
      this.очередь = new ArrayDeque<>(что);
   }

   BlockPos верстак() {
      return this.верстак;
   }

   ДеревянныеВещи.Изделие сейчас() {
      return this.очередь.peek();
   }

   ItemStack мастерит() {
      ДеревянныеВещи.Изделие з = this.очередь.peek();
      return з == null ? ItemStack.EMPTY : new ItemStack(з.предмет());
   }

   Мастерская.Шаг шаг() {
      return this.шаг;
   }

   boolean тик(BoryaEntity who, ServerWorld мир, Object чья) {
      if (this.шаг != Мастерская.Шаг.ГОТОВО && this.шаг != Мастерская.Шаг.НЕ_ВЫШЛО) {
         if (!мир.getBlockState(this.верстак).isOf(Blocks.CRAFTING_TABLE)) {
            return this.неВышло(who, "верстака нет");
         }

         if (who.отвечает()) {
            return false;
         }

         Vec3d центр = Vec3d.ofCenter(this.верстак);
         switch (this.шаг) {
            case ИДТИ:
               if (this.дойтиДо < 0L) {
                  this.дойтиДо = мир.getTime() + 1200L;
               }

               if (this.подойти(who, мир)) {
                  if (this.trip >= 0 && who.trip() == this.trip) {
                     who.stop();
                  }

                  this.trip = -1;
                  this.шаг = Мастерская.Шаг.ПОВЕРНУТЬСЯ;
                  this.тиков = 0;
               } else if (this.неВышло >= 3 || мир.getTime() > this.дойтиДо) {
                  return this.неВышло(who, "не дошёл до верстака");
               }
               break;
            case ПОВЕРНУТЬСЯ:
               Gaze.глазами(who, центр);
               if (++this.тиков >= 6 && (Gaze.вбокДо(who, центр) <= 15.0 || this.тиков >= 30)) {
                  this.шаг = Мастерская.Шаг.СТУЧАТЬ;
                  this.тиков = 0;
                  this.стуков = 0;
               }
               break;
            case СТУЧАТЬ:
               Gaze.глазами(who, центр);
               if (this.тиков % 7 == 0 && this.стуков < 3) {
                  who.swingHand(Hand.MAIN_HAND);
                  мир.playSound(null, this.верстак, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.BLOCKS, 0.7F, 0.85F + who.getRandom().nextFloat() * 0.2F);
                  this.стуков++;
               }

               this.тиков++;
               if (this.стуков >= 3 && this.тиков >= 21) {
                  ДеревянныеВещи.Изделие в = this.очередь.peek();
                  ItemStack вещь = в instanceof ДеревянныеВещи.Заказ заказ
                     ? ДеревянныеВещи.сделать(who, мир, заказ)
                     : ЖелезныеВещи.сделать(who, мир, (ЖелезныеВещи.Доспех)в);
                  if (вещь.isEmpty()) {
                     return this.неВышло(
                        who,
                        (
                              в.ступень() == ДеревянныеВещи.Ступень.ЖЕЛЕЗО
                                 ? "не хватило слитков, палок или досок на "
                                 : (в.ступень() == ДеревянныеВещи.Ступень.КАМЕНЬ ? "не хватило камня или палок на " : "не хватило дерева на ")
                           )
                           + в.имя()
                     );
                  }

                  who.запасЖелеза().пересчитать();
                  this.показать(who, вещь);
                  this.сделанная = вещь.copy();
                  ItemStack остаток = who.stow(вещь);
                  if (!остаток.isEmpty()) {
                     who.dropStack(остаток);
                  }

                  мир.playSound(null, who.getBlockPos(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.NEUTRAL, 0.3F, 1.5F);
                  McFriend.LOGGER.info("Боря: добыча — сделал {} у верстака {}", в.имя(), this.верстак.toShortString());
                  this.фраза = null;
                  this.фразуЖдёт = 0;
                  if (!this.безФразы && ДеревянныеВещи.тыРядом(who) != null) {
                     Object знак = new Object();
                     List<Identifier> все = List.of(Lines.ИНСТР_СДЕЛАЛ, Lines.КАМЕНЬ_СДЕЛАЛ, Lines.ЖЕЛЕЗО_СДЕЛАЛ);
                     Identifier вид = в.ступень() == ДеревянныеВещи.Ступень.ЖЕЛЕЗО
                        ? Lines.ЖЕЛЕЗО_СДЕЛАЛ
                        : (в.ступень() == ДеревянныеВещи.Ступень.КАМЕНЬ ? Lines.КАМЕНЬ_СДЕЛАЛ : Lines.ИНСТР_СДЕЛАЛ);
                     long t = мир.getTime();
                     boolean можно = все.stream().allMatch(дx -> дx.equals(вид) || who.said().можно(дx, t));
                     if (можно && Remark.сказать(who, вид, знак, Set.of(), Set.of(), Map.of("вещь", в.имя()))) {
                        this.фраза = знак;

                        for (Identifier д : все) {
                           if (!д.equals(вид)) {
                              who.said().было(д, t);
                           }
                        }
                     }
                  }

                  this.рука = УчитсяКопать.гдеРука(who);
                  this.шаг = Мастерская.Шаг.ПОКАЗАТЬ;
                  this.тиков = 0;
               }
               break;
            case ПОКАЗАТЬ:
               who.eyes().смотреть(this.рука, false);
               this.тиков++;
               boolean говорит = this.фраза != null && who.bubble().моя(this.фраза);
               if (говорит && who.bubble().чья() != this.фраза && ++this.фразуЖдёт >= 200) {
                  McFriend.LOGGER.info("Боря: добыча — фраза про {} не дождалась очереди за {} с: не говорю", this.очередь.peek().имя(), 10);
                  this.фразуПрочь(who);
                  говорит = false;
               }

               if (this.тиков >= 20 && !говорит) {
                  this.фраза = null;
                  this.убратьПоказ(who);
                  вЛапуЛучшую(who, this.сделанная);
                  if (this.очередь.peek() instanceof ЖелезныеВещи.Доспех) {
                     Снаряжение.надеть(who);
                  }

                  this.сделанная = ItemStack.EMPTY;
                  this.сделал.add(this.очередь.poll());
                  if (this.очередь.isEmpty()) {
                     this.отпуститьВзгляд(who);
                     this.шаг = Мастерская.Шаг.ГОТОВО;
                     return true;
                  }

                  this.шаг = Мастерская.Шаг.СТУЧАТЬ;
                  this.тиков = 0;
                  this.стуков = 0;
               }
         }

         return false;
      } else {
         return true;
      }
   }

   private boolean неВышло(BoryaEntity who, String почему) {
      this.почему = почему;
      this.шаг = Мастерская.Шаг.НЕ_ВЫШЛО;
      this.фразуПрочь(who);
      this.убратьПоказ(who);
      this.отпуститьВзгляд(who);
      McFriend.LOGGER.info("Боря: добыча — за верстаком не вышло: {}", почему);
      return true;
   }

   private static void вЛапуЛучшую(BoryaEntity who, ItemStack сделал) {
      ItemStack вЛапе = who.getMainHandStack();
      int ячейка = МешокБори.своя(сделал);
      if (!сделал.isEmpty()
         && !вЛапе.isEmpty()
         && ячейка >= 0
         && МешокБори.своя(вЛапе) == ячейка
         && МешокБори.весИнструмента(сделал) > МешокБори.весИнструмента(вЛапе)) {
         Inventory мешок = who.bag();

         for (int i = 0; i < мешок.size(); i++) {
            ItemStack s = мешок.getStack(i);
            if (ItemStack.areItemsAndComponentsEqual(s, сделал)) {
               мешок.setStack(i, вЛапе);
               who.setStackInHand(Hand.MAIN_HAND, s);
               who.setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0F);
               McFriend.LOGGER.info("Боря: добыча — {} в лапу вместо {}", s.getName().getString(), вЛапе.getName().getString());
               return;
            }
         }
      }
   }

   private void показать(BoryaEntity who, ItemStack вещь) {
      if (!this.показывает) {
         this.былоВЛевой = who.getOffHandStack().copy();
      }

      who.equipStack(EquipmentSlot.OFFHAND, вещь.copyWithCount(1));
      who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.0F);
      who.показывать(true);
      this.показывает = true;
   }

   void убратьПоказ(BoryaEntity who) {
      if (this.показывает) {
         this.показывает = false;
         who.показывать(false);
         who.equipStack(EquipmentSlot.OFFHAND, this.былоВЛевой);
         who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085F);
         this.былоВЛевой = ItemStack.EMPTY;
      }
   }

   private void фразуПрочь(BoryaEntity who) {
      if (this.фраза != null && who.bubble().моя(this.фраза) && who.bubble().чья() != this.фраза) {
         who.bubble().оборвать(this.фраза);
      }

      this.фраза = null;
   }

   private void отпуститьВзгляд(BoryaEntity who) {
      Gaze.отпустить(who, this.рука);
      Gaze.отпустить(who, Vec3d.ofCenter(this.верстак));
      this.рука = null;
   }

   void бросить(BoryaEntity who) {
      this.фразуПрочь(who);
      this.убратьПоказ(who);
      this.отпуститьВзгляд(who);
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      this.trip = -1;
   }

   private boolean подойти(BoryaEntity who, ServerWorld мир) {
      double dx = who.getX() - (this.верстак.getX() + 0.5);
      double dz = who.getZ() - (this.верстак.getZ() + 0.5);
      if (Math.hypot(dx, dz) <= 2.0 && Math.abs(who.getY() - this.верстак.getY()) < 2.5) {
         return true;
      }

      long сейчас = мир.getTime();
      boolean идёт = this.trip >= 0 && who.trip() == this.trip;
      if (!идёт && сейчас >= this.идтиНеРаньше) {
         BlockPos куда = ДеревянныеВещи.гдеВстать(мир, who, this.верстак);
         if (куда != null && who.sendTo(куда)) {
            this.trip = who.trip();
            this.послан = куда;
         } else {
            this.неВышло++;
         }

         this.идтиНеРаньше = сейчас + 20L;
      }

      return false;
   }

   enum Шаг {
      ИДТИ,
      ПОВЕРНУТЬСЯ,
      СТУЧАТЬ,
      ПОКАЗАТЬ,
      ГОТОВО,
      НЕ_ВЫШЛО;
   }
}
