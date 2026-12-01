package net.donila.friend.drop;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;

public final class Drops {
   public static final Predicate<ItemEntity> ЛЮБОЕ = dropped -> true;
   public static final Predicate<ItemEntity> ОТЛЕЖАВШЕЕСЯ = dropped -> !dropped.cannotPickup();

   private Drops() {
   }

   public static List<Drops.Taken> gather(LivingEntity who, Box where, UnaryOperator<ItemStack> into, Predicate<ItemEntity> wanted) {
      List<Drops.Taken> took = new ArrayList<>();

      for (ItemEntity dropped : who.getWorld().getNonSpectatingEntities(ItemEntity.class, where)) {
         if (dropped.isAlive() && wanted.test(dropped)) {
            ItemStack lying = dropped.getStack();
            int had = lying.getCount();
            ItemStack left = into.apply(lying);
            int taken = had - left.getCount();
            if (taken > 0) {
               who.sendPickup(dropped, taken);
               if (left.isEmpty()) {
                  dropped.discard();
               } else {
                  dropped.setStack(left);
               }

               pop(who);
               took.add(new Drops.Taken(lying.copyWithCount(taken), dropped.getOwner() instanceof PlayerEntity thrower ? thrower : null, dropped.getItemAge()));
            }
         }
      }

      return took;
   }

   private static void pop(LivingEntity who) {
      float pitch = ((who.getRandom().nextFloat() - who.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F;
      who.getWorld().playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.NEUTRAL, 0.2F, pitch);
   }

   public static Predicate<ItemEntity> notFrom(Entity who) {
      return dropped -> dropped.getOwner() != who;
   }

   public record Taken(ItemStack what, PlayerEntity from, int возраст) {
   }
}
