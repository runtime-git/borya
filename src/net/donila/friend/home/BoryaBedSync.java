package net.donila.friend.home;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.entity.ModEntities;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class BoryaBedSync {
   private static final int КАЖДЫЕ = 20;
   private static final Map<UUID, long[]> ПОСЛАНО = new HashMap<>();

   private BoryaBedSync() {
   }

   public static void тик(MinecraftServer server) {
      if (server.getTicks() % 20 == 0) {
         for (ServerWorld мир : server.getWorlds()) {
            List<ServerPlayerEntity> игроки = мир.getPlayers();
            if (!игроки.isEmpty()) {
               long[] кровати = кровати(мир);

               for (ServerPlayerEntity игрок : игроки) {
                  if (!Arrays.equals(ПОСЛАНО.get(игрок.getUuid()), кровати) && ServerPlayNetworking.canSend(игрок, BoryaBeds.TYPE)) {
                     ServerPlayNetworking.send(игрок, new BoryaBeds(кровати));
                     ПОСЛАНО.put(игрок.getUuid(), кровати);
                  }
               }
            }
         }
      }
   }

   public static void забыть(ServerPlayerEntity игрок) {
      ПОСЛАНО.remove(игрок.getUuid());
   }

   public static long[] кровати(ServerWorld мир) {
      return мир.getEntitiesByType(ModEntities.BORYA, LivingEntity::isAlive)
         .stream()
         .map(боря -> боря.кровать().где())
         .filter(где -> где != null && мир.canSetBlock(где) && BoryaBed.изголовье(мир, где))
         .mapToLong(BlockPos::asLong)
         .sorted()
         .distinct()
         .toArray();
   }
}
