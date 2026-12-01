package net.donila.friend.nodes;

import java.util.function.Predicate;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.FoodComponent.StatusEffectEntry;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.ShearsItem;
import net.minecraft.item.SwordItem;

final class Rules {
   static final String ЛИШНЕЕ = "лишнее";
   static final String ЕДА = "еда";
   static final String СЪЕДОБНАЯ_ЕДА = "съедобная еда";
   static final String ОТРАВА = "отрава";
   static final String ИНСТРУМЕНТ = "инструмент";
   static final String ЧТО_НИБУДЬ = "что-нибудь";

   private Rules() {
   }

   static Predicate<ItemStack> of(String name) {
      return switch (name) {
         case "лишнее" -> stack -> !mine(stack);
         case "еда" -> stack -> stack.contains(DataComponentTypes.FOOD);
         case "съедобная еда" -> stack -> stack.contains(DataComponentTypes.FOOD) && !poisons(stack);
         case "отрава" -> Rules::poisons;
         case "инструмент" -> Rules::tool;
         case "что-нибудь" -> stack -> !stack.isEmpty();
         default -> throw new IllegalArgumentException("правила «" + name + "» мод не знает");
      };
   }

   private static boolean poisons(ItemStack stack) {
      FoodComponent food = (FoodComponent)stack.get(DataComponentTypes.FOOD);
      if (food == null) {
         return false;
      }

      for (StatusEffectEntry chance : food.effects()) {
         if (!((StatusEffect)chance.effect().getEffectType().value()).isBeneficial()) {
            return true;
         }
      }

      return false;
   }

   private static boolean tool(ItemStack stack) {
      return stack.getItem() instanceof MiningToolItem || stack.getItem() instanceof SwordItem || stack.getItem() instanceof ShearsItem;
   }

   private static boolean mine(ItemStack stack) {
      return tool(stack) || stack.contains(DataComponentTypes.FOOD);
   }
}
