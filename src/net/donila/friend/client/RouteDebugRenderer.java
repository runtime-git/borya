package net.donila.friend.client;

import com.mojang.blaze3d.platform.GlStateManager.DstFactor;
import com.mojang.blaze3d.platform.GlStateManager.SrcFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Terrain;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class RouteDebugRenderer {
   private static final RenderLayer LINES = RenderLayer.getDebugLineStrip(3.0);
   private static final Map<Long, RouteReport> ROUTES = new HashMap<>();
   private static int mode;
   private static final float[] HUMAN = new float[]{0.75F, 0.45F, 1.0F};
   private static final float[] START = new float[]{1.0F, 1.0F, 1.0F};
   private static final float[] WALK_THROUGH = new float[]{1.0F, 1.0F, 1.0F};
   private static final float[] DIGGING = new float[]{0.62F, 0.42F, 0.22F};

   private static long key(RouteReport report) {
      return (long)report.entityId() << 8 | report.channel() & 0xFF;
   }

   private RouteDebugRenderer() {
   }

   public static int cycle() {
      mode = (mode + 1) % 3;
      return mode;
   }

   public static void accept(RouteReport report) {
      if (report.steps().isEmpty()) {
         ROUTES.remove(key(report));
      } else {
         ROUTES.put(key(report), report);
         clock(report);
      }
   }

   private static void clock(RouteReport report) {
      if (mode != 0 && report.cells() > 0) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.player != null) {
            double perCell = report.millis() * 1000.0 / report.cells();
            client.player
               .sendMessage(
                  Text.literal(
                     String.format(
                        "%s  %.1f мс · %d клеток · %.0f мкс/клетка", report.channel() == 1 ? "Указка:" : "Ходок:", report.millis(), report.cells(), perCell
                     )
                  ),
                  true
               );
         }
      }
   }

   public static void forget() {
      ROUTES.clear();
   }

   public static void render(WorldRenderContext context) {
      if (mode != 0 && !ROUTES.isEmpty()) {
         MinecraftClient client = MinecraftClient.getInstance();
         MatrixStack stack = context.matrixStack();
         if (client.world != null && stack != null) {
            Vec3d camera = context.camera().getPos();
            VertexConsumerProvider consumers = context.consumers();

            for (Entry<Long, RouteReport> entry : ROUTES.entrySet()) {
               Entity author = client.world.getEntityById((int)(entry.getKey() >> 8));
               if (author != null) {
                  RouteReport report = entry.getValue();
                  boolean owned = report.step() >= 0;
                  boolean human = report.channel() == 2;
                  stack.push();
                  if (report.goal() != null) {
                     DebugRenderer.drawString(stack, consumers, "ЦЕЛЬ", report.goal().getX() + 0.5, report.goal().getY() + 1.2, report.goal().getZ() + 0.5, -1);
                  }

                  if (mode == 2) {
                     List<BlockPos> steps = report.steps();

                     for (int i = 0; i < steps.size(); i++) {
                        BlockPos pos = steps.get(i);
                        DebugRenderer.drawString(stack, consumers, String.valueOf(i), pos.getX() + 0.5, floor(pos) + 0.35, pos.getZ() + 0.5, -1);
                     }
                  }

                  stack.pop();
                  stack.push();
                  stack.translate(-camera.x, -camera.y, -camera.z);
                  BlockPos first = report.steps().isEmpty() ? null : report.steps().get(0);
                  Vec3d from = !owned && first != null
                     ? new Vec3d(first.getX() + 0.5, first.getY() + 0.2, first.getZ() + 0.5)
                     : author.getPos().add(0.0, 0.5, 0.0);
                  draw(stack, consumers, report, from, human, owned);
                  stack.pop();
               }
            }
         }
      }
   }

   private static void draw(MatrixStack stack, VertexConsumerProvider consumers, RouteReport report, Vec3d from, boolean human, boolean owned) {
      List<BlockPos> steps = report.steps();
      List<RouteDebugRenderer.Ghost> ghosts = new ArrayList<>();
      List<Vec3d[]> threads = new ArrayList<>();
      List<BlockPos> cells = new ArrayList<>(3);
      List<Vec3d> line = new ArrayList<>(steps.size() + 1);
      line.add(from);

      for (BlockPos pos : steps) {
         line.add(new Vec3d(pos.getX() + 0.5, floor(pos) + 0.2, pos.getZ() + 0.5));
      }

      strip(stack, consumers, line);

      for (int i = 0; i < steps.size(); i++) {
         boolean passed = i <= report.step();
         float[] rgb = human ? HUMAN : (i == 0 ? START : colorOf(kindAt(report, i - 1)));
         BlockPos pos = steps.get(i);
         Box shape = human ? new Box(pos).contract(0.25) : (owned ? tile(pos) : footing(pos));
         DebugRenderer.drawBox(stack, consumers, shape, rgb[0], rgb[1], rgb[2], human ? 0.55F : (passed ? 0.15F : 0.55F));
         if (!human && i > 0) {
            BlockPos was = steps.get(i - 1);
            cells.clear();
            Moves.broken(MinecraftClient.getInstance().world, was, pos, height(), width(), Move.Kind.values()[kindAt(report, i - 1)], cells);
            if (!cells.isEmpty()) {
               for (BlockPos cell : cells) {
                  ghosts.add(new RouteDebugRenderer.Ghost(new Box(cell).expand(0.006), DIGGING));
               }

               ghosts.add(
                  new RouteDebugRenderer.Ghost(
                     new Box(pos.getX() + 0.18, pos.getY() + 0.03, pos.getZ() + 0.18, pos.getX() + 0.82, pos.getY() + 0.09, pos.getZ() + 0.82), WALK_THROUGH
                  )
               );
               threads.add(
                  new Vec3d[]{
                     new Vec3d(was.getX() + 0.5, floor(was) + 0.06, was.getZ() + 0.5), new Vec3d(pos.getX() + 0.5, pos.getY() + 0.06, pos.getZ() + 0.5)
                  }
               );
            }
         }
      }

      if (report.goal() != null) {
         DebugRenderer.drawBox(stack, consumers, new Box(report.goal()).contract(0.2), 1.0F, 1.0F, 1.0F, 0.35F);
      }

      if (consumers instanceof Immediate source) {
         source.draw();
      }

      outline(stack, ghosts, threads);
   }

   private static int kindAt(RouteReport report, int index) {
      return index >= 0 && index < report.kinds().size() ? report.kinds().get(index) : 0;
   }

   private static double floor(BlockPos pos) {
      MinecraftClient client = MinecraftClient.getInstance();
      return client.world == null ? pos.getY() : Terrain.footHeight(client.world, pos);
   }

   private static Box tile(BlockPos pos) {
      double y = floor(pos);
      return new Box(pos.getX() + 0.2, y + 0.02, pos.getZ() + 0.2, pos.getX() + 0.8, y + 0.12, pos.getZ() + 0.8);
   }

   private static Box footing(BlockPos pos) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world == null) {
         return tile(pos);
      }

      double y = floor(pos);
      double east = Terrain.footingReach(client.world, pos, 1.0, 0.0);
      double west = Terrain.footingReach(client.world, pos, -1.0, 0.0);
      double south = Terrain.footingReach(client.world, pos, 0.0, 1.0);
      double north = Terrain.footingReach(client.world, pos, 0.0, -1.0);
      return new Box(pos.getX() + 0.5 - west, y + 0.02, pos.getZ() + 0.5 - north, pos.getX() + 0.5 + east, y + 0.14, pos.getZ() + 0.5 + south);
   }

   private static float[] colorOf(int kind) {
      return switch (kind) {
         case 0 -> new float[]{0.25F, 1.0F, 0.35F};
         case 1 -> new float[]{0.3F, 0.8F, 1.0F};
         case 2 -> new float[]{1.0F, 0.9F, 0.2F};
         case 3 -> new float[]{1.0F, 0.55F, 0.15F};
         case 4 -> new float[]{1.0F, 0.2F, 0.5F};
         default -> new float[]{0.62F, 0.42F, 0.22F};
      };
   }

   private static double height() {
      return ModEntities.WALKER.getDimensions().height();
   }

   private static double width() {
      return ModEntities.WALKER.getDimensions().width();
   }

   private static void outline(MatrixStack stack, List<RouteDebugRenderer.Ghost> ghosts, List<Vec3d[]> threads) {
      if (!ghosts.isEmpty() || !threads.isEmpty()) {
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(SrcFactor.SRC_ALPHA, DstFactor.ONE_MINUS_SRC_ALPHA, SrcFactor.ONE, DstFactor.ZERO);
         RenderSystem.lineWidth(3.0F);
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.disableDepthTest();
         RenderSystem.setShader(GameRenderer::getRenderTypeLinesProgram);
         BufferBuilder buffer = Tessellator.getInstance().begin(DrawMode.LINES, VertexFormats.LINES);

         for (RouteDebugRenderer.Ghost ghost : ghosts) {
            edges(buffer, stack, ghost.box(), ghost.rgb());
         }

         for (Vec3d[] thread : threads) {
            edge(buffer, stack, thread[0].x, thread[0].y, thread[0].z, thread[1].x, thread[1].y, thread[1].z, WALK_THROUGH);
         }

         BufferRenderer.drawWithGlobalProgram(buffer.end());
         RenderSystem.enableDepthTest();
         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.disableBlend();
      }
   }

   private static void edges(BufferBuilder buffer, MatrixStack stack, Box b, float[] rgb) {
      double[][] corners = new double[][]{{b.minX, b.minZ}, {b.maxX, b.minZ}, {b.maxX, b.maxZ}, {b.minX, b.maxZ}};

      for (int i = 0; i < 4; i++) {
         double[] a = corners[i];
         double[] c = corners[(i + 1) % 4];
         edge(buffer, stack, a[0], b.minY, a[1], c[0], b.minY, c[1], rgb);
         edge(buffer, stack, a[0], b.maxY, a[1], c[0], b.maxY, c[1], rgb);
         edge(buffer, stack, a[0], b.minY, a[1], a[0], b.maxY, a[1], rgb);
      }
   }

   private static void edge(BufferBuilder buffer, MatrixStack stack, double x1, double y1, double z1, double x2, double y2, double z2, float[] rgb) {
      double dx = x2 - x1;
      double dy = y2 - y1;
      double dz = z2 - z1;
      double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (!(len < 1.0E-9)) {
         float nx = (float)(dx / len);
         float ny = (float)(dy / len);
         float nz = (float)(dz / len);
         net.minecraft.client.util.math.MatrixStack.Entry pose = stack.peek();
         buffer.vertex(pose, (float)x1, (float)y1, (float)z1).color(rgb[0], rgb[1], rgb[2], 1.0F).normal(pose, nx, ny, nz);
         buffer.vertex(pose, (float)x2, (float)y2, (float)z2).color(rgb[0], rgb[1], rgb[2], 1.0F).normal(pose, nx, ny, nz);
      }
   }

   private static void strip(MatrixStack stack, VertexConsumerProvider consumers, List<Vec3d> points) {
      strip(stack, consumers, points, null);
   }

   private static void strip(MatrixStack stack, VertexConsumerProvider consumers, List<Vec3d> points, float[] rgb) {
      if (points.size() >= 2) {
         VertexConsumer lines = consumers.getBuffer(LINES);
         net.minecraft.client.util.math.MatrixStack.Entry pose = stack.peek();

         for (int i = 0; i < points.size(); i++) {
            Vec3d point = points.get(i);
            Vec3d next = points.get(Math.min(i + 1, points.size() - 1));
            Vec3d normal = next.subtract(point);
            normal = normal.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 1.0, 0.0) : normal.normalize();
            lines.vertex(pose, (float)point.x, (float)point.y, (float)point.z)
               .color(rgb == null ? 1.0F : rgb[0], rgb == null ? 1.0F : rgb[1], rgb == null ? 1.0F : rgb[2], 0.9F)
               .normal(pose, (float)normal.x, (float)normal.y, (float)normal.z);
         }

         if (consumers instanceof Immediate source) {
            source.draw(LINES);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private record Ghost(Box box, float[] rgb) {
   }
}
