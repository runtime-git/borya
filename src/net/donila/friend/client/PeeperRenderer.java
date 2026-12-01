package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.donila.friend.face.Peeper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory.Context;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public class PeeperRenderer extends BipedEntityRenderer<Peeper, PlayerEntityModel<Peeper>> {
   private static final Identifier SKIN = McFriend.id("textures/entity/borya2.png");

   public PeeperRenderer(Context context) {
      super(context, new PlayerEntityModel(context.getPart(EntityModelLayers.PLAYER_SLIM), true), 0.5F);
      this.addFeature(new FaceLayer(this));
   }

   public Identifier getTextureLocation(Peeper peeper) {
      return SKIN;
   }
}
