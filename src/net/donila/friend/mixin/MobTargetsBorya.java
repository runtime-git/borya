package net.donila.friend.mixin;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Foe;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.TrackTargetGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ActiveTargetGoal.class)
public abstract class MobTargetsBorya extends TrackTargetGoal implements Enemies.Цель {
   @Shadow
   @Final
   protected Class<?> targetClass;
   @Shadow
   protected LivingEntity targetEntity;
   @Shadow
   protected TargetPredicate targetPredicate;

   private MobTargetsBorya(MobEntity mob, boolean mustSee) {
      super(mob, mustSee);
   }

   @Shadow
   protected abstract Box getSearchBox(double var1);

   @Inject(method = "findClosestTarget", at = @At("TAIL"))
   private void mcfriend$иБорю(CallbackInfo info) {
      if (this.mcfriend$наИгрока() && !this.mob.getWorld().isClient) {
         List<BoryaEntity> бори = this.mob
            .getWorld()
            .getEntitiesByClass(BoryaEntity.class, this.getSearchBox(this.getFollowRange()), боряx -> Foe.прячетсяЗа(боряx) == null);
         if (!бори.isEmpty()) {
            double x = this.mob.getX();
            double y = this.mob.getEyeY();
            double z = this.mob.getZ();
            BoryaEntity боря = (BoryaEntity)this.mob.getWorld().getClosestEntity(бори, this.targetPredicate, this.mob, x, y, z);
            if (боря != null && (this.targetEntity == null || боря.squaredDistanceTo(x, y, z) < this.targetEntity.squaredDistanceTo(x, y, z))) {
               this.targetEntity = боря;
            }
         }
      }
   }

   @Override
   public boolean mcfriend$наИгрока() {
      return this.targetClass == PlayerEntity.class || this.targetClass == ServerPlayerEntity.class;
   }

   @Override
   public TargetPredicate mcfriend$условия() {
      return this.targetPredicate;
   }
}
