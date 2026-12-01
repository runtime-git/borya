package net.donila.friend.food;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;

public final class Food {
   public static final double SCALE = 2.0;

   private Food() {
   }

   public static boolean edible(ItemStack stack) {
      return !stack.isEmpty() && stack.contains(DataComponentTypes.FOOD);
   }

   public static double restores(ItemStack stack) {
      FoodComponent food = (FoodComponent)stack.get(DataComponentTypes.FOOD);
      return food == null ? 0.0 : food.nutrition() / 2.0;
   }

   public static ItemStack best(Inventory bag, double room) {
      ItemStack best = ItemStack.EMPTY;
      double most = 0.0;
      if (bag != null && !(room <= 0.0)) {
         for (int slot = 0; slot < bag.size(); slot++) {
            ItemStack stack = bag.getStack(slot);
            if (edible(stack)) {
               double gives = restores(stack);
               if (gives <= room && gives > most) {
                  most = gives;
                  best = stack;
               }
            }
         }

         return best;
      } else {
         return best;
      }
   }

   public static ItemStack modest(Inventory bag, double room) {
      ItemStack best = ItemStack.EMPTY;
      double least = Double.MAX_VALUE;
      if (bag != null && !(room <= 0.0)) {
         for (int slot = 0; slot < bag.size(); slot++) {
            ItemStack stack = bag.getStack(slot);
            if (edible(stack)) {
               double gives = restores(stack);
               if (gives <= room && gives < least) {
                  least = gives;
                  best = stack;
               }
            }
         }

         return best;
      } else {
         return best;
      }
   }

   public static ItemStack smallest(Inventory bag) {
      ItemStack best = ItemStack.EMPTY;
      double least = Double.MAX_VALUE;
      if (bag == null) {
         return best;
      }

      for (int slot = 0; slot < bag.size(); slot++) {
         ItemStack stack = bag.getStack(slot);
         if (edible(stack)) {
            double gives = restores(stack);
            if (gives < least) {
               least = gives;
               best = stack;
            }
         }
      }

      return best;
   }

   public static int chewTicks(ItemStack stack) {
      FoodComponent food = (FoodComponent)stack.get(DataComponentTypes.FOOD);
      return food == null ? 0 : Math.max(1, Math.round(food.eatSeconds() * 20.0F));
   }

   public static double eat(Inventory bag, ItemStack stack) {
      if (bag != null && edible(stack)) {
         double gives = restores(stack);
         stack.decrement(1);

         for (int slot = 0; slot < bag.size(); slot++) {
            if (bag.getStack(slot) == stack && stack.isEmpty()) {
               bag.setStack(slot, ItemStack.EMPTY);
               break;
            }
         }

         bag.markDirty();
         return gives;
      } else {
         return 0.0;
      }
   }
}
