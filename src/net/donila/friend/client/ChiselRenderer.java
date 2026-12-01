package net.donila.friend.client;

import net.donila.friend.move.Breaking;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction.Axis;

@Environment(EnvType.CLIENT)
public final class ChiselRenderer {
   private static boolean showing;

   private ChiselRenderer() {
   }

   public static void showing(boolean on) {
      showing = on;
   }

   public static void render(WorldRenderContext context) {
      if (showing) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.world != null
            && client.player != null
            && client.crosshairTarget instanceof BlockHitResult hit
            && client.crosshairTarget.getType() == Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            BlockState state = client.world.getBlockState(pos);
            if (!state.isAir()) {
               double ticks = Breaking.ticks(client.world, pos, state, client.player);
               String line = ticks >= 1000000.0 ? "не сломать" : String.format("%.1f тика · %.2f сек", ticks, ticks / 20.0);
               double top = state.getOutlineShape(client.world, pos).isEmpty() ? 1.0 : state.getOutlineShape(client.world, pos).getMax(Axis.Y);
               DebugRenderer.drawString(
                  context.matrixStack(), context.consumers(), line, pos.getX() + 0.5, pos.getY() + top + 0.55, pos.getZ() + 0.5, -1, 0.012F
               );
            }
         }
      }
   }
}
