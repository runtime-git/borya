package net.donila.friend.okno;

import io.netty.buffer.Unpooled;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettedContainer;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.light.ChunkLightingView;

public final class МирВокругБори {
   public static final int ВОКРУГ = 2;
   public static final int ВВЕРХ_ВНИЗ = 1;
   static final int ПРЕДЕЛ = 700000;
   static final long ЗАЛИВАТЬ_РАЗ_В = 20L;
   static final Map<Integer, МирВокругБори.Видно> ВИДНО = new HashMap<>();
   static final int ДОЛИТЬ_ДО = 32768;

   private МирВокругБори() {
   }

   public static boolean видноБоре(BoryaEntity боря, double x, double y, double z) {
      МирВокругБори.Видно в = ВИДНО.get(боря.getId());
      return в == null || в.виден(MathHelper.floor(x), MathHelper.floor(y), MathHelper.floor(z), false);
   }

   static boolean открыт(ServerWorld мир, BlockState что, BlockPos где) {
      return что.isAir() || !что.getFluidState().isEmpty() || !что.isOpaqueFullCube(мир, где);
   }

   static МирВокругБори.Видно залить(ServerWorld мир, BoryaEntity боря, int sx, int sy, int sz) {
      int x0 = sx - 2 << 4;
      int y0 = sy - 1 << 4;
      int z0 = sz - 2 << 4;
      МирВокругБори.Видно в = new МирВокругБори.Видно(x0, y0, z0, 80, 48);
      ChunkSection[] секции = new ChunkSection[75];

      for (int dx = 0; dx <= 4; dx++) {
         for (int dz = 0; dz <= 4; dz++) {
            WorldChunk чанк = мир.getChunkManager().getWorldChunk(sx - 2 + dx, sz - 2 + dz);

            for (int dy = 0; dy <= 2; dy++) {
               int y = sy - 1 + dy;
               if (чанк != null && y >= мир.getBottomSectionCoord() && y < мир.getTopSectionCoord()) {
                  секции[(dx * 3 + dy) * 5 + dz] = чанк.getSection(чанк.sectionCoordToIndex(y));
               }
            }
         }
      }

      int[] очередь = new int[в.шир * в.выс * в.шир];
      int голова = 0;
      int хвост = 0;
      Mutable p = new Mutable();

      for (BlockPos с : List.of(боря.getBlockPos(), BlockPos.ofFloored(боря.getEyePos()))) {
         int i = в.где(с.getX(), с.getY(), с.getZ());
         if (i >= 0 && !в.залито.get(i)) {
            в.залито.set(i);
            очередь[хвост++] = i;
         }
      }

      int[][] стороны = new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

      while (голова < хвост) {
         int i = очередь[голова++];
         int dz = i % в.шир;
         int dy = i / в.шир % в.выс;
         int dx = i / (в.шир * в.выс);

         for (int[] ст : стороны) {
            int nx = dx + ст[0];
            int ny = dy + ст[1];
            int nz = dz + ст[2];
            if (nx >= 0 && ny >= 0 && nz >= 0 && nx < в.шир && ny < в.выс && nz < в.шир) {
               int j = (nx * в.выс + ny) * в.шир + nz;
               if (!в.залито.get(j)) {
                  ChunkSection секция = секции[((nx >> 4) * 3 + (ny >> 4)) * 5 + (nz >> 4)];
                  if (секция != null) {
                     BlockState что = секция.getBlockState(nx & 15, ny & 15, nz & 15);
                     if (открыт(мир, что, p.set(x0 + nx, y0 + ny, z0 + nz))) {
                        в.залито.set(j);
                        очередь[хвост++] = j;
                     }
                  }
               }
            }
         }
      }

      return в;
   }

   static boolean долить(ServerWorld мир, МирВокругБори.Видно в, ChunkSectionPos sp) {
      Mutable p = new Mutable();
      Mutable q = new Mutable();
      ArrayDeque<int[]> очередь = new ArrayDeque<>();
      int долито = 0;

      for (int y = 0; y < 16; y++) {
         for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
               int bx = sp.getMinX() + x;
               int by = sp.getMinY() + y;
               int bz = sp.getMinZ() + z;
               int i = в.где(bx, by, bz);
               if (i >= 0 && !в.залито.get(i) && уЗалитого(в, bx, by, bz)) {
                  BlockState что = состояние(мир, q, bx, by, bz);
                  if (что != null && открыт(мир, что, p.set(bx, by, bz))) {
                     в.залито.set(i);
                     очередь.add(new int[]{bx, by, bz});
                     долито++;
                  }
               }
            }
         }
      }

      int[][] стороны = new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

      while (!очередь.isEmpty() && долито < 32768) {
         int[] к = очередь.poll();

         for (int[] ст : стороны) {
            int nx = к[0] + ст[0];
            int ny = к[1] + ст[1];
            int nz = к[2] + ст[2];
            int j = в.где(nx, ny, nz);
            if (j >= 0 && !в.залито.get(j)) {
               BlockState что = состояние(мир, q, nx, ny, nz);
               if (что != null && открыт(мир, что, p.set(nx, ny, nz))) {
                  в.залито.set(j);
                  очередь.add(new int[]{nx, ny, nz});
                  долито++;
               }
            }
         }
      }

      return долито > 0;
   }

   private static boolean уЗалитого(МирВокругБори.Видно в, int x, int y, int z) {
      return в.залит(x + 1, y, z) || в.залит(x - 1, y, z) || в.залит(x, y + 1, z) || в.залит(x, y - 1, z) || в.залит(x, y, z + 1) || в.залит(x, y, z - 1);
   }

   private static BlockState состояние(ServerWorld мир, Mutable q, int x, int y, int z) {
      if (y >= мир.getBottomY() && y < мир.getTopY()) {
         WorldChunk чанк = мир.getChunkManager().getWorldChunk(x >> 4, z >> 4);
         return чанк == null ? null : чанк.getBlockState(q.set(x, y, z));
      } else {
         return null;
      }
   }

   static ChunkSection скрыть(ServerWorld мир, ChunkSection было, ChunkSectionPos sp, МирВокругБори.Видно в) {
      ChunkSection стало = null;
      Mutable p = new Mutable();
      BlockState камень = Blocks.STONE.getDefaultState();
      BlockState сланец = Blocks.DEEPSLATE.getDefaultState();

      for (int y = 0; y < 16; y++) {
         int by = sp.getMinY() + y;
         BlockState вместо = by < 0 ? сланец : камень;

         for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
               BlockState что = было.getBlockState(x, y, z);
               int bx = sp.getMinX() + x;
               int bz = sp.getMinZ() + z;
               if (что != вместо && !в.виден(bx, by, bz, открыт(мир, что, p.set(bx, by, bz)))) {
                  if (стало == null) {
                     стало = new ChunkSection(своя(было.getBlockStateContainer()), было.getBiomeContainer());
                  }

                  стало.setBlockState(x, y, z, вместо, false);
               }
            }
         }
      }

      if (стало == null) {
         return было;
      }

      стало.calculateCounts();
      return стало;
   }

   private static PalettedContainer<BlockState> своя(PalettedContainer<BlockState> было) {
      PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer(было.getPacketSize()));
      было.writePacket(buf);
      PalettedContainer<BlockState> стало = было.slice();
      стало.readPacket(buf);
      return стало;
   }

   public static ОкноБориМир что(МирВокругБори.Послано было, BoryaEntity боря) {
      if (!(боря.getWorld() instanceof ServerWorld мир)) {
         return null;
      } else {
         if (было.боря != боря.getId() || было.мир != мир.getRegistryKey()) {
            было.куски.clear();
            было.боря = боря.getId();
            было.мир = мир.getRegistryKey();
         }

         int sx = ChunkSectionPos.getSectionCoord(боря.getBlockX());
         int sy = ChunkSectionPos.getSectionCoord(боря.getBlockY());
         int sz = ChunkSectionPos.getSectionCoord(боря.getBlockZ());
         long сейчас = мир.getTime();
         long стоит = боря.getBlockPos().asLong();
         boolean залил = было.видно == null || было.видноГде != стоит || сейчас - было.видноВ >= 20L || сейчас < было.видноВ;
         if (залил) {
            было.видно = залить(мир, боря, sx, sy, sz);
            было.видноГде = стоит;
            было.видноВ = сейчас;
            было.видноНомер++;
            ВИДНО.put(боря.getId(), было.видно);
         }

         Map<Long, ОкноБориМир.Кусок> сырые = new HashMap<>();
         boolean долил = false;

         for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
               WorldChunk чанк = мир.getChunkManager().getWorldChunk(sx + dx, sz + dz);
               if (чанк != null) {
                  for (int dy = -1; dy <= 1; dy++) {
                     int y = sy + dy;
                     if (y >= мир.getBottomSectionCoord() && y < мир.getTopSectionCoord()) {
                        long где = ChunkSectionPos.asLong(sx + dx, y, sz + dz);
                        ОкноБориМир.Кусок как = снять(мир, где, чанк.getSection(чанк.sectionCoordToIndex(y)));
                        сырые.put(где, как);
                        МирВокругБори.Снимок прежний = было.снимки.get(где);
                        if (!залил && было.видно != null && прежний != null && прежний.сырой() != отпечаток(как)) {
                           долил |= долить(мир, было.видно, ChunkSectionPos.from(где));
                        }
                     }
                  }
               }
            }
         }

         if (долил) {
            было.видноНомер++;
         }

         Set<Long> нужны = new HashSet<>();
         List<ОкноБориМир.Кусок> куски = new ArrayList<>();
         int размер = 0;

         for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
               WorldChunk чанк = мир.getChunkManager().getWorldChunk(sx + dx, sz + dz);
               if (чанк != null) {
                  for (int dy = -1; dy <= 1; dy++) {
                     int y = sy + dy;
                     if (y >= мир.getBottomSectionCoord() && y < мир.getTopSectionCoord()) {
                        long где = ChunkSectionPos.asLong(sx + dx, y, sz + dz);
                        нужны.add(где);
                        ОкноБориМир.Кусок к = снятьДляОкна(мир, чанк, где, было, сырые.get(где));
                        int отпечаток = отпечаток(к);
                        Integer прежний = было.куски.get(где);
                        if (прежний == null || прежний != отпечаток) {
                           int вес = к.блоки().length + к.небо().length + к.свет().length + 16;
                           if (куски.isEmpty() || размер + вес <= 700000) {
                              куски.add(к);
                              размер += вес;
                              было.куски.put(где, отпечаток);
                           }
                        }
                     }
                  }
               }
            }
         }

         long[] убрать = было.куски.keySet().stream().filter(гдеx -> !нужны.contains(гдеx)).mapToLong(Long::longValue).toArray();

         for (long где : убрать) {
            было.куски.remove(где);
            было.снимки.remove(где);
         }

         return куски.isEmpty() && убрать.length == 0 ? null : new ОкноБориМир(боря.getId(), куски, убрать);
      }
   }

   static ОкноБориМир.Кусок снятьДляОкна(ServerWorld мир, WorldChunk чанк, long где, МирВокругБори.Послано было) {
      return снятьДляОкна(мир, чанк, где, было, null);
   }

   static ОкноБориМир.Кусок снятьДляОкна(ServerWorld мир, WorldChunk чанк, long где, МирВокругБори.Послано было, ОкноБориМир.Кусок уже) {
      ChunkSection секция = чанк.getSection(чанк.sectionCoordToIndex(ChunkSectionPos.unpackY(где)));
      ОкноБориМир.Кусок как = уже != null ? уже : снять(мир, где, секция);
      int сырой = отпечаток(как);
      МирВокругБори.Снимок прежний = было.снимки.get(где);
      if (прежний != null && прежний.сырой() == сырой && прежний.заливка() == было.видноНомер) {
         return прежний.кусок();
      }

      ChunkSection скрытый = было.видно == null ? секция : скрыть(мир, секция, ChunkSectionPos.from(где), было.видно);
      ОкноБориМир.Кусок вОкно = скрытый == секция ? как : снять(мир, где, скрытый);
      было.снимки.put(где, new МирВокругБори.Снимок(сырой, было.видноНомер, вОкно));
      return вОкно;
   }

   public static ОкноБориМир.Кусок снять(ServerWorld мир, WorldChunk чанк, long где) {
      return снять(мир, где, чанк.getSection(чанк.sectionCoordToIndex(ChunkSectionPos.unpackY(где))));
   }

   static ОкноБориМир.Кусок снять(ServerWorld мир, long где, ChunkSection секция) {
      PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer(секция.getPacketSize()));
      секция.toPacket(buf);
      byte[] блоки = new byte[buf.readableBytes()];
      buf.readBytes(блоки);
      ChunkSectionPos sp = ChunkSectionPos.from(где);
      return new ОкноБориМир.Кусок(где, блоки, свет(мир, LightType.SKY, sp), свет(мир, LightType.BLOCK, sp));
   }

   static byte[] свет(ServerWorld мир, LightType слой, ChunkSectionPos sp) {
      ChunkLightingView слушатель = мир.getLightingProvider().get(слой);
      ChunkNibbleArray данные = слушатель.getLightSection(sp);
      byte[] байты;
      if (данные != null) {
         if (данные.isArrayUninitialized()) {
            return new byte[]{(byte)данные.get(0, 0, 0)};
         }

         байты = данные.copy().asByteArray();
      } else {
         if (слой == LightType.BLOCK) {
            return new byte[]{0};
         }

         байты = new byte[2048];
         Mutable p = new Mutable();

         for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
               int v = слушатель.getLightLevel(p.set(sp.getMinX() + x, sp.getMinY(), sp.getMinZ() + z));

               for (int y = 0; y < 16; y++) {
                  положить(байты, x, y, z, v);
               }
            }
         }
      }

      byte первый = байты[0];
      if ((первый & 15) == (первый >> 4 & 15)) {
         for (byte b : байты) {
            if (b != первый) {
               return байты;
            }
         }

         return new byte[]{(byte)(первый & 15)};
      } else {
         return байты;
      }
   }

   static void положить(byte[] байты, int x, int y, int z, int v) {
      int i = y << 8 | z << 4 | x;
      int сдвиг = (i & 1) << 2;
      байты[i >> 1] = (byte)(байты[i >> 1] & ~(15 << сдвиг) | (v & 15) << сдвиг);
   }

   static int отпечаток(ОкноБориМир.Кусок к) {
      return (Arrays.hashCode(к.блоки()) * 31 + Arrays.hashCode(к.небо())) * 31 + Arrays.hashCode(к.свет());
   }

   static final class Видно {
      final int x0;
      final int y0;
      final int z0;
      final int шир;
      final int выс;
      final BitSet залито;

      Видно(int x0, int y0, int z0, int шир, int выс) {
         this.x0 = x0;
         this.y0 = y0;
         this.z0 = z0;
         this.шир = шир;
         this.выс = выс;
         this.залито = new BitSet(шир * выс * шир);
      }

      int где(int x, int y, int z) {
         int dx = x - this.x0;
         int dy = y - this.y0;
         int dz = z - this.z0;
         return dx >= 0 && dy >= 0 && dz >= 0 && dx < this.шир && dy < this.выс && dz < this.шир ? (dx * this.выс + dy) * this.шир + dz : -1;
      }

      boolean залит(int x, int y, int z) {
         int i = this.где(x, y, z);
         return i >= 0 && this.залито.get(i);
      }

      boolean виден(int x, int y, int z, boolean открыт) {
         return this.залит(x, y, z)
            ? true
            : !открыт
               && (
                  this.залит(x + 1, y, z)
                     || this.залит(x - 1, y, z)
                     || this.залит(x, y + 1, z)
                     || this.залит(x, y - 1, z)
                     || this.залит(x, y, z + 1)
                     || this.залит(x, y, z - 1)
               );
      }
   }

   public static final class Послано {
      int боря = -1;
      RegistryKey<World> мир;
      final Map<Long, Integer> куски = new HashMap<>();
      МирВокругБори.Видно видно;
      long видноГде = Long.MIN_VALUE;
      long видноВ = Long.MIN_VALUE;
      int видноНомер;
      final Map<Long, МирВокругБори.Снимок> снимки = new HashMap<>();
   }

   record Снимок(int сырой, int заливка, ОкноБориМир.Кусок кусок) {
   }
}
