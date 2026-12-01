package net.donila.friend.entity;

import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.item.Чары;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.Снаряжение;
import net.donila.friend.wood.Axes;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;

public final class МешокБори extends SimpleInventory {
   public static final int ОБЫЧНЫХ = 27;
   public static final int КИРКА = 27;
   public static final int ТОПОР = 28;
   public static final int ЛОПАТА = 29;
   public static final int МОТЫГА = 30;
   public static final int МЕЧ = 31;
   public static final int ЛУК = 32;
   public static final int СТРЕЛЫ = 33;
   public static final int ЩИТ = 34;
   public static final int БЛОКИ_1 = 35;
   public static final int БЛОКИ_2 = 36;
   public static final int ЗАПАС_КИРКА = 37;
   public static final int ЗАПАС_ТОПОР = 38;
   public static final int ЗАПАС_ЛОПАТА = 39;
   public static final int ЗАПАС_МОТЫГА = 40;
   public static final int ЗАПАС_МЕЧ = 41;
   public static final int ЗАПАС_ЛУК = 42;
   public static final int ЗАПАС_ЩИТ = 43;
   public static final int ВСЕГО = 44;
   public static final int[] В_ОКНЕ = new int[]{27, 28, 29, 30, 31, 32, 33, 34};
   public static final int[] БЛОКИ = new int[]{35, 36};
   private static final int[] ОДНОЙ_ВЕЩИ = new int[]{27, 28, 29, 30, 31, 32, 34};
   public static final int[] ЗАПАСНЫЕ = new int[]{37, 38, 39, 40, 41, 42, 43};
   private static final int[] ОБЫЧНЫЕ = new int[27];

   public static int запасная(int ячейка) {
      for (int к = 0; к < ОДНОЙ_ВЕЩИ.length; к++) {
         if (ОДНОЙ_ВЕЩИ[к] == ячейка) {
            return ЗАПАСНЫЕ[к];
         }
      }

      return -1;
   }

   public static int главная(int место) {
      for (int к = 0; к < ЗАПАСНЫЕ.length; к++) {
         if (ЗАПАСНЫЕ[к] == место) {
            return ОДНОЙ_ВЕЩИ[к];
         }
      }

      return -1;
   }

   public МешокБори() {
      super(44);
   }

   public static Identifier контур(int место) {
      if (главная(место) >= 0) {
         return контур(главная(место));
      }

      return switch (место) {
         case 27 -> Identifier.ofVanilla("item/empty_slot_pickaxe");
         case 28 -> Identifier.ofVanilla("item/empty_slot_axe");
         case 29 -> Identifier.ofVanilla("item/empty_slot_shovel");
         case 30 -> Identifier.ofVanilla("item/empty_slot_hoe");
         case 31 -> Identifier.ofVanilla("item/empty_slot_sword");
         case 32 -> McFriend.id("item/empty_slot_bow");
         case 33 -> McFriend.id("item/empty_slot_arrows");
         case 34 -> Identifier.ofVanilla("item/empty_armor_slot_shield");
         case 35, 36 -> McFriend.id("item/empty_slot_blocks");
         default -> null;
      };
   }

   public static int своя(ItemStack s) {
      if (s.isEmpty()) {
         return -1;
      } else if (s.isIn(ItemTags.PICKAXES)) {
         return 27;
      } else if (s.isIn(ItemTags.AXES)) {
         return 28;
      } else if (s.isIn(ItemTags.SHOVELS)) {
         return лопатаНеПоСилам(s) ? -1 : 29;
      } else if (s.isIn(ItemTags.HOES)) {
         return 30;
      } else if (s.isIn(ItemTags.SWORDS)) {
         return 31;
      } else if (s.isOf(Items.BOW)) {
         return 32;
      } else if (s.isIn(ItemTags.ARROWS)) {
         return 33;
      } else if (s.isOf(Items.SHIELD)) {
         return 34;
      } else {
         return блок(s) ? 35 : -1;
      }
   }

   public static boolean блок(ItemStack s) {
      return s.isOf(Items.COBBLESTONE) || s.isOf(Items.DIRT);
   }

   public static boolean лопатаНеПоСилам(ItemStack s) {
      return s.isIn(ItemTags.SHOVELS) && !поСилам(s);
   }

   public static boolean поСилам(ItemStack s) {
      if (s.isIn(ItemTags.AXES) || s.isIn(ItemTags.SHOVELS) || s.isIn(ItemTags.HOES)) {
         return ступень(s) <= OpenSkills.инструменты();
      } else {
         return s.isIn(ItemTags.PICKAXES) ? ступень(s) <= Кирка.ступеньКирки() : true;
      }
   }

   public static int весИнструмента(ItemStack s) {
      if (s.isIn(ItemTags.SHOVELS)) {
         int с = ступень(s);
         return (с > 0 && с <= OpenSkills.инструменты() ? 10000 : 1000) + ранг(s, 29);
      } else {
         int ячейка = своя(s);
         return ячейка != 27 && ячейка != 28 && ячейка != 30 ? 0 : вес(ячейка, s);
      }
   }

   private static int[] места(int своя) {
      if (своя == 35) {
         return БЛОКИ;
      }

      int запас = запасная(своя);
      return запас >= 0 ? new int[]{своя, запас} : new int[]{своя};
   }

   public static boolean годится(int место, ItemStack s) {
      if (место >= 27 && !s.isEmpty()) {
         int чья = своя(s);
         if (место != 35 && место != 36) {
            int род = главная(место);
            return чья == (род >= 0 ? род : место);
         } else {
            return чья == 35;
         }
      } else {
         return true;
      }
   }

   public boolean isValid(int slot, ItemStack stack) {
      return годится(slot, stack);
   }

   public void setStack(int slot, ItemStack stack) {
      if (slot >= 0 && slot < 44 && !годится(slot, stack)) {
         this.getHeldStacks().set(slot, ItemStack.EMPTY);
         ItemStack некуда = this.разложить(stack);
         if (!некуда.isEmpty()) {
            this.getHeldStacks().set(slot, некуда);
         }

         this.markDirty();
      } else {
         super.setStack(slot, stack);
      }
   }

   public ItemStack addStack(ItemStack stack) {
      if (stack.isEmpty()) {
         return ItemStack.EMPTY;
      }

      ItemStack остаток = this.разложить(stack.copy());
      this.markDirty();
      return остаток;
   }

   public boolean canInsert(ItemStack stack) {
      for (int i = 0; i < 44; i++) {
         ItemStack там = this.getStack(i);
         if (там.isEmpty() ? годится(i, stack) : ItemStack.areItemsAndComponentsEqual(там, stack) && там.getCount() < там.getMaxCount()) {
            return true;
         }
      }

      return false;
   }

   private ItemStack разложить(ItemStack s) {
      int чья = своя(s);
      if (чья >= 0) {
         s = this.в(места(чья), s);
      }

      return s.isEmpty() ? ItemStack.EMPTY : this.в(ОБЫЧНЫЕ, s);
   }

   private ItemStack в(int[] места, ItemStack s) {
      for (int i : места) {
         if (s.isEmpty()) {
            return ItemStack.EMPTY;
         }

         ItemStack там = (ItemStack)this.getHeldStacks().get(i);
         if (!там.isEmpty() && ItemStack.areItemsAndComponentsEqual(там, s)) {
            int влезет = Math.min(там.getMaxCount(), this.getMaxCountPerStack()) - там.getCount();
            if (влезет > 0) {
               int n = Math.min(влезет, s.getCount());
               там.increment(n);
               s.decrement(n);
            }
         }
      }

      for (int i : места) {
         if (s.isEmpty()) {
            return ItemStack.EMPTY;
         }

         if (((ItemStack)this.getHeldStacks().get(i)).isEmpty()) {
            int max = Math.min(s.getMaxCount(), this.getMaxCountPerStack());
            if (s.getCount() <= max) {
               this.getHeldStacks().set(i, s);
               return ItemStack.EMPTY;
            }

            this.getHeldStacks().set(i, s.split(max));
         }
      }

      return s.isEmpty() ? ItemStack.EMPTY : s;
   }

   public boolean прибрать() {
      return this.прибрать(Set.of());
   }

   public boolean прибрать(Set<Integer> вРуках) {
      boolean было = false;

      for (int i = 27; i < 44; i++) {
         ItemStack s = (ItemStack)this.getHeldStacks().get(i);
         if (!s.isEmpty() && !годится(i, s)) {
            this.getHeldStacks().set(i, ItemStack.EMPTY);
            ItemStack некуда = this.в(ОБЫЧНЫЕ, s);
            if (!некуда.isEmpty()) {
               this.getHeldStacks().set(i, некуда);
            }

            было = true;
         }
      }

      for (int к = 0; к < ОДНОЙ_ВЕЩИ.length; к++) {
         int ячейка = ОДНОЙ_ВЕЩИ[к];
         int запас = ЗАПАСНЫЕ[к];
         if (вРуках.contains(ячейка)) {
            ItemStack там = (ItemStack)this.getHeldStacks().get(ячейка);
            if (!там.isEmpty()) {
               this.getHeldStacks().set(ячейка, ItemStack.EMPTY);
               ItemStack некуда = ((ItemStack)this.getHeldStacks().get(запас)).isEmpty() ? this.в(new int[]{запас}, там) : там;
               if (!некуда.isEmpty()) {
                  некуда = this.в(ОБЫЧНЫЕ, некуда);
               }

               if (некуда.isEmpty()) {
                  было = true;
               } else {
                  this.getHeldStacks().set(ячейка, некуда);
               }
            }

            было |= this.лучшееВ(запас, ячейка, ОБЫЧНЫЕ);
         } else {
            было |= this.лучшееВ(ячейка, ячейка, new int[]{запас});
            было |= this.лучшееВ(ячейка, ячейка, ОБЫЧНЫЕ);
            было |= this.лучшееВ(запас, ячейка, ОБЫЧНЫЕ);
         }
      }

      for (int i = 0; i < 27; i++) {
         ItemStack s = (ItemStack)this.getHeldStacks().get(i);
         if (своя(s) == 33) {
            int было_ = s.getCount();
            ItemStack ост = this.в(new int[]{33}, s);
            this.getHeldStacks().set(i, ост);
            было |= ост.getCount() != было_ || ост.isEmpty();
         }
      }

      было |= this.добратьБлоки();
      if (было) {
         this.markDirty();
      }

      return было;
   }

   private boolean лучшееВ(int куда, int род, int[] откуда) {
      int лучшее = -1;
      int лучшийВес = вес(род, (ItemStack)this.getHeldStacks().get(куда));

      for (int i : откуда) {
         if (i != куда) {
            ItemStack s = (ItemStack)this.getHeldStacks().get(i);
            if (своя(s) == род) {
               int в = вес(род, s);
               if (в > лучшийВес) {
                  лучшее = i;
                  лучшийВес = в;
               }
            }
         }
      }

      if (лучшее < 0) {
         return false;
      }

      ItemStack было = (ItemStack)this.getHeldStacks().get(куда);
      this.getHeldStacks().set(куда, (ItemStack)this.getHeldStacks().get(лучшее));
      this.getHeldStacks().set(лучшее, было);
      return true;
   }

   public boolean дополнитьБлоки() {
      if (((ItemStack)this.getHeldStacks().get(35)).isEmpty() && ((ItemStack)this.getHeldStacks().get(36)).isEmpty()) {
         boolean переложил = false;

         for (int i = 0; i < 27; i++) {
            ItemStack s = (ItemStack)this.getHeldStacks().get(i);
            if (блок(s)) {
               int было = s.getCount();
               ItemStack ост = this.в(БЛОКИ, s);
               this.getHeldStacks().set(i, ост);
               переложил |= ост.isEmpty() || ост.getCount() != было;
            }
         }

         if (переложил) {
            this.markDirty();
         }

         return переложил;
      } else {
         return false;
      }
   }

   public boolean добратьБлоки() {
      boolean переложил = false;

      for (Item что : new Item[]{Items.DIRT, Items.COBBLESTONE}) {
         for (int я : БЛОКИ) {
            if (((ItemStack)this.getHeldStacks().get(я)).isEmpty()) {
               for (int i = 0; i < 27; i++) {
                  ItemStack s = (ItemStack)this.getHeldStacks().get(i);
                  if (s.isOf(что)) {
                     this.getHeldStacks().set(я, s);
                     this.getHeldStacks().set(i, ItemStack.EMPTY);
                     переложил = true;
                     break;
                  }
               }
            }
         }
      }

      for (int я : БЛОКИ) {
         ItemStack там = (ItemStack)this.getHeldStacks().get(я);
         if (блок(там)) {
            for (int i = 0; i < 27 && там.getCount() < там.getMaxCount(); i++) {
               ItemStack s = (ItemStack)this.getHeldStacks().get(i);
               if (!s.isEmpty() && ItemStack.areItemsAndComponentsEqual(там, s)) {
                  int n = Math.min(там.getMaxCount() - там.getCount(), s.getCount());
                  там.increment(n);
                  s.decrement(n);
                  if (s.isEmpty()) {
                     this.getHeldStacks().set(i, ItemStack.EMPTY);
                  }

                  переложил = true;
               }
            }
         }
      }

      if (переложил) {
         this.markDirty();
      }

      return переложил;
   }

   public int блоковВЯчейке() {
      int n = 0;

      for (int я : БЛОКИ) {
         ItemStack s = (ItemStack)this.getHeldStacks().get(я);
         if (блок(s)) {
            n += s.getCount();
         }
      }

      return n;
   }

   public int блоковВМешке() {
      int n = 0;

      for (int i = 0; i < 27; i++) {
         ItemStack s = (ItemStack)this.getHeldStacks().get(i);
         if (блок(s)) {
            n += s.getCount();
         }
      }

      return n;
   }

   static int вес(int ячейка, ItemStack s) {
      if (s.isEmpty() || своя(s) != ячейка) {
         return 0;
      }

      if (ячейка == 31) {
         int с = Снаряжение.ступеньМеча(s);
         boolean умеет = с > 0 && (Снаряжение.умеетНаСтенде >= с || OpenSkills.открыт("fight", "м" + с));
         return (умеет ? 1000 : 100) + Math.round(Снаряжение.силаМеча(s) * 10.0F);
      }

      if (ячейка == 32) {
         return 100 + Чары.уровень(s, Enchantments.POWER);
      }

      if (ячейка == 34) {
         return 100 + Math.max(0, s.getMaxDamage() - s.getDamage()) / 1000;
      }

      int с = ступень(s);
      if (ячейка == 27) {
         if (Кирка.какВИгре()) {
            if (!поСилам(s)) {
               return 10 + с;
            }

            if (КиркаХозяйки.она(s)) {
               return 100000;
            }
         }

         return с < 3 ? 100 + с : 1000 + быстрота(s, Blocks.STONE.getDefaultState());
      } else {
         boolean умеет = с > 0 && с <= OpenSkills.инструменты();
         if (ячейка == 28) {
            return (умеет ? 10000 : 1000) + Axes.ранг(s);
         } else {
            return ячейка != 29 && ячейка != 30 ? (умеет ? 100 : 10) + с : (умеет ? 10000 : 1000) + ранг(s, ячейка);
         }
      }
   }

   static int ранг(ItemStack s, int ячейка) {
      BlockState по = (ячейка == 29 ? Blocks.DIRT : Blocks.HAY_BLOCK).getDefaultState();
      boolean золотая = s.getItem() instanceof ToolItem t && t.getMaterial() == ToolMaterials.GOLD;
      return (золотая ? 1 : 500) + быстрота(s, по);
   }

   static int быстрота(ItemStack s, BlockState по) {
      double скорость = s.getMiningSpeedMultiplier(по);
      if (скорость > 1.0) {
         скорость += Чары.эффективность(s);
      }

      return (int)Math.min(499L, Math.round(скорость * 10.0));
   }

   static int ступень(ItemStack s) {
      if (s.getItem() instanceof ToolItem t) {
         if (t.getMaterial() == ToolMaterials.WOOD) {
            return 1;
         } else if (t.getMaterial() == ToolMaterials.STONE || t.getMaterial() == ToolMaterials.GOLD) {
            return 2;
         } else if (t.getMaterial() == ToolMaterials.IRON) {
            return 3;
         } else {
            return t.getMaterial() == ToolMaterials.DIAMOND ? 4 : 5;
         }
      } else {
         return 0;
      }
   }

   static {
      int i = 0;

      while (i < 27) {
         ОБЫЧНЫЕ[i] = i++;
      }
   }
}
