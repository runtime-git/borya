package net.donila.friend.item;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;

public final class Чары {
   private Чары() {
   }

   public static int уровень(ItemStack вещь, RegistryKey<Enchantment> чары) {
      for (Entry<RegistryEntry<Enchantment>> ч : вещь.getEnchantments().getEnchantmentEntries()) {
         if (((RegistryEntry)ч.getKey()).matchesKey(чары)) {
            return ч.getIntValue();
         }
      }

      return 0;
   }

   public static double эффективность(ItemStack вещь) {
      int у = уровень(вещь, Enchantments.EFFICIENCY);
      return у > 0 ? у * у + 1.0 : 0.0;
   }
}
