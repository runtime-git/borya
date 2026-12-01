package net.donila.friend.drop;

import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public final class Toss {
   public static final float SPEED = 0.3F;
   public static final float LIFT = 0.1F;
   public static final int DELAY = 40;
   static final double ДАЛЬ_НА_СКОРОСТЬ = 11.1;
   static final int ПОД_НОГИ_ЖДАТЬ = 10;
   static final float ПОД_НОГИ_ДАЛЬШЕ = 0.5F;
   static final double ВВЕРХ_ВПЛОТНУЮ = 1.2;
   static final double ВВЕРХ_НЕ_РЕЗЧЕ = 1.0;
   static final double ВВЕРХ_ВБОК_НЕ_РЕЗЧЕ = 0.6;

   private Toss() {
   }

   public static ItemEntity toss(LivingEntity who, ItemStack what, Vec3d where) {
      return бросить(who, what, where, 0.3F, 40);
   }

   public static ItemEntity подНоги(LivingEntity who, ItemStack what, Vec3d where) {
      double даль = Math.hypot(where.x - who.getX(), where.z - who.getZ());
      return бросить(who, what, where, (float)Math.min(0.5, даль / 11.1), 10);
   }

   public static ItemEntity вверх(LivingEntity who, ItemStack what, Vec3d where) {
      if (what != null && !what.isEmpty()) {
         Vec3d рука = new Vec3d(who.getX(), who.getEyeY() - 0.3, who.getZ());
         Vec3d дуга = дугаВверх(who, рука, where);
         if (дуга == null) {
            return null;
         }

         ItemEntity thrown = new ItemEntity(who.getWorld(), рука.x, рука.y, рука.z, what.copy());
         thrown.setVelocity(дуга);
         thrown.setThrower(who);
         thrown.setPickupDelay(0);
         who.getWorld().spawnEntity(thrown);
         who.swingHand(Hand.MAIN_HAND);
         return thrown;
      } else {
         return null;
      }
   }

   public static boolean можноВверх(LivingEntity who, Vec3d where) {
      return дугаВверх(who, new Vec3d(who.getX(), who.getEyeY() - 0.3, who.getZ()), where) != null;
   }

   private static Vec3d дугаВверх(LivingEntity who, Vec3d рука, Vec3d where) {
      boolean вплотную = Math.hypot(where.x - рука.x, where.z - рука.z) <= 1.2;
      Vec3d куда = вплотную ? new Vec3d(рука.x, where.y + 0.3, рука.z) : where.add(0.0, 0.3, 0.0);
      double вбокX = куда.x - рука.x;
      double вбокZ = куда.z - рука.z;
      double вбок = Math.hypot(вбокX, вбокZ);
      double вверх = куда.y - рука.y;
      double g = 0.04;
      double d = 0.98;
      double предел = -g / (1.0 - d);

      for (int тиков = 6; тиков <= 40; тиков++) {
         double сумма = (1.0 - Math.pow(d, тиков)) / (1.0 - d);
         double v0 = g + предел + (вверх - тиков * предел) / сумма;
         double w0 = вбок / сумма;
         double подлёт = предел + (v0 - g - предел) * Math.pow(d, тиков - 1);
         if (!(подлёт > -0.05) && !(v0 > 1.0) && !(w0 > 0.6)) {
            double wx = вбок < 1.0E-4 ? 0.0 : вбокX / вбок * w0;
            double wz = вбок < 1.0E-4 ? 0.0 : вбокZ / вбок * w0;
            if (чисто(who, рука, wx, v0, wz, тиков)) {
               return new Vec3d(wx, v0, wz);
            }
         }
      }

      return null;
   }

   private static boolean чисто(LivingEntity who, Vec3d от, double wx, double vy, double wz, int тиков) {
      Vec3d было = от;
      double x = wx;
      double y = vy;
      double z = wz;
      if (!who.getWorld().isSpaceEmpty(Box.of(от, 0.25, 0.25, 0.25))) {
         return false;
      }

      for (int т = 0; т < тиков; т++) {
         y -= 0.04;
         Vec3d стало = было.add(x, y, z);
         if (who.getWorld().raycast(new RaycastContext(было, стало, ShapeType.COLLIDER, FluidHandling.NONE, who)).getType() != Type.MISS
            || !who.getWorld().isSpaceEmpty(Box.of(стало, 0.25, 0.25, 0.25))) {
            return false;
         }

         было = стало;
         x *= 0.98;
         y *= 0.98;
         z *= 0.98;
      }

      return true;
   }

   private static ItemEntity бросить(LivingEntity who, ItemStack what, Vec3d where, float скорость, int ждать) {
      if (what != null && !what.isEmpty()) {
         ItemEntity thrown = new ItemEntity(who.getWorld(), who.getX(), who.getEyeY() - 0.3, who.getZ(), what.copy());
         Vec3d aim = where == null ? who.getRotationVector() : where.subtract(who.getX(), who.getEyeY() - 0.3, who.getZ());
         Vec3d flat = new Vec3d(aim.x, 0.0, aim.z);
         Vec3d push = flat.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, 0.1F, 0.0) : flat.normalize().multiply(скорость).add(0.0, 0.1F, 0.0);
         thrown.setVelocity(push);
         thrown.setThrower(who);
         thrown.setPickupDelay(ждать);
         who.getWorld().spawnEntity(thrown);
         who.swingHand(Hand.MAIN_HAND);
         return thrown;
      } else {
         return null;
      }
   }

   public static ItemStack take(Inventory bag, ItemStack like, int howMany) {
      if (bag != null && like != null && !like.isEmpty() && howMany > 0) {
         ItemStack out = ItemStack.EMPTY;
         int left = howMany;

         for (int slot = 0; slot < bag.size() && left > 0; slot++) {
            ItemStack there = bag.getStack(slot);
            if (!there.isEmpty() && ItemStack.areItemsAndComponentsEqual(there, like)) {
               int taken = Math.min(left, there.getCount());
               if (out.isEmpty()) {
                  out = there.copyWithCount(taken);
               } else {
                  out.increment(taken);
               }

               there.decrement(taken);
               left -= taken;
               if (there.isEmpty()) {
                  bag.setStack(slot, ItemStack.EMPTY);
               }
            }
         }

         if (!out.isEmpty()) {
            bag.markDirty();
         }

         return out;
      } else {
         return ItemStack.EMPTY;
      }
   }

   public static String name(ItemStack what) {
      if (what != null && !what.isEmpty()) {
         String label = what.getName().getString();
         return what.getCount() > 1 ? label + " ×" + what.getCount() : label;
      } else {
         return "ничего";
      }
   }
}
