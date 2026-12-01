package net.donila.friend.perception;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.World;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.Biome.Precipitation;

public final class Weather {
   public static volatile Precipitation навязано;
   public static final int ДАЛЬ = 32;
   static final int ОСМОТР = 20;
   private Weather.Сводка сейчас = Weather.Сводка.ЯСНО;
   private Weather.Столб вокруг;
   private int доОсмотра;

   public void tick(BoryaEntity who) {
      World мир = who.getWorld();
      BlockPos ноги = who.getBlockPos();
      if (--this.доОсмотра <= 0) {
         this.доОсмотра = 20;
         this.вокруг = ближний(мир, ноги);
      }

      this.сейчас = оценить(мир, ноги, голова(who), this.вокруг);
   }

   public Weather.Сводка сейчас() {
      return this.сейчас;
   }

   public boolean снаружиДождь() {
      Weather.Осадки что = this.сейчас.что();
      Weather.Где где = this.сейчас.где();
      return (что == Weather.Осадки.ДОЖДЬ || что == Weather.Осадки.ГРОЗА) && (где == Weather.Где.НА_НЁМ || где == Weather.Где.УКРЫТ);
   }

   public boolean вУкрытии() {
      return this.снаружиДождь() && this.сейчас.где() == Weather.Где.УКРЫТ;
   }

   public boolean вСухомУДождя() {
      Weather.Осадки что = this.сейчас.что();
      return this.вУкрытии() || (что == Weather.Осадки.ДОЖДЬ || что == Weather.Осадки.ГРОЗА) && this.сейчас.где() == Weather.Где.РЯДОМ;
   }

   public static BlockPos голова(BoryaEntity who) {
      BlockPos ноги = who.getBlockPos();
      return BlockPos.ofFloored(ноги.getX(), who.getBoundingBox().maxY, ноги.getZ());
   }

   public static Weather.Сводка оценить(World мир, BlockPos ноги, BlockPos голова) {
      return оценить(мир, ноги, голова, ближний(мир, ноги));
   }

   private static Weather.Сводка оценить(World мир, BlockPos ноги, BlockPos голова, Weather.Столб вокруг) {
      if (бываетПогода(мир) && мир.isRaining()) {
         Precipitation наНогах = падает(мир, ноги);
         Precipitation наГолове = падает(мир, голова);
         Precipitation наНём = наНогах != Precipitation.RAIN && наГолове != Precipitation.RAIN
            ? (наНогах != Precipitation.NONE ? наНогах : наГолове)
            : Precipitation.RAIN;
         if (наНём != Precipitation.NONE) {
            return new Weather.Сводка(осадки(мир, наНём), Weather.Где.НА_НЁМ, Weather.Крыша.НЕТ, 0.0);
         } else {
            BlockPos верх = мир.getTopPosition(Type.MOTION_BLOCKING, ноги);
            Precipitation тут = верх.getY() > ноги.getY() ? ((Biome)мир.getBiome(верх).value()).getPrecipitation(верх) : Precipitation.NONE;
            double доВерха = верх.getY() - ноги.getY();
            if (тут == Precipitation.NONE || !(доВерха <= 32.0) && вокруг == null) {
               return тут == Precipitation.NONE && вокруг != null
                  ? new Weather.Сводка(осадки(мир, вокруг.осадки()), Weather.Где.РЯДОМ, Weather.Крыша.НЕТ, вокруг.даль())
                  : Weather.Сводка.ЯСНО;
            } else {
               return new Weather.Сводка(осадки(мир, тут), Weather.Где.УКРЫТ, крыша(мир, ноги, голова, верх), доВерха);
            }
         }
      } else {
         return Weather.Сводка.ЯСНО;
      }
   }

   private static boolean бываетПогода(World мир) {
      return мир.getDimension().hasSkyLight() && !мир.getDimension().hasCeiling();
   }

   public static Precipitation падает(World мир, BlockPos где) {
      return мир.isRaining() && мир.isSkyVisible(где) && мир.getTopPosition(Type.MOTION_BLOCKING, где).getY() <= где.getY()
         ? ((Biome)мир.getBiome(где).value()).getPrecipitation(где)
         : Precipitation.NONE;
   }

   private static Weather.Осадки осадки(World мир, Precipitation что) {
      if (что == Precipitation.SNOW) {
         return Weather.Осадки.СНЕГ;
      } else {
         return мир.isThundering() ? Weather.Осадки.ГРОЗА : Weather.Осадки.ДОЖДЬ;
      }
   }

   private static Weather.Крыша крыша(World мир, BlockPos ноги, BlockPos голова, BlockPos верх) {
      Mutable где = new Mutable();

      for (int y = Math.max(ноги.getY() + 1, голова.getY()); y < верх.getY(); y++) {
         BlockState блок = мир.getBlockState(где.set(ноги.getX(), y, ноги.getZ()));
         if (блок.getBlock() instanceof LeavesBlock) {
            return Weather.Крыша.ЛИСТВА;
         }

         if (!блок.getFluidState().isEmpty()) {
            return Weather.Крыша.ВОДА;
         }

         if (блок.blocksMovement()) {
            return Weather.Крыша.КРЫША;
         }
      }

      return Weather.Крыша.КРЫША;
   }

   static Weather.Столб ближний(World мир, BlockPos ноги) {
      if (бываетПогода(мир) && мир.isRaining()) {
         Weather.Столб лучший = null;
         Mutable где = new Mutable();
         Map<Long, Precipitation> кусочки = new HashMap<>();

         for (int dx = -32; dx <= 32; dx++) {
            for (int dz = -32; dz <= 32; dz++) {
               if (dx * dx + dz * dz <= 1024) {
                  int x = ноги.getX() + dx;
                  int z = ноги.getZ() + dz;
                  if (мир.isChunkLoaded(x >> 4, z >> 4)) {
                     int y = мир.getTopY(Type.MOTION_BLOCKING, x, z);
                     int dy = y - ноги.getY();
                     double даль = Math.sqrt(dx * dx + dz * dz + dy * dy);
                     if (!(даль > 32.0) && (лучший == null || !(даль >= лучший.даль()))) {
                        где.set(x, y, z);
                        Precipitation что = кусочки.computeIfAbsent(
                           BlockPos.asLong(x >> 2, y >> 2, z >> 2), к -> ((Biome)мир.getBiomeForNoiseGen(x >> 2, y >> 2, z >> 2).value()).getPrecipitation(где)
                        );
                        if (что != Precipitation.NONE) {
                           лучший = new Weather.Столб(где.toImmutable(), что, даль);
                        }
                     }
                  }
               }
            }
         }

         return лучший;
      } else {
         return null;
      }
   }

   public enum Где {
      НЕТ(""),
      НА_НЁМ("льёт на меня"),
      УКРЫТ("в укрытии"),
      РЯДОМ("рядом");

      public final String слово;

      Где(String слово) {
         this.слово = слово;
      }
   }

   public enum Крыша {
      НЕТ(""),
      КРЫША("крышей"),
      ЛИСТВА("листвой"),
      ВОДА("водой");

      public final String слово;

      Крыша(String слово) {
         this.слово = слово;
      }
   }

   public enum Осадки {
      ЯСНО("ясно"),
      ДОЖДЬ("дождь"),
      ГРОЗА("гроза"),
      СНЕГ("снег");

      public final String слово;

      Осадки(String слово) {
         this.слово = слово;
      }
   }

   public record Сводка(Weather.Осадки что, Weather.Где где, Weather.Крыша чем, double даль) {
      public static final Weather.Сводка ЯСНО = new Weather.Сводка(Weather.Осадки.ЯСНО, Weather.Где.НЕТ, Weather.Крыша.НЕТ, -1.0);

      public String словами() {
         return switch (this.где) {
            case НЕТ -> this.что.слово;
            case НА_НЁМ -> this.что.слово + ", " + this.где.слово;
            case УКРЫТ -> this.что.слово + ", " + this.где.слово + " " + this.чем.слово;
            case РЯДОМ -> String.format(Locale.ROOT, "%s рядом, %.0f бл", this.что.слово, this.даль);
         };
      }

      public boolean тоЖе(Weather.Сводка другая) {
         return this.что == другая.что && this.где == другая.где && this.чем == другая.чем;
      }
   }

   record Столб(BlockPos верх, Precipitation осадки, double даль) {
   }
}
