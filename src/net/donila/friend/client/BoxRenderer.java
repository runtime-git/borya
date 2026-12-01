package net.donila.friend.client;

import com.mojang.blaze3d.platform.GlStateManager.DstFactor;
import com.mojang.blaze3d.platform.GlStateManager.SrcFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import net.donila.friend.debug.BoxReport;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class BoxRenderer {
   private static final float[] EDGE = new float[]{1.0F, 0.82F, 0.15F};
   private static final float[] FIRST = new float[]{0.35F, 0.85F, 1.0F};
   private static final float[] SECOND = new float[]{1.0F, 0.45F, 0.35F};
   private static final double FAR = 192.0;
   private static BoxReport shown = BoxReport.none();

   private BoxRenderer() {
   }

   public static void accept(BoxReport report) {
      shown = report;
   }

   public static void forget() {
      shown = BoxReport.none();
   }

   public static void render(WorldRenderContext context) {
      BoxReport box = shown;
      if (box.hasA() || box.hasB()) {
         MinecraftClient client = MinecraftClient.getInstance();
         MatrixStack stack = context.matrixStack();
         if (client.world != null && stack != null) {
            Vec3d camera = context.camera().getPos();
            VertexConsumerProvider consumers = context.consumers();
            stack.push();
            stack.translate(-camera.x, -camera.y, -camera.z);
            if (box.hasA() && box.hasB()) {
               Box whole = whole(box.a(), box.b());
               if (whole.getCenter().distanceTo(camera) < 192.0) {
                  DebugRenderer.drawBox(stack, consumers, whole.contract(0.01), EDGE[0], EDGE[1], EDGE[2], 0.06F);
               }
            }

            if (box.hasA()) {
               DebugRenderer.drawBox(stack, consumers, new Box(box.a()).expand(0.01), FIRST[0], FIRST[1], FIRST[2], 0.55F);
            }

            if (box.hasB()) {
               DebugRenderer.drawBox(stack, consumers, new Box(box.b()).expand(0.01), SECOND[0], SECOND[1], SECOND[2], 0.55F);
            }

            lines(stack, box);
            stack.pop();
         }
      }
   }

   private static void lines(MatrixStack stack, BoxReport box) {
      if (box.hasA() && box.hasB()) {
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(SrcFactor.SRC_ALPHA, DstFactor.ONE_MINUS_SRC_ALPHA, SrcFactor.ONE, DstFactor.ZERO);
         RenderSystem.lineWidth(3.0F);
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.disableDepthTest();
         RenderSystem.setShader(GameRenderer::getRenderTypeLinesProgram);
         BufferBuilder buffer = Tessellator.getInstance().begin(DrawMode.LINES, VertexFormats.LINES);
         edges(buffer, stack, whole(box.a(), box.b()));
         BufferRenderer.drawWithGlobalProgram(buffer.end());
         RenderSystem.enableDepthTest();
         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.disableBlend();
      }
   }

   private static Box whole(BlockPos a, BlockPos b) {
      return new Box(
         Math.min(a.getX(), b.getX()),
         Math.min(a.getY(), b.getY()),
         Math.min(a.getZ(), b.getZ()),
         Math.max(a.getX(), b.getX()) + 1.0,
         Math.max(a.getY(), b.getY()) + 1.0,
         Math.max(a.getZ(), b.getZ()) + 1.0
      );
   }

   private static void edges(BufferBuilder buffer, MatrixStack stack, Box b) {
      double[][] corners = new double[][]{{b.minX, b.minZ}, {b.maxX, b.minZ}, {b.maxX, b.maxZ}, {b.minX, b.maxZ}};

      for (int i = 0; i < 4; i++) {
         double[] a = corners[i];
         double[] c = corners[(i + 1) % 4];
         edge(buffer, stack, a[0], b.minY, a[1], c[0], b.minY, c[1]);
         edge(buffer, stack, a[0], b.maxY, a[1], c[0], b.maxY, c[1]);
         edge(buffer, stack, a[0], b.minY, a[1], a[0], b.maxY, a[1]);
      }
   }

   private static void edge(BufferBuilder buffer, MatrixStack stack, double x1, double y1, double z1, double x2, double y2, double z2) {
      double dx = x2 - x1;
      double dy = y2 - y1;
      double dz = z2 - z1;
      double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (!(len < 1.0E-9)) {
         float nx = (float)(dx / len);
         float ny = (float)(dy / len);
         float nz = (float)(dz / len);
         Entry pose = stack.peek();
         buffer.vertex(pose, (float)x1, (float)y1, (float)z1).color(EDGE[0], EDGE[1], EDGE[2], 1.0F).normal(pose, nx, ny, nz);
         buffer.vertex(pose, (float)x2, (float)y2, (float)z2).color(EDGE[0], EDGE[1], EDGE[2], 1.0F).normal(pose, nx, ny, nz);
      }
   }
}
