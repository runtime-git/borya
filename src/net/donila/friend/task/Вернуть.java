package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Вернуть implements Task {
   static final int RANK = 11;
   static final int ЖДЁТ = 60;
   private Вернуть.Шаг шаг = Вернуть.Шаг.СМОТРИТ;
   private PlayerEntity ты;
   private Vec3d рука;
   private ItemStack былоВЛевой = ItemStack.EMPTY;
   private int взялВ;
   private int смотритС;
   private boolean кинул;
   private boolean кончил;

   static boolean можно(BoryaEntity who) {
      return Получил.можно(who) || who.tasks().current() instanceof Вернуть;
   }

   @Override
   public String name() {
      return "отдаёт обратно";
   }

   @Override
   public int rank() {
      return 11;
   }

   @Override
   public String doing() {
      return this.шаг == Вернуть.Шаг.СМОТРИТ ? "смотрит, что дали" : (this.кинул ? "отдал" : "говорит, что не умеет");
   }

   @Override
   public boolean claims(BoryaEntity who) {
      Снаряжение.Обратно о = who.снаряжение().обратно();
      if (о == null) {
         return false;
      } else if (who.getWorld().getTime() - о.когда() > 60L) {
         who.снаряжение().вернутьПоСтарому(who);
         return false;
      } else {
         return можно(who) && !who.bubble().говорит();
      }
   }

   @Override
   public void begin(BoryaEntity who) {
      Снаряжение.Обратно о = who.снаряжение().обратно();
      this.шаг = Вернуть.Шаг.СМОТРИТ;
      this.кончил = о == null;
      this.кинул = false;
      this.ты = null;
      this.рука = null;
      this.былоВЛевой = ItemStack.EMPTY;
      if (о != null) {
         who.stop();
         this.ты = о.от();
         this.взялВ = who.age;
         this.смотритС = -1;
         this.былоВЛевой = who.getOffHandStack();
         who.equipStack(EquipmentSlot.OFFHAND, о.что().copyWithCount(1));
         who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.0F);
         who.показывать(true);
         this.рука = гдеРука(who);
         who.eyes().смотреть(this.рука, false);
      }
   }

   private static Vec3d гдеРука(BoryaEntity who) {
      float угол = who.bodyYaw * (float) (Math.PI / 180.0);
      double вперёд = 0.55;
      double влево = 0.3;
      return new Vec3d(
         who.getX() - MathHelper.sin(угол) * вперёд + MathHelper.cos(угол) * влево,
         who.getY() + who.getHeight() * 0.58,
         who.getZ() + MathHelper.cos(угол) * вперёд + MathHelper.sin(угол) * влево
      );
   }

   @Override
   public void tick(BoryaEntity who) {
      if (this.шаг != Вернуть.Шаг.ГОВОРИТ) {
         if (this.смотритС < 0) {
            if (!who.eyes().наЦели() && who.age - this.взялВ < 12) {
               return;
            }

            this.смотритС = who.age;
         }

         if (who.age - this.смотритС >= 10) {
            this.сказать(who);
         }
      } else {
         if (!this.кинул && (who.bubble().чья() == this && кусокСДержи(who) || !who.bubble().моя(this))) {
            this.кинуть(who);
         }

         if (this.кинул && this.ты != null) {
            Gaze.глазами(who, this.ты);
         }
      }
   }

   private static boolean кусокСДержи(BoryaEntity who) {
      String текст = who.bubble().текст();
      return текст != null && текст.toLowerCase(Locale.ROOT).contains("держи");
   }

   private void сказать(BoryaEntity who) {
      Снаряжение.Обратно о = who.снаряжение().обратно();
      if (о == null) {
         this.кончил = true;
      } else {
         who.смотретьПокаГоворит(this.рука, this);
         if (!Remark.сказать(who, Снаряжение.неУмею(о.что()), this, о.метки())) {
            this.кинуть(who);
            this.кончил = true;
         } else {
            this.шаг = Вернуть.Шаг.ГОВОРИТ;
         }
      }
   }

   private void кинуть(BoryaEntity who) {
      this.кинул = true;
      this.убратьИзРуки(who);
      who.swingHand(Hand.OFF_HAND);
      who.снаряжение().вернутьСейчас(who);
   }

   private void убратьИзРуки(BoryaEntity who) {
      who.показывать(false);
      who.equipStack(EquipmentSlot.OFFHAND, this.былоВЛевой);
      who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085F);
      this.былоВЛевой = ItemStack.EMPTY;
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончил || this.шаг == Вернуть.Шаг.ГОВОРИТ && this.кинул && !who.bubble().моя(this);
   }

   @Override
   public void end(BoryaEntity who) {
      if (!this.кинул && who.снаряжение().обратно() != null) {
         this.кинуть(who);
      }

      Gaze.отпустить(who, this.рука);
      Gaze.отпустить(who, this.ты);
      this.ты = null;
      this.рука = null;
   }

   private enum Шаг {
      СМОТРИТ,
      ГОВОРИТ;
   }
}
