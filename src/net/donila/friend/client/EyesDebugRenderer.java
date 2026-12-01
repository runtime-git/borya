package net.donila.friend.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.entity.FriendEntity;
import net.donila.friend.perception.Eyes;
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
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class EyesDebugRenderer {
   private static final double MAX_DISTANCE = 48.0;
   private static final long RECOUNT_EVERY_MS = 100L;
   private static final double FIELD_OF_VIEW = 0.5;
   private static final double CONE_LENGTH = 3.0;
   private static final double AXIS_LENGTH = 4.5;
   private static final int CONE_SEGMENTS = 16;
   private static final RenderLayer LINES = RenderLayer.getDebugLineStrip(2.0);
   private static boolean enabled = false;
   private static final Map<Integer, List<Eyes.Sighting>> CACHE = new HashMap<>();
   private static long lastRecount = 0L;

   private EyesDebugRenderer() {
   }

   public static void toggle() {
      enabled = !enabled;
   }

   public static boolean isEnabled() {
      return enabled;
   }

   public static void render(WorldRenderContext context) {
      if (enabled) {
         MinecraftClient client = MinecraftClient.getInstance();
         MatrixStack stack = context.matrixStack();
         if (client.world != null && stack != null) {
            Vec3d camera = context.camera().getPos();
            VertexConsumerProvider consumers = context.consumers();
            if (System.currentTimeMillis() - lastRecount >= 100L) {
               lastRecount = System.currentTimeMillis();
               CACHE.clear();
            }

            stack.push();
            stack.translate(-camera.x, -camera.y, -camera.z);

            for (Entity entity : client.world.getEntities()) {
               if (entity instanceof FriendEntity friend && !(friend.squaredDistanceTo(camera) > 2304.0)) {
                  for (Eyes.Sighting sighting : CACHE.computeIfAbsent(friend.getId(), id -> Eyes.inspect(friend))) {
                     float[] rgb = colorOf(sighting.verdict());
                     Box box = new Box(sighting.pos()).expand(0.002);
                     DebugRenderer.drawBox(stack, consumers, box, rgb[0], rgb[1], rgb[2], 0.35F);
                  }

                  drawViewCone(stack, consumers, friend.getEyePos(), Eyes.gaze(friend));
               }
            }

            stack.pop();
         }
      }
   }

   private static void drawViewCone(MatrixStack stack, VertexConsumerProvider consumers, Vec3d eye, Vec3d look) {
      Vec3d axis = look.normalize();
      Vec3d helper = Math.abs(axis.y) > 0.99 ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0);
      Vec3d right = axis.crossProduct(helper).normalize();
      Vec3d up = axis.crossProduct(right).normalize();
      double cos = 0.5;
      double sin = Math.sqrt(1.0 - cos * cos);
      List<Vec3d> rim = new ArrayList<>(16);

      for (int i = 0; i < 16; i++) {
         double angle = (Math.PI * 2) * i / 16.0;
         Vec3d direction = axis.multiply(cos).add(right.multiply(sin * Math.cos(angle))).add(up.multiply(sin * Math.sin(angle)));
         rim.add(eye.add(direction.multiply(3.0)));
      }

      List<Vec3d> path = new ArrayList<>();

      for (Vec3d point : rim) {
         path.add(eye);
         path.add(point);
      }

      path.add(eye);
      path.add(eye.add(axis.multiply(4.5)));
      path.add(eye);
      path.addAll(rim);
      path.add(rim.get(0));
      VertexConsumer lines = consumers.getBuffer(LINES);
      Entry pose = stack.peek();

      for (int i = 0; i < path.size(); i++) {
         Vec3d point = path.get(i);
         Vec3d next = path.get(Math.min(i + 1, path.size() - 1));
         Vec3d normal = next.subtract(point);
         if (normal.lengthSquared() < 1.0E-6) {
            normal = axis;
         } else {
            normal = normal.normalize();
         }

         lines.vertex(pose, (float)point.x, (float)point.y, (float)point.z)
            .color(1.0F, 0.95F, 0.35F, 0.85F)
            .normal(pose, (float)normal.x, (float)normal.y, (float)normal.z);
      }

      if (consumers instanceof Immediate source) {
         source.draw(LINES);
      }
   }

   private static float[] colorOf(Eyes.Verdict verdict) {
      return switch (verdict) {
         case SEEN -> new float[]{0.2F, 1.0F, 0.3F};
         case BURIED -> new float[]{0.5F, 0.5F, 0.5F};
         case OUT_OF_VIEW -> new float[]{0.25F, 0.6F, 1.0F};
         case BLOCKED -> new float[]{1.0F, 0.55F, 0.1F};
         case TOO_DARK -> new float[]{0.7F, 0.25F, 0.95F};
      };
   }
}
