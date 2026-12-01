package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class Посылка {
   static final int НЕ_ЧАЩЕ = 20;
   static final double ВЕЩЬ = 1.5;
   static final double ТЫ = 2.0;
   private int послалВ = -1073741824;
   private int trip = -1;
   private Vec3d где;

   public void сброс() {
      this.послалВ = -1073741824;
      this.trip = -1;
      this.где = null;
   }

   public boolean идёт(BoryaEntity who) {
      return this.trip >= 0 && who.trip() == this.trip && who.цельХода() != null;
   }

   public boolean пора(BoryaEntity who, Vec3d цель, double сдвиг) {
      return who.age - this.послалВ < 20 ? false : !this.идёт(who) || this.где == null || this.где.distanceTo(цель) > сдвиг;
   }

   public void отметить(BoryaEntity who) {
      this.послалВ = who.age;
   }

   public void послал(BoryaEntity who, Vec3d цель) {
      this.послалВ = who.age;
      this.trip = who.trip();
      this.где = цель;
   }

   public boolean к(BoryaEntity who, BlockPos куда, Vec3d цель, double сдвиг) {
      if (!this.пора(who, цель, сдвиг)) {
         return false;
      }

      boolean пошёл = who.sendTo(куда);
      this.послал(who, цель);
      return пошёл;
   }

   public void кТебе(BoryaEntity who, BlockPos куда, Vec3d ты, double сдвиг) {
      if (this.пора(who, ты, сдвиг)) {
         if (!this.идёт(who) || !who.перецелиться(куда, false)) {
            who.sendTo(куда);
         }

         this.послал(who, ты);
      }
   }
}
