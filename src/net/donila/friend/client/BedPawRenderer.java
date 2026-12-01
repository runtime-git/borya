package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.donila.friend.home.BoryaBeds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class BedPawRenderer {
   private static final Identifier ЛАПКА = McFriend.id("textures/block/borya_paw.png");
   private static final float ПИКСЕЛЬ = 0.015625F;
   static final float ШИРЕ = 0.375F;
   static final float ДЛИНЕ = 0.328125F;
   static final float ОТ_ИЗГОЛОВЬЯ = 0.1015625F;
   static final float ВЫСОТА = 0.5665F;
   private static final double ВИДНО = 48.0;
   private static long[] кровати = new long[0];

   private BedPawRenderer() {
   }

   public static void accept(BoryaBeds пакет) {
      кровати = пакет.heads();
   }

   public static void forget() {
      кровати = new long[0];
   }

   static float[][] углы(Direction смотрит) {
      float кИзголовьюX = смотрит.getOffsetX();
      float кИзголовьюZ = смотрит.getOffsetZ();
      float поперёкX = -кИзголовьюZ;
      float поперёкZ = кИзголовьюX;
      float[][] текстура = new float[][]{{0.0F, 0.0F}, {1.0F, 0.0F}, {1.0F, 1.0F}, {0.0F, 1.0F}};
      float[][] углы = new float[4][];

      for (int i = 0; i < 4; i++) {
         float поперёк = (текстура[i][0] - 0.5F) * 0.375F;
         float отИзголовья = 0.1015625F + текстура[i][1] * 0.328125F;
         float x = 0.5F + кИзголовьюX * (0.5F - отИзголовья) + поперёкX * поперёк;
         float z = 0.5F + кИзголовьюZ * (0.5F - отИзголовья) + поперёкZ * поперёк;
         углы[i] = new float[]{x, z, текстура[i][0], текстура[i][1]};
      }

      return углы;
   }

   public static void render(WorldRenderContext context) {
      if (кровати.length != 0) {
         ClientWorld мир = context.world();
         VertexConsumerProvider буферы = context.consumers();
         if (мир != null && буферы != null) {
            Vec3d камера = context.camera().getPos();
            MatrixStack стопка = context.matrixStack();
            VertexConsumer кисть = null;

            for (long к : кровати) {
               BlockPos где = BlockPos.fromLong(к);
               if (!(где.getSquaredDistance(камера) > 2304.0)) {
                  BlockState s = мир.getBlockState(где);
                  if (s.getBlock() instanceof BedBlock && s.get(BedBlock.PART) == BedPart.HEAD) {
                     if (кисть == null) {
                        кисть = буферы.getBuffer(RenderLayer.getEntityCutoutNoCull(ЛАПКА));
                     }

                     int свет = WorldRenderer.getLightmapCoordinates(мир, где);
                     стопка.push();
                     стопка.translate(где.getX() - камера.x, где.getY() - камера.y, где.getZ() - камера.z);
                     Entry поза = стопка.peek();

                     for (float[] у : углы((Direction)s.get(BedBlock.FACING))) {
                        кисть.vertex(поза, у[0], 0.5665F, у[1])
                           .color(255, 255, 255, 255)
                           .texture(у[2], у[3])
                           .overlay(OverlayTexture.DEFAULT_UV)
                           .light(свет)
                           .normal(поза, 0.0F, 1.0F, 0.0F);
                     }

                     стопка.pop();
                  }
               }
            }
         }
      }
   }
}
