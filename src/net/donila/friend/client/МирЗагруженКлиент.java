package net.donila.friend.client;

import net.donila.friend.entity.МирЗагружен;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class МирЗагруженКлиент {
   private static Object сказано;

   private МирЗагруженКлиент() {
   }

   public static void тик(MinecraftClient игра) {
      if (игра.player == null || игра.world == null) {
         сказано = null;
      } else if (сказано != игра.world && игра.currentScreen == null && ClientPlayNetworking.canSend(МирЗагружен.TYPE)) {
         сказано = игра.world;
         ClientPlayNetworking.send(new МирЗагружен());
      }
   }
}
