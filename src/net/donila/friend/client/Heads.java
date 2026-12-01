package net.donila.friend.client;

import java.util.Iterator;
import net.donila.friend.client.mixin.ModelHeads;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.AnimalModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.ModelWithHead;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class Heads {
   private static final float СТЕРЖЕНЬ = 1.501F;

   private Heads() {
   }

   public static Vec3d где(Entity кто, float доля) {
      if (!(кто instanceof LivingEntity живой && !живой.isBaby())) {
         return null;
      } else if (!(MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(кто) instanceof LivingEntityRenderer<?, ?> живойРисует)) {
         return null;
      } else {
         EntityModel модель = живойРисует.getModel();
         float тело = MathHelper.lerpAngleDegrees(доля, живой.prevBodyYaw, живой.bodyYaw);
         float голова = MathHelper.lerpAngleDegrees(доля, живой.prevHeadYaw, живой.headYaw);
         float наклон = MathHelper.lerp(доля, живой.prevPitch, живой.getPitch());
         поставить(модель, живой, доля, MathHelper.wrapDegrees(голова - тело), наклон);
         MatrixStack стек = new MatrixStack();
         стек.translate(
            MathHelper.lerp(доля, живой.prevX, живой.getX()),
            MathHelper.lerp(доля, живой.prevY, живой.getY()),
            MathHelper.lerp(доля, живой.prevZ, живой.getZ())
         );
         стек.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - тело));
         стек.scale(-1.0F, -1.0F, 1.0F);
         стек.scale(живой.getScale(), живой.getScale(), живой.getScale());
         стек.translate(0.0F, -1.501F, 0.0F);
         Heads.Лучший лучший = new Heads.Лучший();
         if (модель instanceof ModelWithHead сГоловой) {
            обойти(сГоловой.getHead(), стек, лучший, false);
         } else if (модель instanceof SinglePartEntityModel<?> дерево) {
            обойти(дерево.getPart(), стек, лучший, true);
         } else if (модель instanceof AnimalModel<?> список) {
            Iterator<ModelPart> головы = ((ModelHeads)список).mcfriend$headParts().iterator();

            while (головы.hasNext()) {
               обойти(головы.next(), стек, лучший, false);
            }
         }

         return лучший.объём < 0.0F ? null : new Vec3d(лучший.середина.x(), лучший.середина.y(), лучший.середина.z());
      }
   }

   private static void обойти(ModelPart деталь, MatrixStack стек, Heads.Лучший лучший, boolean толькоГолова) {
      деталь.forEachCuboid(стек, (поза, путь, номер, кубик) -> {
         if (!толькоГолова || путь.contains("head")) {
            float объём = (кубик.maxX - кубик.minX) * (кубик.maxY - кубик.minY) * (кубик.maxZ - кубик.minZ);
            if (!(объём <= лучший.объём)) {
               лучший.объём = объём;
               лучший.середина.set((кубик.minX + кубик.maxX) / 32.0F, (кубик.minY + кубик.maxY) / 32.0F, (кубик.minZ + кубик.maxZ) / 32.0F);
               поза.getPositionMatrix().transformPosition(лучший.середина);
            }
         }
      });
   }

   private static void поставить(EntityModel модель, LivingEntity живой, float доля, float головаВбок, float наклон) {
      float шаг = живой.limbAnimator.getPos(доля);
      float размах = Math.min(1.0F, живой.limbAnimator.getSpeed(доля));
      float возраст = живой.age + доля;
      модель.animateModel(живой, шаг, размах, доля);
      модель.setAngles(живой, шаг, размах, возраст, головаВбок, наклон);
   }

   @Environment(EnvType.CLIENT)
   private static final class Лучший {
      float объём = -1.0F;
      final Vector3f середина = new Vector3f();
   }
}
