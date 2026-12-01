package net.donila.friend.client;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class КамераПовтора {
   private static boolean вкл;
   private static double даль = 6.0;

   private КамераПовтора() {
   }

   public static void init() {
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(команды, среда) -> команды.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal("камера")
                     .executes(
                        с -> {
                           вкл = !вкл;
                           ((FabricClientCommandSource)с.getSource())
                              .sendFeedback(
                                 Text.literal(
                                    вкл ? "Камера за Ходоком: вкл, " + (int)даль + " бл. Режим наблюдателя: /gamemode spectator" : "Камера за Ходоком: выкл"
                                 )
                              );
                           return 1;
                        }
                     ))
                  .then(ClientCommandManager.argument("даль", DoubleArgumentType.doubleArg(2.0, 40.0)).executes(с -> {
                     даль = DoubleArgumentType.getDouble(с, "даль");
                     вкл = true;
                     ((FabricClientCommandSource)с.getSource()).sendFeedback(Text.literal("Камера за Ходоком: вкл, " + (int)даль + " бл"));
                     return 1;
                  }))
            )
         );
      ClientTickEvents.END_CLIENT_TICK.register(КамераПовтора::тик);
   }

   private static void тик(MinecraftClient mc) {
      if (вкл && mc.player != null && mc.world != null) {
         Entity актёр = null;
         double ближе = Double.MAX_VALUE;

         for (Entity e : mc.world.getEntities()) {
            if (e instanceof WalkerEntity && !(e instanceof BoryaEntity)) {
               double д = e.squaredDistanceTo(mc.player);
               if (д < ближе) {
                  ближе = д;
                  актёр = e;
               }
            }
         }

         if (актёр != null) {
            Vec3d середина = актёр.getPos().add(0.0, актёр.getHeight() * 0.8, 0.0);
            Vec3d глаза = середина.subtract(mc.player.getRotationVector().multiply(даль));
            mc.player.setPosition(глаза.x, глаза.y - mc.player.getStandingEyeHeight(), глаза.z);
            mc.player.setVelocity(Vec3d.ZERO);
         }
      }
   }
}
