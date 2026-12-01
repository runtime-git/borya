package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ПробаПодарка;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Броски {
   public static final double ПОРОГ = 0.65;
   static final double ОСНОВА = -3.0;
   static final double ВЗГЛЯД = 2.5;
   static final double БЛИЗКО = 1.5;
   static final double УПАЛА = 1.5;
   static final double СТОЯЛ = 1.0;
   static final double УГОЛ_ДА = 15.0;
   static final double УГОЛ_НЕТ = 60.0;
   static final double ДАЛЬ_ДА = 3.0;
   static final double ДАЛЬ_НЕТ = 8.0;
   static final double УПАЛА_ДА = 1.5;
   static final double УПАЛА_НЕТ = 3.5;
   static final double СКОРОСТЬ_ДА = 1.0;
   static final double СКОРОСТЬ_НЕТ = 5.0;
   static final double ЗАМЕЧАЕТ = 16.0;
   static final int ЛЕЧЬ_ДОЛЬШЕ = 30;
   static final int ГЛЯНУТЬ = 20;
   static final double ЗАБЫТЬ_ДАЛЬ = 24.0;
   static final int ЗАБЫТЬ_ПОСЛЕ = 6000;
   static final int СЛЕД = 6;
   private final Map<UUID, Броски.Бросок> все = new LinkedHashMap<>();
   private final Map<UUID, ArrayDeque<Vec3d>> следы = new HashMap<>();

   public void тик(BoryaEntity who) {
      if (who.getWorld() instanceof ServerWorld мир) {
         long var12 = мир.getTime();

         for (PlayerEntity ты : мир.getPlayers()) {
            ArrayDeque<Vec3d> след = this.следы.computeIfAbsent(ты.getUuid(), u -> new ArrayDeque<>());
            if (ты.distanceTo(who) > 32.0) {
               след.clear();
            } else {
               след.addLast(ты.getPos());

               while (след.size() > 6) {
                  след.removeFirst();
               }
            }
         }

         for (ItemEntity e : мир.getEntitiesByClass(
            ItemEntity.class, who.getBoundingBox().expand(16.0), в -> в.isAlive() && в.getItemAge() <= 2 && в.getOwner() instanceof PlayerEntity
         )) {
            if (!this.все.containsKey(e.getUuid()) && e.getOwner() instanceof PlayerEntity ты && !ты.isSpectator()) {
               Броски.Суд суд = просьба(who, e.getStack(), var12) ? Броски.Суд.ПРОСЬБА : Броски.Суд.ЛЕТИТ;
               this.все.put(e.getUuid(), new Броски.Бросок(e, ты, угол(ты, who), ты.distanceTo(who), this.скорость(ты), суд, var12));
               if (суд == Броски.Суд.ПРОСЬБА) {
                  boolean ищет = who.tasks().current() instanceof Поесть поесть && !поесть.просит() && поесть.ищетСебе(who);
                  McFriend.LOGGER
                     .info("Боря: {} от тебя — {}, беру без суда", e.getStack().getName().getString(), ищет ? "голоден, ищу еду" : "это я сам просил");
               }
            }
         }

         Iterator<Entry<UUID, Броски.Бросок>> it = this.все.entrySet().iterator();

         while (it.hasNext()) {
            Броски.Бросок б = it.next().getValue();
            ItemEntity e = б.вещь;
            if (!e.isAlive() || e.getWorld() != мир || e.distanceTo(who) > 24.0 || e.getItemAge() > 6000) {
               it.remove();
            } else if (б.суд == Броски.Суд.ЛЕТИТ) {
               boolean легла = e.isOnGround()
                  || e.isTouchingWater()
                  || e.getItemAge() > 5 && e.getVelocity().lengthSquared() < 4.0E-4
                  || e.getItemAge() >= 30
                  || !e.cannotPickup();
               if (легла) {
                  this.судить(who, б, var12);
               }
            }
         }
      }
   }

   private void судить(BoryaEntity who, Броски.Бросок б, long сейчас) {
      double dx = б.вещь.getX() - who.getX();
      double dz = б.вещь.getZ() - who.getZ();
      б.упала = Math.sqrt(dx * dx + dz * dz);
      double взгляд = 2.5 * доля(б.угол, 15.0, 60.0);
      double близко = 1.5 * доля(б.даль, 3.0, 8.0);
      double рядом = 1.5 * доля(б.упала, 1.5, 3.5);
      double стоял = 1.0 * доля(б.скорость, 1.0, 5.0);
      б.процент = 1.0 / (1.0 + Math.exp(-(-3.0 + взгляд + близко + рядом + стоял)));
      б.суд = б.процент >= 0.65 ? Броски.Суд.ПОДАРОК : Броски.Суд.МУСОР;
      б.судилВ = сейчас;
      String что = б.вещь.getStack().getName().getString();
      McFriend.LOGGER
         .info(
            "Боря: {} — {} {}% (повёрнут {}°, ты в {} бл, легла в {} бл, шёл {} бл/с)",
            new Object[]{
               что,
               б.суд == Броски.Суд.ПОДАРОК ? "подарок" : "мусор, не беру",
               Math.round(б.процент * 100.0),
               String.format(Locale.ROOT, "%.0f", б.угол),
               String.format(Locale.ROOT, "%.1f", б.даль),
               String.format(Locale.ROOT, "%.1f", б.упала),
               String.format(Locale.ROOT, "%.1f", б.скорость)
            }
         );
      if (who.getCommandTags().contains("mcfriend.proba_podarka")) {
         ПробаПодарка.сказать(б.кто, что, б.процент, б.суд == Броски.Суд.ПОДАРОК, б.угол, взгляд, б.даль, близко, б.упала, рядом, б.скорость, стоял);
      }
   }

   static boolean просьба(BoryaEntity who, ItemStack s, long сейчас) {
      if (!s.contains(DataComponentTypes.FOOD)
         || !(who.tasks().current() instanceof Поесть поесть && (поесть.просит() || поесть.ищетСебе(who) && Поесть.можноИзРук(s)))
            && !who.голод().кусочекЖдёт(сейчас)) {
         if (s.isIn(ItemTags.AXES) && Инструменты.ждётТопор(who)) {
            return true;
         } else if (who.запасДерева().просит(who, s) || who.запасЖелеза().просит(who, s)) {
            return true;
         } else {
            return !who.снаряжение().ждёт() || (who.снаряжение().ждётБроню() ? !(s.getItem() instanceof ArmorItem) : !s.isIn(ItemTags.SWORDS))
               ? Рыба.рыба(s) && who.рыба().ждёт(сейчас)
               : true;
         }
      } else {
         return true;
      }
   }

   static double угол(PlayerEntity ты, Entity к) {
      double dx = к.getX() - ты.getX();
      double dz = к.getZ() - ты.getZ();
      if (dx * dx + dz * dz < 1.0E-4) {
         return 0.0;
      }

      double надо = Math.toDegrees(Math.atan2(-dx, dz));
      return Math.abs(MathHelper.wrapDegrees(ты.getYaw() - надо));
   }

   double скорость(PlayerEntity ты) {
      ArrayDeque<Vec3d> след = this.следы.get(ты.getUuid());
      if (след != null && след.size() >= 2) {
         Vec3d было = след.peekFirst();
         Vec3d стало = след.peekLast();
         double dx = стало.x - было.x;
         double dz = стало.z - было.z;
         return Math.sqrt(dx * dx + dz * dz) * 20.0 / (след.size() - 1);
      } else {
         return 0.0;
      }
   }

   static double доля(double x, double да, double нет) {
      return MathHelper.clamp((нет - x) / (нет - да), 0.0, 1.0);
   }

   public boolean мусор(ItemEntity e) {
      Броски.Бросок б = this.все.get(e.getUuid());
      return б != null && б.суд == Броски.Суд.МУСОР;
   }

   public boolean ждётСуда(ItemEntity e) {
      Броски.Бросок б = this.все.get(e.getUuid());
      return б != null && б.суд == Броски.Суд.ЛЕТИТ;
   }

   public Boolean судил(ItemEntity e) {
      Броски.Бросок б = this.все.get(e.getUuid());
      return б != null && б.суд != Броски.Суд.ЛЕТИТ ? б.взять() : null;
   }

   public ItemEntity ближнийПодарок(BoryaEntity who, Predicate<ItemStack> какой) {
      ItemEntity ближний = null;

      for (Броски.Бросок б : this.все.values()) {
         ItemEntity e = б.вещь;
         if (б.взять()
            && !б.недойти
            && e.isAlive()
            && какой.test(e.getStack())
            && Pickup.лежит(e)
            && !Pickup.достаёт(who, e)
            && !(e.distanceTo(who) > 8.0)
            && (ближний == null || e.squaredDistanceTo(who) < ближний.squaredDistanceTo(who))) {
            ближний = e;
         }
      }

      return ближний;
   }

   public void недойти(ItemEntity e) {
      Броски.Бросок б = this.все.get(e.getUuid());
      if (б != null) {
         б.недойти = true;
      }
   }

   public ItemEntity глядеть(long сейчас) {
      Броски.Бросок последний = null;

      for (Броски.Бросок б : this.все.values()) {
         boolean глядит = б.суд == Броски.Суд.ЛЕТИТ || б.суд == Броски.Суд.ПРОСЬБА && сейчас - б.бросилВ <= 50L || б.судилВ >= 0L && сейчас - б.судилВ <= 20L;
         if (глядит && б.вещь.isAlive() && (последний == null || б.бросилВ >= последний.бросилВ)) {
            последний = б;
         }
      }

      return последний != null ? последний.вещь : null;
   }

   public boolean мусорРядом(PlayerEntity ты, BoryaEntity who) {
      for (Броски.Бросок б : this.все.values()) {
         if (б.суд == Броски.Суд.МУСОР && б.кто == ты && б.вещь.isAlive() && б.вещь.distanceTo(who) <= 8.0) {
            return true;
         }
      }

      return false;
   }

   public int этоТебе(PlayerEntity ты, BoryaEntity who) {
      int стало = 0;

      for (Броски.Бросок б : this.все.values()) {
         if (б.суд == Броски.Суд.МУСОР && б.кто == ты && б.вещь.isAlive() && б.вещь.distanceTo(who) <= 8.0) {
            б.суд = Броски.Суд.ПОДАРОК;
            б.недойти = false;
            стало++;
         }
      }

      McFriend.LOGGER.info("Боря: «Это тебе» — {} мусорных стали подарками", стало);
      return стало;
   }

   public static final class Бросок {
      final ItemEntity вещь;
      final PlayerEntity кто;
      final double угол;
      final double даль;
      final double скорость;
      Броски.Суд суд;
      double процент = -1.0;
      double упала = -1.0;
      long судилВ = -1L;
      long бросилВ;
      boolean недойти;

      Бросок(ItemEntity вещь, PlayerEntity кто, double угол, double даль, double скорость, Броски.Суд суд, long бросилВ) {
         this.вещь = вещь;
         this.кто = кто;
         this.угол = угол;
         this.даль = даль;
         this.скорость = скорость;
         this.суд = суд;
         this.бросилВ = бросилВ;
      }

      boolean взять() {
         return this.суд == Броски.Суд.ПОДАРОК || this.суд == Броски.Суд.ПРОСЬБА;
      }
   }

   public enum Суд {
      ЛЕТИТ,
      ПОДАРОК,
      МУСОР,
      ПРОСЬБА;
   }
}
