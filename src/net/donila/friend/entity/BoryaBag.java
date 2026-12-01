package net.donila.friend.entity;

import com.mojang.datafixers.util.Pair;
import net.donila.friend.McFriend;
import net.donila.friend.okno.ОкноБори;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

public final class BoryaBag extends ScreenHandler {
   public static final ScreenHandlerType<BoryaBag> ТИП = (ScreenHandlerType<BoryaBag>)Registry.register(
      Registries.SCREEN_HANDLER, McFriend.id("borya_bag"), new ScreenHandlerType(BoryaBag::new, FeatureFlags.VANILLA_FEATURES)
   );
   static final int МЕШОК = 27;
   public static final int РУКА = 27;
   public static final int БРОНЯ = 28;
   public static final int ЯЧЕЙКИ = 32;
   public static final int БОРИНЫХ = 42 + МешокБори.ЗАПАСНЫЕ.length;
   public static final int РУКА_X = -30;
   public static final int РУКА_Y = 18;
   public static final int БРОНЯ_Y = 48;
   public static final int РЯДОВ = 5;
   private final Inventory мешок;
   private final BoryaEntity чей;
   private static final Identifier[] СИЛУЭТ_БРОНИ = new Identifier[]{
      PlayerScreenHandler.EMPTY_HELMET_SLOT_TEXTURE,
      PlayerScreenHandler.EMPTY_CHESTPLATE_SLOT_TEXTURE,
      PlayerScreenHandler.EMPTY_LEGGINGS_SLOT_TEXTURE,
      PlayerScreenHandler.EMPTY_BOOTS_SLOT_TEXTURE
   };

   public static void register() {
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(игрок, мир, рука, кто, попал) -> {
         if (кто instanceof BoryaEntity боря && можно(игрок)) {
            if (!мир.isClient) {
               открыть(игрок, боря);
            }

            return ActionResult.SUCCESS;
         } else {
            return ActionResult.PASS;
         }
      });
   }

   public static boolean можно(PlayerEntity игрок) {
      return игрок.isSneaking() && игрок.getAbilities().creativeMode && !игрок.isSpectator();
   }

   public static void открыть(PlayerEntity игрок, BoryaEntity боря) {
      игрок.openHandledScreen(new SimpleNamedScreenHandlerFactory((id, твой, кто) -> new BoryaBag(id, твой, боря), Text.literal("Мешок Бори")));
   }

   public BoryaBag(int id, PlayerInventory твой) {
      this(id, твой, new МешокБори(), new SimpleInventory(1), new ОкноБори.Броня(null), null);
   }

   public BoryaBag(int id, PlayerInventory твой, BoryaEntity боря) {
      this(id, твой, боря.bag(), new BoryaBag.Рука(боря), new ОкноБори.Броня(боря), боря);
   }

   private BoryaBag(int id, PlayerInventory твой, Inventory мешок, Inventory рука, Inventory броня, BoryaEntity боря) {
      super(ТИП, id);
      this.мешок = мешок;
      this.чей = боря;
      мешок.onOpen(твой.player);

      for (int ряд = 0; ряд < 3; ряд++) {
         for (int i = 0; i < 9; i++) {
            this.addSlot(new Slot(мешок, i + ряд * 9, 8 + i * 18, 18 + ряд * 18));
         }
      }

      this.addSlot(new Slot(рука, 0, -30, 18));

      for (int i = 0; i < 4; i++) {
         this.addSlot(new BoryaBag.Своё(броня, i, -30, 48 + i * 18, СИЛУЭТ_БРОНИ[i]));
      }

      for (int i = 0; i < МешокБори.В_ОКНЕ.length; i++) {
         this.addSlot(new BoryaBag.Своё(мешок, МешокБори.В_ОКНЕ[i], 8 + i * 18, 72, МешокБори.контур(МешокБори.В_ОКНЕ[i])));
      }

      this.addSlot(new BoryaBag.Своё(мешок, 35, 8, 90, МешокБори.контур(35)));
      this.addSlot(new BoryaBag.Своё(мешок, 36, 26, 90, МешокБори.контур(36)));

      for (int i = 0; i < МешокБори.ЗАПАСНЫЕ.length; i++) {
         this.addSlot(new BoryaBag.Своё(мешок, МешокБори.ЗАПАСНЫЕ[i], 8 + (2 + i) * 18, 90, МешокБори.контур(МешокБори.ЗАПАСНЫЕ[i])));
      }

      int вниз = 18;

      for (int ряд = 0; ряд < 3; ряд++) {
         for (int i = 0; i < 9; i++) {
            this.addSlot(new Slot(твой, i + ряд * 9 + 9, 8 + i * 18, 103 + вниз + ряд * 18));
         }
      }

      for (int i = 0; i < 9; i++) {
         this.addSlot(new Slot(твой, i, 8 + i * 18, 161 + вниз));
      }
   }

   public ItemStack quickMove(PlayerEntity player, int slot) {
      Slot slotx = (Slot)this.slots.get(slot);
      if (slotx != null && slotx.hasStack()) {
         ItemStack s = slotx.getStack();
         ItemStack было = s.copy();
         if (slot < БОРИНЫХ) {
            if (!this.insertItem(s, БОРИНЫХ, this.slots.size(), true)) {
               return ItemStack.EMPTY;
            }
         } else if (!this.insertItem(s, 0, 27, false)) {
            return ItemStack.EMPTY;
         }

         if (s.isEmpty()) {
            slotx.setStack(ItemStack.EMPTY);
         } else {
            slotx.markDirty();
         }

         return было;
      } else {
         return ItemStack.EMPTY;
      }
   }

   public boolean canUse(PlayerEntity player) {
      return this.чей == null || this.чей.isAlive() && player.squaredDistanceTo(this.чей) <= 64.0 && player.getAbilities().creativeMode;
   }

   public void onClosed(PlayerEntity player) {
      super.onClosed(player);
      this.мешок.onClose(player);
   }

   private static final class Рука implements Inventory {
      private final BoryaEntity боря;

      Рука(BoryaEntity боря) {
         this.боря = боря;
      }

      public int size() {
         return 1;
      }

      public boolean isEmpty() {
         return this.боря.getMainHandStack().isEmpty();
      }

      public ItemStack getStack(int slot) {
         return this.боря.getMainHandStack();
      }

      public ItemStack removeStack(int slot, int amount) {
         ItemStack вРуке = this.боря.getMainHandStack();
         if (!вРуке.isEmpty() && amount > 0) {
            ItemStack взял = вРуке.split(amount);
            if (вРуке.isEmpty()) {
               this.боря.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            }

            return взял;
         } else {
            return ItemStack.EMPTY;
         }
      }

      public ItemStack removeStack(int slot) {
         ItemStack вРуке = this.боря.getMainHandStack();
         this.боря.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
         return вРуке;
      }

      public void setStack(int slot, ItemStack stack) {
         this.боря.setStackInHand(Hand.MAIN_HAND, stack);
         this.боря.setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0F);
      }

      public void markDirty() {
      }

      public boolean canPlayerUse(PlayerEntity player) {
         return true;
      }

      public void clear() {
         this.боря.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
      }
   }

   private static final class Своё extends Slot {
      private final Identifier контур;

      Своё(Inventory ящик, int место, int x, int y, Identifier контур) {
         super(ящик, место, x, y);
         this.контур = контур;
      }

      public boolean canInsert(ItemStack stack) {
         return this.inventory.isValid(this.getIndex(), stack);
      }

      public Pair<Identifier, Identifier> getBackgroundSprite() {
         return this.контур == null ? null : Pair.of(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, this.контур);
      }
   }
}
