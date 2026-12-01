package net.donila.friend.home;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.structure.Structure;

public final class Structures {
   public static final String ЧУЖАЯ = "чужая постройка";
   public static final String ПОДЗЕМЕЛЬЕ = "подземелье";
   private static final int РАССАДНИК = 8;
   private static final Map<String, String[]> ТАБЛИЦА = Map.ofEntries(
      Map.entry("village_plains", new String[]{"деревня на равнине", "деревня"}),
      Map.entry("village_desert", new String[]{"деревня в пустыне", "деревня"}),
      Map.entry("village_savanna", new String[]{"деревня в саванне", "деревня"}),
      Map.entry("village_snowy", new String[]{"деревня в снегах", "деревня"}),
      Map.entry("village_taiga", new String[]{"деревня в тайге", "деревня"}),
      Map.entry("pillager_outpost", new String[]{"аванпост разбойников"}),
      Map.entry("mansion", new String[]{"лесной особняк"}),
      Map.entry("jungle_pyramid", new String[]{"храм в джунглях"}),
      Map.entry("desert_pyramid", new String[]{"пирамида в пустыне"}),
      Map.entry("igloo", new String[]{"иглу"}),
      Map.entry("swamp_hut", new String[]{"хижина ведьмы"}),
      Map.entry("shipwreck", new String[]{"затонувший корабль", "корабль"}),
      Map.entry("shipwreck_beached", new String[]{"корабль на берегу", "корабль"}),
      Map.entry("stronghold", new String[]{"крепость"}),
      Map.entry("monument", new String[]{"подводная крепость"}),
      Map.entry("ocean_ruin_cold", new String[]{"подводные руины"}),
      Map.entry("ocean_ruin_warm", new String[]{"подводные руины"}),
      Map.entry("fortress", new String[]{"крепость Нижнего мира"}),
      Map.entry("bastion_remnant", new String[]{"бастион"}),
      Map.entry("end_city", new String[]{"город Края"}),
      Map.entry("ancient_city", new String[]{"древний город"}),
      Map.entry("trail_ruins", new String[]{"руины троп"}),
      Map.entry("trial_chambers", new String[]{"испытательные палаты"}),
      Map.entry("mineshaft", new String[]{"заброшенная шахта"}),
      Map.entry("mineshaft_mesa", new String[]{"заброшенная шахта"}),
      Map.entry("ruined_portal", new String[]{"разрушенный портал"}),
      Map.entry("ruined_portal_desert", new String[]{"разрушенный портал"}),
      Map.entry("ruined_portal_jungle", new String[]{"разрушенный портал"}),
      Map.entry("ruined_portal_swamp", new String[]{"разрушенный портал"}),
      Map.entry("ruined_portal_mountain", new String[]{"разрушенный портал"}),
      Map.entry("ruined_portal_ocean", new String[]{"разрушенный портал"}),
      Map.entry("ruined_portal_nether", new String[]{"разрушенный портал"}),
      Map.entry("nether_fossil", new String[]{"окаменелость"}),
      Map.entry("buried_treasure", new String[]{"клад"})
   );

   private Structures() {
   }

   public static Set<String> имена() {
      return new TreeSet<>(ТАБЛИЦА.keySet());
   }

   public static boolean знаем(Identifier имя) {
      return "minecraft".equals(имя.getNamespace()) && ТАБЛИЦА.containsKey(имя.getPath());
   }

   public static StructureStart поставить(ServerWorld мир, Identifier имя, BlockPos где) {
      Registry<Structure> реестр = мир.getRegistryManager().get(RegistryKeys.STRUCTURE);
      Structure постройка = (Structure)реестр.get(имя);
      if (постройка == null) {
         return null;
      }

      ChunkGenerator генератор = мир.getChunkManager().getChunkGenerator();
      StructureStart начало = постройка.createStructureStart(
         мир.getRegistryManager(),
         генератор,
         генератор.getBiomeSource(),
         мир.getChunkManager().getNoiseConfig(),
         мир.getStructureTemplateManager(),
         мир.getSeed(),
         new ChunkPos(где),
         0,
         мир,
         биом -> true
      );
      if (!начало.hasChildren()) {
         return null;
      }

      BlockBox рамка = начало.getBoundingBox();
      ChunkPos от = new ChunkPos(рамка.getMinX() >> 4, рамка.getMinZ() >> 4);
      ChunkPos до = new ChunkPos(рамка.getMaxX() >> 4, рамка.getMaxZ() >> 4);
      long домашний = начало.getPos().toLong();
      ChunkPos.stream(от, до)
         .forEach(
            кусок -> {
               начало.place(
                  мир,
                  мир.getStructureAccessor(),
                  генератор,
                  мир.getRandom(),
                  new BlockBox(кусок.getStartX(), мир.getBottomY(), кусок.getStartZ(), кусок.getEndX(), мир.getTopY(), кусок.getEndZ()),
                  кусок
               );
               мир.getChunk(кусок.x, кусок.z).addStructureReference(постройка, домашний);
            }
         );
      мир.getChunk(начало.getPos().x, начало.getPos().z).setStructureStart(постройка, начало);
      return начало;
   }

   public static Set<String> метки() {
      Set<String> все = new LinkedHashSet<>();

      for (String[] м : ТАБЛИЦА.values()) {
         for (String одна : м) {
            все.add(одна);
         }
      }

      все.add("чужая постройка");
      все.add("подземелье");
      return все;
   }

   public static boolean естьЧасть(ServerWorld мир, BlockPos где) {
      for (Structure постройка : мир.getStructureAccessor().getStructureReferences(где).keySet()) {
         StructureStart начало = мир.getStructureAccessor().getStructureContaining(где, постройка);
         if (начало != null && начало.hasChildren()) {
            return true;
         }
      }

      return false;
   }

   public static Structures.Постройка какая(ServerWorld мир, BlockPos где) {
      Registry<Structure> реестр = мир.getRegistryManager().get(RegistryKeys.STRUCTURE);

      for (Structure постройка : мир.getStructureAccessor().getStructureReferences(где).keySet()) {
         StructureStart начало = мир.getStructureAccessor().getStructureContaining(где, постройка);
         if (начало != null && начало.hasChildren()) {
            Identifier имя = реестр.getId(постройка);
            String[] м = имя != null && "minecraft".equals(имя.getNamespace()) ? ТАБЛИЦА.get(имя.getPath()) : null;
            String часть = часть(начало, где);
            if (м == null) {
               return new Structures.Постройка("чужая постройка", null, (имя == null ? "?" : имя.toString()) + " " + часть);
            }

            return new Structures.Постройка(м[0], м.length > 1 ? м[1] : null, часть);
         }
      }

      return рассадник(мир, где) ? new Structures.Постройка("подземелье", null, "") : null;
   }

   public static boolean уДеревни(ServerWorld мир, BlockPos где, int блоков) {
      Registry<Structure> реестр = мир.getRegistryManager().get(RegistryKeys.STRUCTURE);
      int cx = где.getX() >> 4;
      int cz = где.getZ() >> 4;
      int вокруг = (блоков >> 4) + 1;
      double предел = (double)блоков * блоков;

      for (int dx = -вокруг; dx <= вокруг; dx++) {
         for (int dz = -вокруг; dz <= вокруг; dz++) {
            if (мир.isChunkLoaded(cx + dx, cz + dz)) {
               for (StructureStart начало : мир.getStructureAccessor()
                  .getStructureStarts(new ChunkPos(cx + dx, cz + dz), постройка -> деревня(реестр, постройка))) {
                  if (начало.hasChildren()) {
                     for (StructurePiece кусок : начало.getChildren()) {
                        BlockBox р = кусок.getBoundingBox();
                        double x = Math.max(Math.max(р.getMinX() - где.getX(), 0), где.getX() - р.getMaxX());
                        double z = Math.max(Math.max(р.getMinZ() - где.getZ(), 0), где.getZ() - р.getMaxZ());
                        if (x * x + z * z < предел) {
                           return true;
                        }
                     }
                  }
               }
            }
         }
      }

      return false;
   }

   private static boolean деревня(Registry<Structure> реестр, Structure постройка) {
      Identifier имя = реестр.getId(постройка);
      String[] м = имя != null && "minecraft".equals(имя.getNamespace()) ? ТАБЛИЦА.get(имя.getPath()) : null;
      if (м == null) {
         return false;
      }

      for (String одна : м) {
         if ("деревня".equals(одна)) {
            return true;
         }
      }

      return false;
   }

   private static String часть(StructureStart начало, BlockPos где) {
      for (StructurePiece кусок : начало.getChildren()) {
         if (кусок.getBoundingBox().contains(где)) {
            if (кусок instanceof PoolStructurePiece из) {
               String s = из.getPoolElement().toString();
               int с = s.indexOf("Left[");
               int по = с < 0 ? -1 : s.indexOf(93, с);
               return с >= 0 && по >= 0 ? s.substring(с + 5, по).replace("minecraft:", "") : s;
            }

            return кусок.getClass().getSimpleName();
         }
      }

      return "";
   }

   private static boolean рассадник(ServerWorld мир, BlockPos где) {
      Mutable p = new Mutable();

      for (int x = -8; x <= 8; x++) {
         for (int y = -8; y <= 8; y++) {
            for (int z = -8; z <= 8; z++) {
               p.set(где.getX() + x, где.getY() + y, где.getZ() + z);
               if (мир.getChunkManager().getWorldChunk(p.getX() >> 4, p.getZ() >> 4) != null && мир.getBlockState(p).isOf(Blocks.SPAWNER)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public record Постройка(String метка, String группа, String часть) {
      public Set<String> метки() {
         Set<String> все = new LinkedHashSet<>();
         все.add(this.метка);
         if (this.группа != null) {
            все.add(this.группа);
         }

         return все;
      }
   }
}
