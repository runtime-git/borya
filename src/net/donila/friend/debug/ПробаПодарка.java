package net.donila.friend.debug;

import net.minecraft.entity.player.PlayerEntity;

public final class ПробаПодарка {
   public static final String ТЕГ = "mcfriend.proba_podarka";
   public static double последний = -1.0;
   public static int посчитано;

   private ПробаПодарка() {
   }

   public static void сказать(
      PlayerEntity кто,
      String что,
      double p,
      boolean подарок,
      double угол,
      double взгляд,
      double даль,
      double близко,
      double упала,
      double рядом,
      double скорость,
      double стоял
   ) {
      последний = p;
      посчитано++;
   }
}
