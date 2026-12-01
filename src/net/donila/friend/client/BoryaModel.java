package net.donila.friend.client;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.model.BipedEntityModel.ArmPose;
import net.minecraft.entity.EntityPose;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;

@Environment(EnvType.CLIENT)
final class BoryaModel extends PlayerEntityModel<WalkerEntity> {
   private static final float РУКА_ВПЕРЁД = -0.8F;

   BoryaModel(ModelPart корень) {
      super(корень, true);
   }

   public void prepareMobModel(WalkerEntity who, float шаг, float размах, float доля) {
      this.rightArmPose = who.isUsingItem() && who.getActiveItem().isOf(Items.BOW) ? ArmPose.BOW_AND_ARROW : ArmPose.EMPTY;
      this.leftArmPose = who.isUsingItem() && who.getActiveHand() == Hand.OFF_HAND && who.getActiveItem().isOf(Items.SHIELD) ? ArmPose.BLOCK : ArmPose.EMPTY;
      super.animateModel(who, шаг, размах, доля);
   }

   public void setupAnim(WalkerEntity who, float шаг, float размах, float время, float голова, float наклон) {
      super.setAngles(who, шаг, размах, время, голова, наклон);
      if (who.isInPose(EntityPose.SLEEPING)) {
         for (ModelPart часть : List.of(this.rightArm, this.leftArm, this.rightLeg, this.leftLeg)) {
            часть.pitch = 0.0F;
            часть.yaw = 0.0F;
            часть.roll = 0.0F;
         }

         this.rightSleeve.copyTransform(this.rightArm);
         this.leftSleeve.copyTransform(this.leftArm);
         this.rightPants.copyTransform(this.rightLeg);
         this.leftPants.copyTransform(this.leftLeg);
      } else {
         boolean показывает = who instanceof BoryaEntity боря && боря.показывает();
         if (показывает
            || who.getOffHandStack().isIn(ItemTags.FLOWERS)
            || who.getOffHandStack().isIn(ItemTags.FISHES)
            || who.getOffHandStack().isIn(ItemTags.SWORDS)
            || who.getOffHandStack().isIn(ItemTags.AXES)) {
            this.leftArm.pitch = -0.8F;
            this.leftArm.yaw = 0.0F;
            this.leftArm.roll = 0.0F;
            this.leftSleeve.copyTransform(this.leftArm);
         }
      }
   }
}
