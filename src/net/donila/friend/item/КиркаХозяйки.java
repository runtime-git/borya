package net.donila.friend.item;

import java.util.List;
import net.donila.friend.skills.MineProgress;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class КиркаХозяйки {
   private static final String МЕТКА = "mcfriend_kirka_hozyaiki";
   public static final int БЛОКОВ = 40;
   public static final int ТРЕЩИТ = 5;

   private КиркаХозяйки() {
   }

   public static ItemStack новая() {
      ItemStack s = new ItemStack(Items.WOODEN_PICKAXE);
      s.set(DataComponentTypes.ITEM_NAME, Text.literal("Кирка прежней хозяйки"));
      s.set(
         DataComponentTypes.LORE,
         new LoreComponent(
            List.of(Text.literal("Досталась Боре от прежней хозяйки. Совсем старая.").styled(стиль -> стиль.withColor(Formatting.GRAY).withItalic(false)))
         )
      );
      NbtCompound метка = new NbtCompound();
      метка.putBoolean("mcfriend_kirka_hozyaiki", true);
      s.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(метка));
      s.setDamage(Math.max(0, s.getMaxDamage() - 40));
      return s;
   }

   public static boolean она(ItemStack s) {
      if (!s.isEmpty() && s.isOf(Items.WOODEN_PICKAXE)) {
         NbtComponent д = (NbtComponent)s.get(DataComponentTypes.CUSTOM_DATA);
         return д != null && д.copyNbt().getBoolean("mcfriend_kirka_hozyaiki");
      } else {
         return false;
      }
   }

   public static boolean спрятана(ItemStack s) {
      return она(s) && !MineProgress.взят("к1");
   }

   public static int осталось(ItemStack s) {
      return s.getMaxDamage() - s.getDamage();
   }
}
