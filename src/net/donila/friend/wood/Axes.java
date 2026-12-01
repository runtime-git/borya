package net.donila.friend.wood;

import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.item.Чары;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.block.Blocks;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterials;

public final class Axes {
   private Axes() {
   }

   public static int ступень(ItemStack чем) {
      if (!(!чем.isEmpty() && чем.getItem() instanceof AxeItem && чем.getItem() instanceof ToolItem t)) {
         return 0;
      } else if (t.getMaterial() == ToolMaterials.WOOD) {
         return 1;
      } else if (t.getMaterial() == ToolMaterials.STONE || t.getMaterial() == ToolMaterials.GOLD) {
         return 2;
      } else if (t.getMaterial() == ToolMaterials.IRON) {
         return 3;
      } else {
         return t.getMaterial() == ToolMaterials.DIAMOND ? 4 : 5;
      }
   }

   public static int умеет() {
      return OpenSkills.инструменты();
   }

   public static boolean годится(ItemStack чем) {
      int с = ступень(чем);
      return с > 0 && с <= умеет();
   }

   public static double скорость(ItemStack топор) {
      double с = топор.getMiningSpeedMultiplier(Blocks.OAK_LOG.getDefaultState());
      return с > 1.0 ? с + Чары.эффективность(топор) : с;
   }

   public static int ранг(ItemStack топор) {
      if (ступень(топор) == 0) {
         return 0;
      }

      int быстрота = (int)Math.min(499L, Math.round(скорость(топор) * 10.0));
      return (золотой(топор) ? 1 : 500) + быстрота;
   }

   private static boolean золотой(ItemStack топор) {
      return топор.getItem() instanceof ToolItem t && t.getMaterial() == ToolMaterials.GOLD;
   }

   public static ItemStack лучший(WalkerEntity who) {
      ItemStack лучший = годится(who.getMainHandStack()) ? who.getMainHandStack() : ItemStack.EMPTY;

      for (int i = 0; i < who.bag().size(); i++) {
         ItemStack s = who.bag().getStack(i);
         if (годится(s) && ранг(s) > ранг(лучший)) {
            лучший = s;
         }
      }

      return лучший;
   }

   public static int ступеньУ(WalkerEntity who) {
      int с = годится(who.getMainHandStack()) ? ступень(who.getMainHandStack()) : 0;

      for (int i = 0; i < who.bag().size(); i++) {
         ItemStack s = who.bag().getStack(i);
         if (годится(s)) {
            с = Math.max(с, ступень(s));
         }
      }

      return с;
   }

   public static int сколько(int ступень, int выбрано) {
      if (ступень < 4) {
         return ступень >= 2 ? 32 : 16;
      }

      boolean можно = выбрано == 16 || выбрано == 32 || выбрано == 64 || ступень >= 5 && выбрано == 128;
      return можно ? выбрано : 32;
   }
}
