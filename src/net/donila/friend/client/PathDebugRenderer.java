package net.donila.friend.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.donila.friend.debug.PathReport;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class PathDebugRenderer {
   private static final RenderLayer LINES = RenderLayer.getDebugLineStrip(2.5);
   private static final Map<Integer, PathReport> REPORTS = new HashMap<>();
   private static boolean enabled = false;

   private PathDebugRenderer() {
   }

   public static void toggle() {
      enabled = !enabled;
   }

   public static boolean isEnabled() {
      return enabled;
   }

   public static void accept(PathReport report) {
      REPORTS.put(report.entityId(), report);
   }

   public static void forget() {
      REPORTS.clear();
   }

   public static void render(WorldRenderContext context) {
      if (enabled && !REPORTS.isEmpty()) {
         MinecraftClient client = MinecraftClient.getInstance();
         MatrixStack stack = context.matrixStack();
         if (client.world != null && stack != null) {
            Vec3d camera = context.camera().getPos();
            VertexConsumerProvider consumers = context.consumers();

            for (Entry<Integer, PathReport> entry : REPORTS.entrySet()) {
               Entity friend = client.world.getEntityById(entry.getKey());
               if (friend != null) {
                  PathReport report = entry.getValue();
                  stack.push();
                  labels(stack, consumers, report);
                  stack.pop();
                  stack.push();
                  stack.translate(-camera.x, -camera.y, -camera.z);
                  Vec3d from = friend.getPos().add(0.0, 0.6, 0.0);
                  boxes(stack, consumers, report);
                  route(stack, consumers, report, from);
                  attempt(stack, consumers, report, from);
                  stack.pop();
               }
            }
         }
      }
   }

   private static void boxes(MatrixStack stack, VertexConsumerProvider consumers, PathReport report) {
      for (BlockPos pos : report.rejected()) {
         DebugRenderer.drawBox(stack, consumers, new Box(pos).expand(0.004), 1.0F, 0.15F, 0.15F, 0.4F);
      }

      for (BlockPos pos : report.queued()) {
         DebugRenderer.drawBox(stack, consumers, new Box(pos).expand(0.004), 1.0F, 0.9F, 0.2F, 0.3F);
      }

      if (report.target() != null) {
         DebugRenderer.drawBox(stack, consumers, new Box(report.target()).expand(0.02), 0.2F, 1.0F, 0.35F, 0.55F);
      }
   }

   private static void route(MatrixStack stack, VertexConsumerProvider consumers, PathReport report, Vec3d from) {
      List<BlockPos> points = report.route();
      if (points.isEmpty()) {
         if (report.target() != null) {
            strip(stack, consumers, List.of(from, Vec3d.ofCenter(report.target())), 0.2F, 1.0F, 0.35F);
         }
      } else {
         List<Vec3d> line = new ArrayList<>();
         line.add(from);

         for (BlockPos pos : points) {
            line.add(step(pos));
         }

         strip(stack, consumers, line, 0.2F, 1.0F, 0.35F);

         for (int i = 0; i < points.size(); i++) {
            boolean passed = i < report.nextNode();
            DebugRenderer.drawBox(stack, consumers, box(points.get(i)), 0.2F, 1.0F, 0.35F, passed ? 0.15F : 0.45F);
         }
      }
   }

   private static void attempt(MatrixStack stack, VertexConsumerProvider consumers, PathReport report, Vec3d from) {
      List<BlockPos> points = report.attempt();
      if (!points.isEmpty()) {
         List<Vec3d> line = new ArrayList<>();
         line.add(from);

         for (BlockPos pos : points) {
            line.add(step(pos));
         }

         strip(stack, consumers, line, 1.0F, 0.45F, 0.05F);
         DebugRenderer.drawBox(stack, consumers, box(points.get(points.size() - 1)).contract(0.28), 1.0F, 0.25F, 0.05F, 0.85F);
      }
   }

   private static Vec3d step(BlockPos pos) {
      return new Vec3d(pos.getX() + 0.5, pos.getY() + 0.15, pos.getZ() + 0.5);
   }

   private static Box box(BlockPos pos) {
      return new Box(pos.getX() + 0.25, pos.getY() + 0.02, pos.getZ() + 0.25, pos.getX() + 0.75, pos.getY() + 0.1, pos.getZ() + 0.75);
   }

   private static void strip(MatrixStack stack, VertexConsumerProvider consumers, List<Vec3d> points, float r, float g, float b) {
      if (points.size() >= 2) {
         VertexConsumer lines = consumers.getBuffer(LINES);
         net.minecraft.client.util.math.MatrixStack.Entry pose = stack.peek();

         for (int i = 0; i < points.size(); i++) {
            Vec3d point = points.get(i);
            Vec3d next = points.get(Math.min(i + 1, points.size() - 1));
            Vec3d normal = next.subtract(point);
            normal = normal.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 1.0, 0.0) : normal.normalize();
            lines.vertex(pose, (float)point.x, (float)point.y, (float)point.z)
               .color(r, g, b, 0.9F)
               .normal(pose, (float)normal.x, (float)normal.y, (float)normal.z);
         }

         if (consumers instanceof Immediate source) {
            source.draw(LINES);
         }
      }
   }

   private static void labels(MatrixStack stack, VertexConsumerProvider consumers, PathReport report) {
      if (report.target() != null) {
         text(stack, consumers, "ЦЕЛЬ", report.target(), -13369515);
      }

      for (BlockPos pos : report.rejected()) {
         text(stack, consumers, "НЕТ ПУТИ", pos, -48060);
      }

      for (BlockPos pos : report.queued()) {
         text(stack, consumers, "в очереди", pos, -8909);
      }
   }

   private static void text(MatrixStack stack, VertexConsumerProvider consumers, String label, BlockPos pos, int color) {
      DebugRenderer.drawString(stack, consumers, label, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, color);
   }
}
