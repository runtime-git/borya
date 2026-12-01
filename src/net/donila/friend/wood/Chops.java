package net.donila.friend.wood;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents.Load;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper.WrapperLookup;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import net.minecraft.world.PersistentState.Type;

public final class Chops {
   static final int ПОМНИТ = 5;
   public static final long ПЕРЕРЫВ = 600L;
   private static volatile Chops.Помнит сейчас = new Chops.Помнит();

   private Chops() {
   }

   public static void register() {
      ServerWorldEvents.LOAD.register((Load)(сервер, мир) -> {
         if (мир.getRegistryKey() == World.OVERWORLD) {
            сейчас = Chops.Помнит.of(мир);
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)сервер -> сейчас = new Chops.Помнит());
      PlayerBlockBreakEvents.AFTER
         .register(
            (After)(мир, игрок, где, что, блок) -> {
               if (игрок instanceof ServerPlayerEntity кто && мир instanceof ServerWorld сервер && Trees.бревно(что)) {
                  if (листваРядом(сервер, где)) {
                     Chops.Помнит.of(сервер)
                        .рубка(кто.getUuid(), new Chops.Рубка(сервер.getTime(), где.toImmutable(), что.getBlock(), Axes.ступень(кто.getMainHandStack())));
                  }
               }
            }
         );
   }

   static boolean листваРядом(ServerWorld мир, BlockPos где) {
      for (BlockPos p : BlockPos.iterate(где.add(-2, -1, -2), где.add(2, 3, 2))) {
         if (Trees.живаяЛиства(мир.getBlockState(p))) {
            return true;
         }
      }

      return false;
   }

   public static Set<Block> породы(ServerWorld мир, UUID кто) {
      Set<Block> породы = new LinkedHashSet<>(Chops.Помнит.of(мир).породы(кто));
      if (кто != null && мир.getPlayerByUuid(кто) instanceof ServerPlayerEntity игрок) {
         for (ItemStack s : игрок.getInventory().main) {
            if (s.isIn(ItemTags.LOGS) && s.getItem() instanceof BlockItem б) {
               породы.add(б.getBlock());
            }
         }
      }

      return породы;
   }

   public static long серия(UUID кто) {
      return сейчас.серия(кто);
   }

   public static void забыть(UUID кто) {
      сейчас.забыть(кто);
   }

   public static void рубил(ServerPlayerEntity кто, BlockPos где, Block порода, int топор) {
      Chops.Помнит.of(кто.getServerWorld()).рубка(кто.getUuid(), new Chops.Рубка(кто.getServerWorld().getTime(), где.toImmutable(), порода, топор));
   }

   public static Chops.Рубка последняя(UUID кто) {
      return сейчас.последняя(кто);
   }

   public static final class Помнит extends PersistentState {
      static final Type<Chops.Помнит> FACTORY = new Type(Chops.Помнит::new, Chops.Помнит::load, null);
      static final String ИМЯ = "mcfriend_chops";
      private final Map<UUID, Deque<Identifier>> породы = new HashMap<>();
      private final Map<UUID, Deque<Chops.Рубка>> рубки = new HashMap<>();
      private final Map<UUID, Long> серии = new HashMap<>();
      static final String РУБКИ = "рубки";
      static final String СЕРИИ = "серии";

      public static Chops.Помнит of(ServerWorld мир) {
         return (Chops.Помнит)мир.getServer().getOverworld().getPersistentStateManager().getOrCreate(FACTORY, "mcfriend_chops");
      }

      void рубка(UUID кто, Chops.Рубка р) {
         Deque<Chops.Рубка> мои = this.рубки.computeIfAbsent(кто, к -> new ArrayDeque<>());
         if (мои.isEmpty() || р.когда() - мои.peekFirst().когда() > 600L) {
            this.серии.put(кто, р.когда());
         }

         мои.addFirst(р);

         while (мои.size() > 40) {
            мои.removeLast();
         }

         this.срубил(кто, р.порода());
         this.markDirty();
      }

      Chops.Рубка последняя(UUID кто) {
         Deque<Chops.Рубка> мои = this.рубки.get(кто);
         return мои != null && !мои.isEmpty() ? мои.peekFirst() : null;
      }

      long серия(UUID кто) {
         return this.серии.getOrDefault(кто, -1L);
      }

      void забыть(UUID кто) {
         boolean было = this.рубки.remove(кто) != null;
         было |= this.серии.remove(кто) != null;
         if (было) {
            this.markDirty();
         }
      }

      void срубил(UUID кто, Block порода) {
         Identifier имя = Registries.BLOCK.getId(порода);
         Deque<Identifier> мои = this.породы.computeIfAbsent(кто, к -> new ArrayDeque<>());
         if (!имя.equals(мои.peekFirst())) {
            мои.remove(имя);
            мои.addFirst(имя);

            while (мои.size() > 5) {
               мои.removeLast();
            }

            this.markDirty();
         }
      }

      public List<Block> породы(UUID кто) {
         List<Block> всё = new ArrayList<>();

         for (Identifier имя : this.породы.getOrDefault(кто, new ArrayDeque<>())) {
            Registries.BLOCK.getOrEmpty(имя).ifPresent(всё::add);
         }

         return всё;
      }

      public NbtCompound writeNbt(NbtCompound nbt, WrapperLookup registryLookup) {
         for (Entry<UUID, Deque<Identifier>> е : this.породы.entrySet()) {
            NbtList список = new NbtList();

            for (Identifier имя : е.getValue()) {
               список.add(NbtString.of(имя.toString()));
            }

            nbt.put(е.getKey().toString(), список);
         }

         NbtCompound рубки = new NbtCompound();

         for (Entry<UUID, Deque<Chops.Рубка>> е : this.рубки.entrySet()) {
            NbtList список = new NbtList();

            for (Chops.Рубка р : е.getValue()) {
               NbtCompound одна = new NbtCompound();
               одна.putLong("когда", р.когда());
               одна.putLong("где", р.где().asLong());
               одна.putString("порода", Registries.BLOCK.getId(р.порода()).toString());
               одна.putInt("топор", р.топор());
               список.add(одна);
            }

            рубки.put(е.getKey().toString(), список);
         }

         nbt.put("рубки", рубки);
         NbtCompound серии = new NbtCompound();
         this.серии.forEach((кто, с) -> серии.putLong(кто.toString(), с));
         nbt.put("серии", серии);
         return nbt;
      }

      public static Chops.Помнит load(NbtCompound tag, WrapperLookup registries) {
         Chops.Помнит п = new Chops.Помнит();
         NbtCompound рубки = tag.getCompound("рубки");

         for (String кто : рубки.getKeys()) {
            try {
               Deque<Chops.Рубка> мои = new ArrayDeque<>();

               for (NbtElement т : рубки.getList(кто, 10)) {
                  NbtCompound одна = (NbtCompound)т;
                  Identifier имя = Identifier.tryParse(одна.getString("порода"));
                  Block порода = имя == null ? null : (Block)Registries.BLOCK.getOrEmpty(имя).orElse(null);
                  if (порода != null) {
                     мои.addLast(new Chops.Рубка(одна.getLong("когда"), BlockPos.fromLong(одна.getLong("где")), порода, одна.getInt("топор")));
                  }
               }

               п.рубки.put(UUID.fromString(кто), мои);
            } catch (IllegalArgumentException var14) {
            }
         }

         NbtCompound серии = tag.getCompound("серии");

         for (String кто : серии.getKeys()) {
            try {
               п.серии.put(UUID.fromString(кто), серии.getLong(кто));
            } catch (IllegalArgumentException var12) {
            }
         }

         for (String кто : tag.getKeys()) {
            try {
               Deque<Identifier> мои = new ArrayDeque<>();

               for (NbtElement т : tag.getList(кто, 8)) {
                  Identifier имя = Identifier.tryParse(т.asString());
                  if (имя != null) {
                     мои.addLast(имя);
                  }
               }

               п.породы.put(UUID.fromString(кто), мои);
            } catch (IllegalArgumentException var13) {
            }
         }

         return п;
      }
   }

   public record Рубка(long когда, BlockPos где, Block порода, int топор) {
   }
}
