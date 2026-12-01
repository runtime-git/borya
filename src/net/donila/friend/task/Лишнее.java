package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.block.ChestBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Лишнее {
   public static final int РЯД = 9;
   static final double ЕДЫ_СЕБЕ = 10.0;
   static final int ПРОСТОЕ = 0;
   static final int С_ЗВЕРЯ = 1;
   static final int ЗАПАСНОЕ = 2;
   static final int ПРОЧЕЕ = 3;
   static final int НИКОГДА = -1;

   private Лишнее() {
   }

   public static int[] своё(BoryaEntity who) {
      Inventory мешок = who.bag();
      int[] своё = new int[27];
      List<Integer> еда = new ArrayList<>();

      for (int i = 0; i < 27; i++) {
         ItemStack s = мешок.getStack(i);
         if (!s.isEmpty()) {
            if (твоёИлиНужное(who, s)) {
               своё[i] = s.getCount();
            } else if (Поесть.можноСамому(s)) {
               еда.add(i);
            }
         }
      }

      еда.sort((a, b) -> Double.compare(Food.restores(мешок.getStack(a)), Food.restores(мешок.getStack(b))));
      double набрано = 0.0;

      for (int i : еда) {
         if (набрано >= 10.0) {
            break;
         }

         ItemStack s = мешок.getStack(i);
         double даёт = Math.max(0.1, Food.restores(s));
         int надо = Math.min(s.getCount(), (int)Math.ceil((10.0 - набрано) / даёт));
         своё[i] = надо;
         набрано += надо * даёт;
      }

      return своё;
   }

   static boolean твоёИлиНужное(BoryaEntity who, ItemStack s) {
      if (s.isIn(ItemTags.BEDS)) {
         return true;
      } else if (who.дрова() != null && s.isIn(ItemTags.LOGS)) {
         return true;
      } else {
         return !ДеревянныеВещи.добыча() || !ДеревянныеВещи.своёДерево(s) && !ЖелезныеВещи.своё(who, s)
            ? who.подЗемлёй().естьТвоя() && ПодЗемлёй.рудное(s)
            : true;
      }
   }

   public static int мест(BoryaEntity who) {
      int[] своё = своё(who);
      int n = 0;

      for (int i = 0; i < 27; i++) {
         if (who.bag().getStack(i).getCount() > своё[i]) {
            n++;
         }
      }

      return n;
   }

   public static boolean забит(BoryaEntity who) {
      for (int i = 0; i < 27; i++) {
         if (who.bag().getStack(i).isEmpty()) {
            return false;
         }
      }

      return true;
   }

   static int ступень(ItemStack s) {
      if (s.contains(DataComponentTypes.FOOD) || Ценности.метка(s) != null || s.isIn(ItemTags.BEDS)) {
         return -1;
      } else if (s.isOf(Items.GRAVEL)
         || s.isOf(Items.SAND)
         || s.isOf(Items.RED_SAND)
         || s.isOf(Items.FLINT)
         || s.isIn(ItemTags.SAPLINGS)
         || s.isOf(Items.STICK)
         || s.isIn(ItemTags.VILLAGER_PLANTABLE_SEEDS)
         || s.isOf(Items.WHEAT_SEEDS)
         || МешокБори.блок(s)
         || s.isOf(Items.COBBLED_DEEPSLATE)
         || s.isOf(Items.ANDESITE)
         || s.isOf(Items.DIORITE)
         || s.isOf(Items.GRANITE)
         || s.isOf(Items.TUFF)
         || s.isOf(Items.NETHERRACK)
         || s.isOf(Items.DEAD_BUSH)
         || s.isOf(Items.SHORT_GRASS)
         || s.isOf(Items.FERN)
         || s.isOf(Items.CLAY_BALL)
         || s.isOf(Items.STONE)) {
         return 0;
      } else if (s.isOf(Items.LEATHER) || s.isOf(Items.FEATHER) || s.isIn(ItemTags.WOOL)) {
         return 1;
      } else {
         return !(s.getItem() instanceof ArmorItem) && МешокБори.своя(s) < 0 && !s.isIn(ItemTags.SHOVELS) ? 3 : 2;
      }
   }

   public static ItemStack выкинуть(BoryaEntity who) {
      Inventory мешок = who.bag();
      int[] своё = своё(who);
      int лучшее = -1;
      int ступеньЛучшего = Integer.MAX_VALUE;

      for (int i = 0; i < 27; i++) {
         ItemStack s = мешок.getStack(i);
         if (!s.isEmpty() && своё[i] <= 0) {
            int с = ступень(s);
            if (с != -1 && (с < ступеньЛучшего || с == ступеньЛучшего && s.getCount() < мешок.getStack(лучшее).getCount())) {
               лучшее = i;
               ступеньЛучшего = с;
            }
         }
      }

      if (лучшее < 0) {
         return ItemStack.EMPTY;
      }

      ItemStack что = мешок.getStack(лучшее).copy();
      мешок.setStack(лучшее, ItemStack.EMPTY);
      мешок.markDirty();
      Vec3d взгляд = who.getRotationVector();
      Vec3d вбок = new Vec3d(-взгляд.z, 0.0, взгляд.x);
      Vec3d куда = вбок.lengthSquared() < 1.0E-4 ? who.getPos().add(1.3, 0.0, 0.0) : who.getPos().add(вбок.normalize().multiply(1.3));
      Toss.подНоги(who, что, куда);
      return что;
   }

   public static BlockPos сундук(BoryaEntity who, ServerWorld мир, double даль) {
      HomeMemory.Дом дом = who.дом().дом();
      if (дом != null && !(Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > даль + 24.0)) {
         List<ItemStack> лишнее = лишнее(who);
         if (лишнее.isEmpty()) {
            return null;
         }

         int cx = MathHelper.floor(дом.x());
         int cz = MathHelper.floor(дом.z());
         BlockPos лучший = null;
         double ближе = даль * даль;

         for (BlockPos p : BlockPos.iterate(cx - 24, дом.низ() - 1, cz - 24, cx + 24, дом.верх() + 1, cz + 24)) {
            if (мир.canSetBlock(p) && мир.getBlockState(p).getBlock() instanceof ChestBlock && !Box.trapped(мир, p) && BoryaBed.вДоме(дом, p)) {
               double d = who.squaredDistanceTo(Vec3d.ofCenter(p));
               if (!(d > ближе)) {
                  Inventory ящик = Box.at(мир, p);
                  if (ящик != null && местоЕсть(ящик, лишнее)) {
                     лучший = p.toImmutable();
                     ближе = d;
                  }
               }
            }
         }

         return лучший;
      } else {
         return null;
      }
   }

   static List<ItemStack> лишнее(BoryaEntity who) {
      Inventory мешок = who.bag();
      int[] своё = своё(who);
      List<ItemStack> всё = new ArrayList<>();

      for (int i = 0; i < 27; i++) {
         ItemStack s = мешок.getStack(i);
         if (s.getCount() > своё[i]) {
            всё.add(s.copyWithCount(s.getCount() - своё[i]));
         }
      }

      return всё;
   }

   static boolean местоЕсть(Inventory ящик, List<ItemStack> что) {
      for (int i = 0; i < ящик.size(); i++) {
         ItemStack там = ящик.getStack(i);

         for (ItemStack s : что) {
            if (там.isEmpty() ? ящик.isValid(i, s) : ItemStack.areItemsAndComponentsEqual(там, s) && там.getCount() < там.getMaxCount() && ящик.isValid(i, s)) {
               return true;
            }
         }
      }

      return false;
   }

   public static int положить(BoryaEntity who, Inventory ящик) {
      Inventory мешок = who.bag();
      int[] своё = своё(who);
      int положил = 0;

      for (int i = 0; i < 27; i++) {
         ItemStack s = мешок.getStack(i);
         int лишнего = s.getCount() - своё[i];
         if (лишнего > 0) {
            ItemStack часть = s.copyWithCount(лишнего);
            int легло = лишнего - вЯщик(ящик, часть).getCount();
            if (легло > 0) {
               s.decrement(легло);
               положил += легло;
               if (s.isEmpty()) {
                  мешок.setStack(i, ItemStack.EMPTY);
               }
            }
         }
      }

      мешок.markDirty();
      ящик.markDirty();
      return положил;
   }

   static ItemStack вЯщик(Inventory ящик, ItemStack s) {
      for (int i = 0; i < ящик.size() && !s.isEmpty(); i++) {
         ItemStack там = ящик.getStack(i);
         if (!там.isEmpty() && ItemStack.areItemsAndComponentsEqual(там, s) && там.getCount() < там.getMaxCount() && ящик.isValid(i, s)) {
            int n = Math.min(там.getMaxCount() - там.getCount(), s.getCount());
            там.increment(n);
            s.decrement(n);
         }
      }

      for (int i = 0; i < ящик.size() && !s.isEmpty(); i++) {
         if (ящик.getStack(i).isEmpty() && ящик.isValid(i, s)) {
            int n = Math.min(s.getCount(), Math.min(s.getMaxCount(), ящик.getMaxCountPerStack()));
            ящик.setStack(i, s.copyWithCount(n));
            s.decrement(n);
         }
      }

      return s;
   }

   static boolean цел(ServerWorld мир, BlockPos p) {
      return p != null && мир.canSetBlock(p) && мир.getBlockState(p).getBlock() instanceof ChestBlock;
   }

   static boolean нужнаДелу(BoryaEntity who, ItemEntity e) {
      ItemStack s = e.getStack();
      return s.contains(DataComponentTypes.FOOD) || s.isIn(ItemTags.LOGS) || ПодЗемлёй.рудное(s) || e.getOwner() == who;
   }
}
