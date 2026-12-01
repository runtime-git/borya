package net.donila.friend.debug;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.donila.friend.task.Поесть;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList.Named;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.gen.structure.Structure;

public final class ПроверкаДеревня {
   private static final int X = 4650;
   private static final int Z = -3100;
   private static final int ОТ_СУНДУКА = 13;
   private static final int ДАЛЕКО = 72;
   private static final int ЧИСТИТЬ = 72;
   private static final Map<RegistryKey<World>, ПроверкаДеревня.Деревня> НАЙДЕНО = new HashMap<>();
   private static final List<BlockPos> СТЕКЛО = new ArrayList<>();
   private static BlockPos яма;
   private static BlockPos твойСундук;
   public static final List<Проверка.Пункт> ПУНКТЫ = List.of(
      new Проверка.Пункт(
         "Деревня: с кнопкой ворует",
         "Ты в настоящей деревне, перед тобой дом жителя. «Иди за мной» нажата, Боря голоден, своей еды и зверей рядом нет. В сундуке этого дома хлеб. Стой и смотри.",
         "«Схожу поесть, догоню», идёт в дом к сундуку. У сундука говорит, что от голода ворует еду у жителей, например «прости, житель. я очень голодный, возьму немного еды.». Берёт хлеб, ест, возвращается к тебе: «всё, поел».",
         с -> вДеревне(с, true, 4.0, 4, false, б -> {})
      ),
      new Проверка.Пункт(
         "Деревня: с кнопкой, злой у дома",
         "Ты в деревне, перед тобой дом жителя, в его сундуке хлеб. «Иди за мной» нажата, Боря голоден. У дома в яме сидит кадавр: злой, днём не горит, вылезти не может. Стой и смотри.",
         "В дом за едой не идёт: у дома злой. Просит еду у тебя.",
         с -> вДеревне(с, true, 4.0, 4, false, б -> кадаврВЯме((ServerWorld)б.getWorld(), деревня((ServerWorld)б.getWorld())))
      ),
      new Проверка.Пункт(
         "Деревня: с кнопкой, дождь",
         "Ты в деревне, перед тобой дом жителя, в его сундуке хлеб. «Иди за мной» нажата, Боря голоден. Идёт дождь. Стой и смотри.",
         "В дом за едой не идёт: в дождь злые бродят и днём. В дом жителя за едой не заходит.",
         с -> вДеревне(с, true, 4.0, 4, false, б -> {
            б.getServer().getOverworld().setWeather(0, 24000, true, false);
            ((ServerWorld)б.getWorld()).setRainGradient(1.0F);
            Проверка.погодаТебе(б.getServer(), true);
         })
      ),
      new Проверка.Пункт(
         "Деревня: с кнопкой, до сундука не дойти",
         "Ты в деревне, перед тобой дом жителя, в его сундуке хлеб, но сундук заставлен стеклом. «Иди за мной» нажата, Боря голоден. Стой и смотри.",
         "Идёт к сундуку, дойти не может. Через 15 секунд бросает, возвращается к тебе и просит еду у тебя. К этому сундуку 5 минут больше не идёт.",
         с -> вДеревне(с, true, 4.0, 4, false, б -> заставить((ServerWorld)б.getWorld(), деревня((ServerWorld)б.getWorld()).сундук()))
      ),
      new Проверка.Пункт(
         "Деревня: с кнопкой, злой пришёл в поход",
         "Ты в деревне, перед тобой дом жителя, в его сундуке хлеб. «Иди за мной» нажата, Боря голоден. Когда он пойдёт к дому, рядом с ним появится кадавр. Стой и смотри.",
         "Как только рядом злой, бросает поход за едой и сразу возвращается к тебе: не домой и не в нору. Злого не стало (ушёл или убили), а он всё ещё голоден: снова идёт к сундуку.",
         с -> вДеревне(с, true, 4.0, 4, false, б -> Проверка.ждать(кто -> кто.tasks().now().contains("ворует"), кто -> {
            ServerWorld мир = (ServerWorld)кто.getWorld();
            BlockPos где = суша(мир, кто.getBlockPos(), 8, кто.getBlockY(), 3);
            EntityType.HUSK.spawn(мир, где == null ? кто.getBlockPos().add(8, 0, 0) : где, SpawnReason.COMMAND);
         }))
      ),
      new Проверка.Пункт(
         "Деревня: без кнопки ворует",
         "Ты в деревне, перед тобой дом жителя, в его сундуке хлеб. Кнопка не нажата, Боря голоден, своей еды и зверей рядом нет. Стой и смотри.",
         "Идёт в дом к сундуку и у сундука говорит, что от голода ворует еду у жителей. Берёт хлеб, ест. «Схожу поесть» и «всё, поел» не говорит: кнопки нет.",
         с -> вДеревне(с, false, 4.0, 4, false, б -> {})
      ),
      new Проверка.Пункт(
         "Деревня: совсем голоден, дом далеко",
         "Боря в деревне у дома жителя, совсем голоден, кнопка не нажата. Его дом в 120 блоках, ты в 70 блоках от Бори. Через 5 секунд можешь подойти посмотреть.",
         "Не идёт домой, а сперва ворует еду в доме жителя рядом: у сундука фраза, ест.",
         с -> {
            ПроверкаДеревня.Деревня д = деревня(с.мир);
            BlockPos дом = д == null ? null : домДалеко(с.мир, д);
            if (дом != null) {
               с.домик(дом);
            }

            вДеревне(с, false, 2.5, 4, true, б -> {});
         }
      ),
      new Проверка.Пункт(
         "Деревня: твой сундук",
         "Ты в деревне, «Иди за мной» нажата, Боря голоден. В доме жителя рядом с его сундуком стоит сундук, который поставил ты, в нём хлеб. В сундуке жителя еды нет. Стой и смотри.",
         "Идёт к твоему сундуку, берёт хлеб, ест. Фразы о том, что ворует у жителей, нет: сундук твой.",
         с -> вДеревне(с, true, 4.0, 0, false, б -> твойСундук((ServerWorld)б.getWorld(), деревня((ServerWorld)б.getWorld())))
      ),
      new Проверка.Пункт(
         "Голод: с кнопкой, ждёт ответа на ходу",
         "«Иди за мной» нажата, он голоден, еды нигде нет. Он спросит еду. Не отвечай, а иди от него блоков на 30, потом ещё.",
         "Ждёт ответа и идёт за тобой, а не стоит на месте. Всё время, пока ждёт, над полоской «Боря ждёт ответа: нажми R». Через 10 секунд без ответа: «ну ладно...».",
         с -> ПроверкаГолод.голодный(с, 4.0, б -> б.addCommandTag("голод_без_обхода")).заТобой()
      )
   );

   private ПроверкаДеревня() {
   }

   public static ПроверкаДеревня.Деревня деревня(ServerWorld мир) {
      ПроверкаДеревня.Деревня была = НАЙДЕНО.get(мир.getRegistryKey());
      if (была != null) {
         return была;
      }

      Named<Structure> какие = (Named<Structure>)мир.getRegistryManager().get(RegistryKeys.STRUCTURE).getEntryList(StructureTags.VILLAGE).orElse(null);
      if (какие == null) {
         return null;
      }

      Pair<BlockPos, RegistryEntry<Structure>> нашлось = мир.getChunkManager()
         .getChunkGenerator()
         .locateStructure(мир, какие, new BlockPos(4650, 64, -3100), 100, false);
      if (нашлось == null) {
         McFriend.LOGGER.info("ПРОВЕРКА | деревни у поля голода не нашлось");
         return null;
      }

      BlockPos ц = (BlockPos)нашлось.getFirst();
      BlockPos лучший = null;
      double ближе = Double.MAX_VALUE;

      for (int cx = (ц.getX() >> 4) - 5; cx <= (ц.getX() >> 4) + 5; cx++) {
         for (int cz = (ц.getZ() >> 4) - 5; cz <= (ц.getZ() >> 4) + 5; cz++) {
            for (BlockEntity ящик : мир.getChunk(cx, cz).getBlockEntities().values()) {
               BlockPos p = ящик.getPos();
               if (ящик instanceof ChestBlockEntity && !Box.trapped(мир, p) && !мир.isSkyVisible(p.up()) && вДеревне(мир, p)) {
                  double d = p.getSquaredDistance(ц);
                  if (d < ближе) {
                     лучший = p.toImmutable();
                     ближе = d;
                  }
               }
            }
         }
      }

      if (лучший == null) {
         McFriend.LOGGER.info("ПРОВЕРКА | в деревне у {} нет сундука в доме", ц.toShortString());
         return null;
      } else {
         BlockPos ты = суша(мир, лучший, 13, лучший.getY(), 2);
         if (ты == null) {
            McFriend.LOGGER.info("ПРОВЕРКА | у сундука деревни {} нет места тебе", лучший.toShortString());
            return null;
         } else {
            BlockPos боря = суша(мир, ты, 2, ты.getY(), 1);
            BlockPos далеко = суша(мир, боря == null ? ты : боря, 72, ты.getY(), 12);
            ПроверкаДеревня.Деревня д = new ПроверкаДеревня.Деревня(лучший, ты, смотреть(ты, лучший), боря == null ? ты : боря, далеко);
            НАЙДЕНО.put(мир.getRegistryKey(), д);
            McFriend.LOGGER
               .info(
                  "ПРОВЕРКА | деревня у поля голода: начало {}, сундук {}, ты {}, Боря {}, далеко {}",
                  new Object[]{
                     ц.toShortString(), лучший.toShortString(), ты.toShortString(), д.боря().toShortString(), далеко == null ? "нет" : далеко.toShortString()
                  }
               );
            return д;
         }
      }
   }

   private static boolean вДеревне(ServerWorld мир, BlockPos p) {
      Structures.Постройка чья = Structures.естьЧасть(мир, p) ? Structures.какая(мир, p) : null;
      return чья != null && "деревня".equals(чья.группа());
   }

   private static BlockPos суша(ServerWorld мир, BlockPos от, int радиус, int y, int перепад) {
      for (int i = 0; i < 36; i++) {
         double угол = i * Math.PI / 18.0;
         int x = от.getX() + (int)Math.round(Math.cos(угол) * радиус);
         int z = от.getZ() + (int)Math.round(Math.sin(угол) * радиус);
         мир.getChunk(x >> 4, z >> 4);
         int h = мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z);
         BlockPos ноги = new BlockPos(x, h, z);
         BlockPos под = ноги.down();
         if (Math.abs(h - y) <= перепад
            && мир.getFluidState(под).isEmpty()
            && мир.getFluidState(ноги).isEmpty()
            && мир.getBlockState(под).isSideSolidFullSquare(мир, под, Direction.UP)
            && мир.isSkyVisible(ноги)) {
            return ноги;
         }
      }

      return null;
   }

   private static float смотреть(BlockPos от, BlockPos на) {
      return (float)Math.toDegrees(Math.atan2(-(на.getX() - от.getX()), на.getZ() - от.getZ()));
   }

   private static void убрать(ServerWorld мир) {
      for (BlockPos где : СТЕКЛО) {
         if (мир.getBlockState(где).isOf(Blocks.GLASS)) {
            мир.setBlockState(где, Blocks.AIR.getDefaultState(), 3);
         }
      }

      СТЕКЛО.clear();
      if (яма != null) {
         мир.setBlockState(яма, Blocks.DIRT.getDefaultState(), 3);
         мир.setBlockState(яма.up(), Blocks.GRASS_BLOCK.getDefaultState(), 3);
         яма = null;
      }

      if (твойСундук != null) {
         if (мир.getBlockEntity(твойСундук) instanceof Inventory ящик) {
            ящик.clear();
         }

         мир.setBlockState(твойСундук, Blocks.AIR.getDefaultState(), 3);
         твойСундук = null;
      }
   }

   private static void еда(ServerWorld мир, ПроверкаДеревня.Деревня д, int хлеба) {
      BlockPos с = д.сундук();

      for (int cx = с.getX() - 72 >> 4; cx <= с.getX() + 72 >> 4; cx++) {
         for (int cz = с.getZ() - 72 >> 4; cz <= с.getZ() + 72 >> 4; cz++) {
            WorldChunk кусок = мир.getChunk(cx, cz);

            for (BlockEntity ящикВМире : List.copyOf(кусок.getBlockEntities().values())) {
               if (ящикВМире instanceof ChestBlockEntity) {
                  if (ящикВМире instanceof LootableInventory добыча) {
                     добыча.generateLoot(null);
                  }

                  Inventory ящик = Box.at(мир, ящикВМире.getPos());
                  if (ящик != null) {
                     for (int i = 0; i < ящик.size(); i++) {
                        if (Поесть.можноСамому(ящик.getStack(i))) {
                           ящик.setStack(i, ItemStack.EMPTY);
                        }
                     }
                  }
               }
            }
         }
      }

      Inventory ящик = Box.at(мир, с);
      if (ящик != null && хлеба > 0) {
         for (int i = 0; i < ящик.size(); i++) {
            if (ящик.getStack(i).isEmpty()) {
               ящик.setStack(i, new ItemStack(Items.BREAD, хлеба));
               break;
            }
         }
      }
   }

   private static Проверка.Сцена вДеревне(Проверка.Сцена с, boolean кнопка, double сыт, int хлеба, boolean тыДалеко, Consumer<BoryaEntity> ещё) {
      ПроверкаДеревня.Деревня д = деревня(с.мир);
      if (д != null && (!тыДалеко || д.далеко() != null)) {
         убрать(с.мир);
         еда(с.мир, д, хлеба);
         BlockPos ты = тыДалеко ? д.далеко() : д.ты();
         с.наМесте(ты, тыДалеко ? смотреть(ты, д.сундук()) : д.смотреть());
         if (кнопка) {
            с.заТобой();
         }

         BlockPos боря = тыДалеко ? д.ты() : д.боря();
         return с.потом(б -> б.requestTeleport(боря.getX() + 0.5, боря.getY(), боря.getZ() + 0.5)).через(1, б -> {
            б.addCommandTag("голод_без_жребия");
            б.addCommandTag("голод_без_обхода");
            ПроверкаГолод.безЗверей(б);
            ПроверкаГолод.сытость(б, сыт);
            ещё.accept(б);
         });
      } else {
         с.ты.sendMessage(Text.literal("Деревни у поля проверки не нашлось, сцену не поставить."), false);
         return с;
      }
   }

   private static void кадаврВЯме(ServerWorld мир, ПроверкаДеревня.Деревня д) {
      int dx = Integer.signum(д.сундук().getX() - д.ты().getX());
      int dz = Integer.signum(д.сундук().getZ() - д.ты().getZ());
      BlockPos где = суша(мир, д.сундук().add(dx * 6, 0, dz * 6), 0, д.сундук().getY(), 3);
      if (где == null) {
         где = суша(мир, д.сундук(), 6, д.сундук().getY(), 3);
      }

      if (где != null) {
         BlockPos низ = где.down(2);
         мир.setBlockState(где.down(), Blocks.AIR.getDefaultState(), 3);
         мир.setBlockState(низ, Blocks.AIR.getDefaultState(), 3);
         яма = низ;
         EntityType.HUSK.spawn(мир, низ, SpawnReason.COMMAND);
      }
   }

   private static void заставить(ServerWorld мир, BlockPos сундук) {
      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            for (int dy = 0; dy <= 1; dy++) {
               BlockPos где = сундук.add(dx, dy, dz);
               if ((dx != 0 || dz != 0 || dy != 0) && мир.getBlockState(где).isAir()) {
                  мир.setBlockState(где, Blocks.GLASS.getDefaultState(), 3);
                  СТЕКЛО.add(где.toImmutable());
               }
            }
         }
      }
   }

   private static void твойСундук(ServerWorld мир, ПроверкаДеревня.Деревня д) {
      for (Direction сторона : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
         BlockPos где = д.сундук().offset(сторона, 2);
         if (мир.getBlockState(где).isAir()
            && мир.getBlockState(где.down()).isSideSolidFullSquare(мир, где.down(), Direction.UP)
            && !мир.isSkyVisible(где.up())) {
            Placed.ставитНачал();

            try {
               мир.setBlockState(где, Blocks.CHEST.getDefaultState(), 3);
            } finally {
               Placed.ставитКончил();
            }

            твойСундук = где.toImmutable();
            Inventory ящик = Box.at(мир, где);
            if (ящик != null) {
               ящик.setStack(0, new ItemStack(Items.BREAD, 4));
            }

            return;
         }
      }

      McFriend.LOGGER.info("ПРОВЕРКА | у сундука деревни {} негде поставить твой сундук", д.сундук().toShortString());
   }

   private static BlockPos домДалеко(ServerWorld мир, ПроверкаДеревня.Деревня д) {
      BlockPos где = суша(мир, д.сундук(), 120, д.сундук().getY(), 16);
      return где == null ? null : где;
   }

   public record Деревня(BlockPos сундук, BlockPos ты, float смотреть, BlockPos боря, BlockPos далеко) {
   }
}
