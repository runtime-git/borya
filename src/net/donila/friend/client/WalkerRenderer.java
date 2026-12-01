package net.donila.friend.client;

import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory.Context;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

@Environment(EnvType.CLIENT)
public class WalkerRenderer extends BipedEntityRenderer<WalkerEntity, PlayerEntityModel<WalkerEntity>> {
   private static final Identifier TEXTURE = Identifier.ofVanilla("textures/entity/player/slim/alex.png");
   private final Identifier skin;

   public WalkerRenderer(Context context) {
      this(context, TEXTURE);
   }

   protected WalkerRenderer(Context context, Identifier skin) {
      this(context, skin, new PlayerEntityModel(context.getPart(EntityModelLayers.PLAYER_SLIM), true));
   }

   protected WalkerRenderer(Context context, Identifier skin, PlayerEntityModel<WalkerEntity> модель) {
      super(context, модель, 0.5F);
      this.skin = skin;
   }

   public Identifier getTextureLocation(WalkerEntity entity) {
      return this.skin;
   }

   protected void setupRotations(WalkerEntity walker, MatrixStack stack, float bob, float bodyRot, float partial, float scale) {
      float swim = walker.getLeaningPitch(partial);
      if (swim <= 0.0F) {
         super.setupTransforms(walker, stack, bob, bodyRot, partial, scale);
      } else {
         super.setupTransforms(walker, stack, bob, bodyRot, partial, scale);
         float lie = walker.isTouchingWater() ? -90.0F - walker.getPitch(partial) : -90.0F;
         stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.lerp(swim, 0.0F, lie)));
         if (walker.isInSwimmingPose()) {
            stack.translate(0.0F, -1.0F, 0.3F);
         }
      }
   }
}
