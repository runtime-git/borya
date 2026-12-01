package net.donila.friend.client;

import net.donila.friend.entity.FriendEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory.Context;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public class FriendRenderer extends BipedEntityRenderer<FriendEntity, PlayerEntityModel<FriendEntity>> {
   private static final Identifier TEXTURE = Identifier.ofVanilla("textures/entity/player/wide/steve.png");

   public FriendRenderer(Context context) {
      super(context, new PlayerEntityModel(context.getPart(EntityModelLayers.PLAYER), false), 0.5F);
   }

   public Identifier getTextureLocation(FriendEntity entity) {
      return TEXTURE;
   }
}
