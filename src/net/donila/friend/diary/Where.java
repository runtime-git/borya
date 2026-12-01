package net.donila.friend.diary;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.structure.Structure;

public final class Where {
   static final int ПОД_ЗЕМЛЁЙ = 4;
   static final int ПЕЩЕРА = 150;
   static final int УЩЕЛЬЕ = 8;
   static final int ВОЗДУХ_ДАЛЬ = 8;
   static final int ВОЗДУХА_НЕ_БОЛЬШЕ = 2000;
   static final int ЯМА_ВЫШЕ = 2;
   static final int ЯМА_ДАЛЬ = 3;
   static final int ЯМА_СТОРОН = 7;
   static final int ВОДА_ДАЛЬ = 4;
   static final int ОТКРЫТАЯ_ДАЛЬ = 8;
   static final int ОТКРЫТАЯ_ВНИЗ = 20;
   static final int ЛУЖА = 12;
   static final int ПРУД = 250;
   static final int ВОДЫ_НЕ_БОЛЬШЕ = 400;
   static final int ШАХТА_ГЛУБЖЕ = 5;
   static final int ШАХТА_КРЫША = 3;
   private static final Map<ServerWorld, EnumMap<Type, Long2IntOpenHashMap>> РЕЛЬЕФ = new WeakHashMap<>();
   static final int КРЫША_ДАЛЬ = 64;

   private Where() {
   }

   public static String словами(ServerWorld мир, BlockPos ноги) {
      return разобрать(мир, ноги).словами();
   }

   public static Where.Место разобрать(ServerWorld мир, BlockPos ноги) {
      int крыша = крыша(мир, ноги);
      int рельеф = рельеф(мир, ноги.getX(), ноги.getZ(), Type.WORLD_SURFACE_WG);
      int ниже = рельеф - ноги.getY();
      RegistryEntry<Biome> биом = мир.getBiome(ноги);
      String имяБиома = биом.getKey().map(к -> к.getValue().getPath()).orElse("?");
      String вВоде = вВоде(мир, ноги);
      if (постройка(мир, ноги, StructureTags.MINESHAFT)) {
         return new Where.Место(вВоде.isEmpty() ? "в заброшенной шахте" : вВоде + ", в заброшенной шахте", имяБиома, крыша, ниже, 0, 0, 0);
      }

      if (крыша > 0) {
         if (ниже < 4) {
            List<String> части = new ArrayList<>();
            части.add("под крышей");
            if (!вВоде.isEmpty()) {
               части.add(вВоде);
            }

            сверху(мир, ноги, биом, части, !вВоде.isEmpty());
            return new Where.Место(String.join(", ", части), имяБиома, крыша, ниже, 0, 0, 0);
         } else {
            int воздуха = залить(
               мир,
               ноги,
               2000,
               клетка -> Math.abs(клетка.getX() - ноги.getX()) <= 8
                  && Math.abs(клетка.getY() - ноги.getY()) <= 8
                  && Math.abs(клетка.getZ() - ноги.getZ()) <= 8
                  && мир.getBlockState(клетка).isAir()
            );
            String подЗемлёй = !подземный(биом) && воздуха < 150 ? "под землёй" : "в пещере";
            return new Where.Место(вВоде.isEmpty() ? подЗемлёй : вВоде + ", " + подЗемлёй, имяБиома, крыша, ниже, воздуха, 0, 0);
         }
      } else {
         List<String> части = new ArrayList<>();
         if (!вВоде.isEmpty()) {
            части.add(вВоде);
            сверху(мир, ноги, биом, части, true);
            return new Where.Место(String.join(", ", части), имяБиома, крыша, ниже, 0, 0, 0);
         }

         int яма = яма(мир, ноги);
         if (яма >= 7) {
            части.add("в яме");
         } else if (ниже >= 8) {
            части.add("в ущелье");
         }

         int воды = сверху(мир, ноги, биом, части, false);
         return new Where.Место(String.join(", ", части), имяБиома, крыша, ниже, 0, воды, яма);
      }
   }

   private static String вВоде(ServerWorld мир, BlockPos ноги) {
      if (!мир.getFluidState(ноги).isIn(FluidTags.WATER)) {
         return "";
      }

      int воды = залить(мир, ноги, 400, гдеx -> мир.getFluidState(гдеx).isIn(FluidTags.WATER));
      RegistryEntry<Biome> чья = мир.getBiome(ноги);
      String где = воды < 12
         ? "в луже"
         : (
            воды < 250
               ? "в пруду"
               : (
                  !чья.isIn(BiomeTags.IS_OCEAN) && !чья.isIn(BiomeTags.IS_BEACH) && !чья.matchesKey(BiomeKeys.STONY_SHORE)
                     ? (чья.isIn(BiomeTags.IS_RIVER) ? "в реке" : "в озере")
                     : "в море"
               )
         );
      return мир.getFluidState(ноги.up()).isIn(FluidTags.WATER) ? "под водой, " + где : где;
   }

   private static int сверху(ServerWorld мир, BlockPos ноги, RegistryEntry<Biome> биом, List<String> части, boolean вВоде) {
      if (постройка(мир, ноги, StructureTags.VILLAGE)) {
         части.add("в деревне");
      }

      String край = край(биом);
      if (!край.isEmpty() && (!вВоде || !водный(биом))) {
         части.add(край);
      }

      if (!вВоде && !водный(биом)) {
         BlockPos вода = вода(мир, ноги);
         if (вода == null) {
            return 0;
         }

         int воды = залить(мир, вода, 400, где -> мир.getFluidState(где).isIn(FluidTags.WATER));
         if (воды < 12) {
            части.add("у лужи");
         } else if (воды < 250) {
            части.add("у пруда");
         } else {
            RegistryEntry<Biome> чья = мир.getBiome(вода);
            части.add(!чья.isIn(BiomeTags.IS_OCEAN) && !чья.isIn(BiomeTags.IS_BEACH) ? (чья.isIn(BiomeTags.IS_RIVER) ? "у реки" : "у озера") : "у моря");
         }

         return воды;
      } else {
         return 0;
      }
   }

   static String край(RegistryEntry<Biome> биом) {
      if (биом.isIn(BiomeTags.IS_RIVER)) {
         return "у реки";
      } else if (биом.isIn(BiomeTags.IS_BEACH) || биом.matchesKey(BiomeKeys.STONY_SHORE)) {
         return "на берегу";
      } else if (биом.isIn(BiomeTags.IS_OCEAN)) {
         return "у моря";
      } else if (биом.matchesKey(BiomeKeys.SWAMP) || биом.matchesKey(BiomeKeys.MANGROVE_SWAMP)) {
         return "на болоте";
      } else if (подземный(биом)) {
         return "в пещере";
      } else if (биом.matchesKey(BiomeKeys.MUSHROOM_FIELDS)) {
         return "на грибном острове";
      } else if (биом.matchesKey(BiomeKeys.DESERT)) {
         return "в пустыне";
      } else if (биом.isIn(BiomeTags.IS_BADLANDS)) {
         return "в пустоши";
      } else if (биом.isIn(BiomeTags.IS_JUNGLE)) {
         return "в джунглях";
      } else if (биом.isIn(BiomeTags.IS_SAVANNA)) {
         return "в саванне";
      } else if (биом.matchesKey(BiomeKeys.CHERRY_GROVE)) {
         return "в вишнёвой роще";
      } else if (биом.matchesKey(BiomeKeys.MEADOW)) {
         return "на лугу";
      } else if (биом.isIn(BiomeTags.IS_MOUNTAIN)) {
         return "в горах";
      } else if (биом.isIn(BiomeTags.IS_TAIGA)) {
         return "в тайге";
      } else if (биом.isIn(BiomeTags.IS_FOREST)) {
         return "в лесу";
      } else if (биом.isIn(BiomeTags.IS_HILL)) {
         return "на холмах";
      } else if (биом.matchesKey(BiomeKeys.SNOWY_PLAINS) || биом.matchesKey(BiomeKeys.ICE_SPIKES)) {
         return "на снежной равнине";
      } else {
         return !биом.matchesKey(BiomeKeys.PLAINS) && !биом.matchesKey(BiomeKeys.SUNFLOWER_PLAINS) ? "" : "в поле";
      }
   }

   private static boolean водный(RegistryEntry<Biome> биом) {
      return биом.isIn(BiomeTags.IS_RIVER) || биом.isIn(BiomeTags.IS_BEACH) || биом.matchesKey(BiomeKeys.STONY_SHORE) || биом.isIn(BiomeTags.IS_OCEAN);
   }

   private static boolean подземный(RegistryEntry<Biome> биом) {
      return биом.matchesKey(BiomeKeys.DRIPSTONE_CAVES) || биом.matchesKey(BiomeKeys.LUSH_CAVES) || биом.matchesKey(BiomeKeys.DEEP_DARK);
   }

   private static boolean постройка(ServerWorld мир, BlockPos ноги, TagKey<Structure> род) {
      return мир.getStructureAccessor().getStructureContaining(ноги, род).hasChildren();
   }

   public static boolean вШахте(ServerWorld мир, BlockPos ноги) {
      return подЗемлёй(мир, ноги) || мир.getDimension().hasSkyLight() && постройка(мир, ноги, StructureTags.MINESHAFT);
   }

   public static boolean подЗемлёй(ServerWorld мир, BlockPos ноги) {
      if (!мир.getDimension().hasSkyLight()) {
         return false;
      }

      int ниже = нижеРельефа(мир, ноги);
      return ниже >= 8 || ниже >= 5 && крыша(мир, ноги) >= 3;
   }

   public static int нижеРельефа(ServerWorld мир, BlockPos ноги) {
      return рельеф(мир, ноги.getX(), ноги.getZ(), Type.OCEAN_FLOOR_WG) - ноги.getY();
   }

   public static synchronized int рельеф(ServerWorld мир, int x, int z, Type тип) {
      Long2IntOpenHashMap карта = РЕЛЬЕФ.computeIfAbsent(мир, м -> new EnumMap<>(Type.class)).computeIfAbsent(тип, т -> {
         Long2IntOpenHashMap к = new Long2IntOpenHashMap();
         к.defaultReturnValue(Integer.MIN_VALUE);
         return к;
      });
      long клетка = (long)x << 32 | z & 4294967295L;
      int y = карта.get(клетка);
      if (y == Integer.MIN_VALUE) {
         y = мир.getChunkManager().getChunkGenerator().getHeight(x, z, тип, мир, мир.getChunkManager().getNoiseConfig());
         карта.put(клетка, y);
      }

      return y;
   }

   public static boolean подКрышей(ServerWorld мир, BlockPos ноги) {
      return крыша(мир, ноги) > 0;
   }

   private static int крыша(ServerWorld мир, BlockPos ноги) {
      int верх = Math.min(мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, ноги.getX(), ноги.getZ()), ноги.getY() + 2 + 64);
      int твёрдых = 0;
      Mutable клетка = new Mutable();

      for (int y = ноги.getY() + 2; y < верх; y++) {
         BlockState блок = мир.getBlockState(клетка.set(ноги.getX(), y, ноги.getZ()));
         if (блок.blocksMovement() && !(блок.getBlock() instanceof LeavesBlock)) {
            твёрдых++;
         }
      }

      return твёрдых;
   }

   private static int яма(ServerWorld мир, BlockPos ноги) {
      int выше = 0;

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            if (dx != 0 || dz != 0) {
               int x = ноги.getX() + dx * 3;
               int z = ноги.getZ() + dz * 3;
               if (мир.isChunkLoaded(new BlockPos(x, ноги.getY(), z))) {
                  boolean стоит = мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z) >= ноги.getY() + 2;
                  boolean рельеф = рельеф(мир, x, z, Type.WORLD_SURFACE_WG) >= ноги.getY() + 2;
                  if (стоит && рельеф) {
                     выше++;
                  }
               }
            }
         }
      }

      return выше;
   }

   private static BlockPos вода(ServerWorld мир, BlockPos ноги) {
      for (BlockPos клетка : BlockPos.iterateOutwards(ноги, 4, 2, 4)) {
         if (мир.isChunkLoaded(клетка) && мир.getFluidState(клетка).isIn(FluidTags.WATER)) {
            return клетка.toImmutable();
         }
      }

      return открытаяВода(мир, ноги);
   }

   private static BlockPos открытаяВода(ServerWorld мир, BlockPos ноги) {
      BlockPos ближняя = null;
      double ближе = Double.MAX_VALUE;

      for (int dx = -8; dx <= 8; dx++) {
         for (int dz = -8; dz <= 8; dz++) {
            if (dx * dx + dz * dz <= 64) {
               int x = ноги.getX() + dx;
               int z = ноги.getZ() + dz;
               if (мир.isChunkLoaded(new BlockPos(x, ноги.getY(), z))) {
                  BlockPos верх = new BlockPos(x, мир.getTopY(Type.WORLD_SURFACE, x, z) - 1, z);
                  if (верх.getY() >= ноги.getY() - 20 && верх.getY() <= ноги.getY() + 2 && мир.getFluidState(верх).isIn(FluidTags.WATER)) {
                     double даль = верх.getSquaredDistance(ноги);
                     if (даль < ближе) {
                        ближняя = верх;
                        ближе = даль;
                     }
                  }
               }
            }
         }
      }

      return ближняя;
   }

   private static int залить(ServerWorld мир, BlockPos начало, int предел, Predicate<BlockPos> годится) {
      Set<BlockPos> было = new HashSet<>();
      ArrayDeque<BlockPos> очередь = new ArrayDeque<>();
      очередь.add(начало);
      было.add(начало);
      int сколько = 0;

      while (!очередь.isEmpty() && сколько < предел) {
         BlockPos клетка = очередь.poll();
         if (мир.isChunkLoaded(клетка) && годится.test(клетка)) {
            сколько++;

            for (Direction куда : Direction.values()) {
               BlockPos рядом = клетка.offset(куда);
               if (было.add(рядом)) {
                  очередь.add(рядом);
               }
            }
         }
      }

      return сколько;
   }

   public record Место(String словами, String биом, int крыша, int ниже, int воздуха, int воды, int яма) {
   }
}
