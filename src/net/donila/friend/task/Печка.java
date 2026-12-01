package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.AbstractFurnaceScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.GameEvent.Emitter;

public final class Печка {
   public static final int ДАЛЬ = 32;
   public static final int БУЛЫЖНИКА = 8;
   static final int ВХОД = 0;
   static final int ТОПЛИВО = 1;
   static final int ВЫХОД = 2;
   static final int УГОЛЬ_ГОРИТ = 1600;
   static final int ДОСКА_ГОРИТ = 300;
   private static final Map<BlockPos, Печка.Сломал> СЛОМАЛ = new HashMap<>();

   private Печка() {
   }

   static AbstractFurnaceBlockEntity тут(ServerWorld мир, BlockPos p) {
      if (p != null && мир.getBlockState(p).isOf(Blocks.FURNACE)) {
         return мир.getBlockEntity(p) instanceof AbstractFurnaceBlockEntity печь ? печь : null;
      } else {
         return null;
      }
   }

   static int руды(AbstractFurnaceBlockEntity печь) {
      ItemStack s = печь.getStack(0);
      return ЖелезныеВещи.сырьё(s) ? s.getCount() : 0;
   }

   static int слитков(AbstractFurnaceBlockEntity печь) {
      ItemStack s = печь.getStack(2);
      return ЖелезныеВещи.слиток(s) ? s.getCount() : 0;
   }

   static int горит(ServerWorld мир, AbstractFurnaceBlockEntity печь) {
      return печь.createNbt(мир.getRegistryManager()).getShort("BurnTime");
   }

   static int огня(ServerWorld мир, AbstractFurnaceBlockEntity печь) {
      ItemStack s = печь.getStack(1);
      return горит(мир, печь) + s.getCount() * AbstractFurnaceBlockEntity.createFuelTimeMap().getOrDefault(s.getItem(), 0);
   }

   static boolean свободна(ServerWorld мир, BlockPos p) {
      AbstractFurnaceBlockEntity печь = тут(мир, p);
      if (печь != null && печь.getStack(0).isEmpty() && печь.getStack(2).isEmpty()) {
         for (Direction d : Direction.values()) {
            if (мир.getBlockState(p.offset(d)).isOf(Blocks.HOPPER)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   static BlockPos свободнаяРядом(ServerWorld мир, BlockPos где, BlockPos кроме) {
      BlockPos лучшая = null;
      double ближе = 1024.0;

      for (int кx = ChunkSectionPos.getSectionCoord(где.getX() - 32); кx <= ChunkSectionPos.getSectionCoord(где.getX() + 32); кx++) {
         for (int кz = ChunkSectionPos.getSectionCoord(где.getZ() - 32); кz <= ChunkSectionPos.getSectionCoord(где.getZ() + 32); кz++) {
            WorldChunk кусок = мир.getChunkManager().getWorldChunk(кx, кz);
            if (кусок != null) {
               ChunkSection[] части = кусок.getSectionArray();

               for (int ч = 0; ч < части.length; ч++) {
                  ChunkSection часть = части[ч];
                  int низЧасти = ChunkSectionPos.getBlockCoord(кусок.getBottomSectionCoord() + ч);
                  if (часть != null && !часть.isEmpty() && Math.abs(низЧасти + 8 - где.getY()) <= 24 && часть.hasAny(s -> s.isOf(Blocks.FURNACE))) {
                     for (int x = 0; x < 16; x++) {
                        for (int y = 0; y < 16; y++) {
                           for (int z = 0; z < 16; z++) {
                              if (часть.getBlockState(x, y, z).isOf(Blocks.FURNACE)) {
                                 BlockPos p = new BlockPos(ChunkSectionPos.getBlockCoord(кx) + x, низЧасти + y, ChunkSectionPos.getBlockCoord(кz) + z);
                                 double д = p.getSquaredDistance(где);
                                 if (д <= ближе && !p.equals(кроме) && свободна(мир, p)) {
                                    ближе = д;
                                    лучшая = p;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return лучшая;
   }

   static BlockPos выбрать(BoryaEntity who, ServerWorld мир, BlockPos уДома) {
      ЗапасЖелеза ж = who.запасЖелеза();
      if (ж.плавит() != null) {
         return тут(мир, ж.плавит()) != null ? ж.плавит() : null;
      }

      BlockPos своя = ж.печка();
      if (своя != null && мир.canSetBlock(своя)) {
         if (тут(мир, своя) == null) {
            ж.печка(null, false);
         } else if (свободна(мир, своя)) {
            return своя;
         }
      }

      return свободнаяРядом(мир, уДома, null);
   }

   static boolean вМешке(BoryaEntity who) {
      return Box.has(who.bag(), s -> s.isOf(Items.FURNACE));
   }

   static boolean сделать(BoryaEntity who, ServerWorld мир) {
      if (!ДеревянныеВещи.вынутьКамень(who, 8)) {
         return false;
      }

      ItemStack остаток = who.stow(new ItemStack(Items.FURNACE));
      if (!остаток.isEmpty()) {
         who.dropStack(остаток);
      }

      McFriend.LOGGER.info("Боря: железо — сделал печку из {} булыжника", 8);
      return true;
   }

   static boolean поставить(BoryaEntity who, ServerWorld мир, BlockPos где) {
      if (ДеревянныеВещи.можноПоставить(мир, who, где) && !Toss.take(who.bag(), new ItemStack(Items.FURNACE), 1).isEmpty()) {
         if (!мир.getBlockState(где).isAir()) {
            мир.breakBlock(где, false, who);
         }

         Direction к = Direction.getFacing(who.getX() - (где.getX() + 0.5), 0.0, who.getZ() - (где.getZ() + 0.5));
         BlockState s = (BlockState)Blocks.FURNACE.getDefaultState().with(AbstractFurnaceBlock.FACING, к.getAxis().isHorizontal() ? к : Direction.NORTH);
         мир.setBlockState(где, s, 3);
         мир.playSound(null, где, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 0.8F);
         мир.emitGameEvent(GameEvent.BLOCK_PLACE, где, Emitter.of(who, s));
         who.swingHand(Hand.MAIN_HAND);
         return true;
      } else {
         return false;
      }
   }

   static boolean забрать(BoryaEntity who, ServerWorld мир, BlockPos где) {
      AbstractFurnaceBlockEntity печь = тут(мир, где);
      if (печь != null && печь.isEmpty()) {
         who.swingHand(Hand.MAIN_HAND);
         мир.breakBlock(где, false, who);
         ItemStack остаток = who.stow(new ItemStack(Items.FURNACE));
         if (!остаток.isEmpty()) {
            who.dropStack(остаток);
         }

         return true;
      } else {
         return false;
      }
   }

   static int положитьРуду(BoryaEntity who, AbstractFurnaceBlockEntity печь, int сколько) {
      ItemStack вход = печь.getStack(0);
      if (!вход.isEmpty() && !ЖелезныеВещи.сырьё(вход)) {
         return 0;
      }

      Inventory мешок = who.bag();
      Item вид = вход.isEmpty() ? чегоБольше(мешок, ЖелезныеВещи::сырьё) : вход.getItem();
      if (вид == null) {
         return 0;
      }

      int место = вход.isEmpty() ? new ItemStack(вид).getMaxCount() : вход.getMaxCount() - вход.getCount();
      ItemStack взял = Toss.take(мешок, new ItemStack(вид), Math.min(сколько, место));
      if (взял.isEmpty()) {
         return 0;
      }

      if (вход.isEmpty()) {
         печь.setStack(0, взял);
      } else {
         вход.increment(взял.getCount());
         печь.markDirty();
      }

      return взял.getCount();
   }

   private static Item чегоБольше(Inventory мешок, Predicate<ItemStack> что) {
      Map<Item, Integer> счёт = new HashMap<>();

      for (int i = 0; i < мешок.size(); i++) {
         ItemStack s = мешок.getStack(i);
         if (!s.isEmpty() && что.test(s)) {
            счёт.merge(s.getItem(), s.getCount(), Integer::sum);
         }
      }

      return счёт.entrySet().stream().max(Entry.comparingByValue()).map(Entry::getKey).orElse(null);
   }

   static boolean топить(BoryaEntity who, ServerWorld мир, AbstractFurnaceBlockEntity печь, int руды) {
      int надо = руды * 200 - огня(мир, печь);
      if (надо <= 0) {
         return true;
      }

      Inventory мешок = who.bag();
      ItemStack топка = печь.getStack(1);
      Item уголь = топка.isEmpty() ? чегоБольше(мешок, ЖелезныеВещи::уголь) : (ЖелезныеВещи.уголь(топка) ? топка.getItem() : null);
      if (уголь != null) {
         надо -= доложить(who, мир, печь, уголь, (надо + 1600 - 1) / 1600) * 1600;
         топка = печь.getStack(1);
      }

      if (надо <= 0) {
         return true;
      }

      if (топка.isEmpty() || ДеревянныеВещи.доска(топка)) {
         int досок = (надо + 300 - 1) / 300;
         ДеревянныеВещи.вДоски(who, мир, досок);
         Item доска = топка.isEmpty() ? чегоБольше(мешок, ДеревянныеВещи::доска) : топка.getItem();
         if (доска != null) {
            надо -= доложить(who, мир, печь, доска, досок) * 300;
         }
      }

      return надо <= 0;
   }

   private static int доложить(BoryaEntity who, ServerWorld мир, AbstractFurnaceBlockEntity печь, Item что, int сколько) {
      ItemStack топка = печь.getStack(1);
      if (!топка.isEmpty() && !топка.isOf(что)) {
         return 0;
      }

      int место = топка.isEmpty() ? new ItemStack(что).getMaxCount() : топка.getMaxCount() - топка.getCount();
      ItemStack взял = Toss.take(who.bag(), new ItemStack(что), Math.min(сколько, место));
      if (взял.isEmpty()) {
         return 0;
      }

      if (топка.isEmpty()) {
         печь.setStack(1, взял);
      } else {
         топка.increment(взял.getCount());
         печь.markDirty();
      }

      who.запасЖелеза().положилТопливо(мир, что);
      McFriend.LOGGER.info("Боря: железо — положил в печку топливо: {} × {}", взял.getCount(), что);
      return взял.getCount();
   }

   static boolean естьЧемТопить(BoryaEntity who) {
      return ЖелезныеВещи.угляУНего(who) > 0 || ДеревянныеВещи.вМешке(who).вДосках() > 0;
   }

   static int взятьСлитки(BoryaEntity who, AbstractFurnaceBlockEntity печь, int сколько) {
      ItemStack выход = печь.getStack(2);
      if (ЖелезныеВещи.слиток(выход) && сколько > 0) {
         int n = Math.min(сколько, выход.getCount());
         ItemStack остаток = who.stow(выход.split(n));
         if (!остаток.isEmpty()) {
            выход.increment(остаток.getCount());
         }

         печь.markDirty();
         return n - остаток.getCount();
      } else {
         return 0;
      }
   }

   static void убратьМоё(ServerWorld мир, BlockPos где, int сколько) {
      AbstractFurnaceBlockEntity печь = тут(мир, где);
      if (печь != null) {
         int осталось = сколько;
         ItemStack выход = печь.getStack(2);
         if (ЖелезныеВещи.слиток(выход)) {
            int n = Math.min(осталось, выход.getCount());
            выход.decrement(n);
            осталось -= n;
         }

         ItemStack вход = печь.getStack(0);
         if (осталось > 0 && ЖелезныеВещи.сырьё(вход)) {
            вход.decrement(Math.min(осталось, вход.getCount()));
         }

         печь.markDirty();
      }
   }

   static ServerPlayerEntity ктоУПечки(ServerWorld мир, BlockPos p) {
      Vec3d центр = Vec3d.ofCenter(p);
      ServerPlayerEntity сМеню = null;
      ServerPlayerEntity ближний = null;
      double ближеМеню = 64.0;
      double ближе = 36.0;

      for (ServerPlayerEntity игрок : мир.getPlayers()) {
         if (!игрок.isSpectator() && игрок.isAlive()) {
            double д = игрок.squaredDistanceTo(центр);
            if (игрок.currentScreenHandler instanceof AbstractFurnaceScreenHandler && д <= ближеМеню) {
               ближеМеню = д;
               сМеню = игрок;
            }

            if (д <= ближе) {
               ближе = д;
               ближний = игрок;
            }
         }
      }

      return сМеню != null ? сМеню : ближний;
   }

   static int отнять(ServerPlayerEntity игрок, ЗапасЖелеза.Что что, Item вещь, int сколько) {
      int осталось = сколько;
      ItemStack вРуке = игрок.currentScreenHandler.getCursorStack();
      if (подходит(вРуке, что, вещь)) {
         int n = Math.min(осталось, вРуке.getCount());
         вРуке.decrement(n);
         осталось -= n;
      }

      Inventory инвентарь = игрок.getInventory();

      for (int круг = 0; круг < 2 && осталось > 0; круг++) {
         for (int i = 0; i < инвентарь.size() && осталось > 0; i++) {
            ItemStack s = инвентарь.getStack(i);
            boolean годится = круг == 0 ? подходит(s, что, вещь) : что != ЗапасЖелеза.Что.ТОПЛИВО && ЖелезныеВещи.железо(s);
            if (!s.isEmpty() && годится) {
               int n = Math.min(осталось, s.getCount());
               s.decrement(n);
               осталось -= n;
            }
         }
      }

      инвентарь.markDirty();
      игрок.currentScreenHandler.sendContentUpdates();
      игрок.playerScreenHandler.sendContentUpdates();
      return сколько - осталось;
   }

   private static boolean подходит(ItemStack s, ЗапасЖелеза.Что что, Item вещь) {
      if (s.isEmpty()) {
         return false;
      }

      return switch (что) {
         case СЛИТКИ -> ЖелезныеВещи.слиток(s);
         case РУДА -> ЖелезныеВещи.сырьё(s);
         case ТОПЛИВО -> s.isOf(вещь);
      };
   }

   public static void сломал(World level, PlayerEntity игрок, BlockPos где, BlockState что) {
      if (level instanceof ServerWorld мир && что.isOf(Blocks.FURNACE)) {
         long сейчас = мир.getTime();
         СЛОМАЛ.values().removeIf(с -> сейчас - с.когда() > 200L || сейчас < с.когда());
         СЛОМАЛ.put(где.toImmutable(), new Печка.Сломал(игрок.getUuid(), сейчас));
      }
   }

   static UUID ктоСломал(ServerWorld мир, BlockPos где) {
      Печка.Сломал с = СЛОМАЛ.remove(где);
      return с != null && мир.getTime() - с.когда() <= 200L && мир.getTime() >= с.когда() ? с.кто() : null;
   }

   private record Сломал(UUID кто, long когда) {
   }
}
