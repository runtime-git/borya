package net.donila.friend.mixin;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.HearBorya;
import net.donila.friend.talk.Hears;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Threat;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.EntityLookTarget;
import net.minecraft.entity.ai.brain.MemoryModuleState;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public abstract class MobHearsBorya implements Hears {
   @Shadow
   @Final
   protected GoalSelector goalSelector;
   @Unique
   private BoryaEntity mcfriend$боря;
   @Unique
   private long mcfriend$до;

   @Inject(method = "<init>", at = @At("TAIL"))
   private void mcfriend$замечатьБорю(EntityType<? extends MobEntity> type, World level, CallbackInfo info) {
      MobEntity сам = (MobEntity)this;
      if (level != null && !level.isClient && Lines.знаем(сам)) {
         List<PrioritizedGoal> наИгрока = new ArrayList<>();

         for (PrioritizedGoal дело : this.goalSelector.getGoals()) {
            if (дело.getGoal().getClass() == LookAtEntityGoal.class && ((LookAtPlayerGoalAccess)дело.getGoal()).mcfriend$наКого() == PlayerEntity.class) {
               наИгрока.add(дело);
            }
         }

         for (PrioritizedGoal дело : наИгрока) {
            LookAtPlayerGoalAccess числа = (LookAtPlayerGoalAccess)дело.getGoal();
            this.goalSelector
               .add(
                  дело.getPriority(),
                  new LookAtEntityGoal(сам, BoryaEntity.class, числа.mcfriend$докуда(), числа.mcfriend$часто(), числа.mcfriend$толькоВбок())
               );
         }

         this.goalSelector.add(1, new HearBorya(сам));
      }
   }

   @Override
   public void mcfriend$слушать(BoryaEntity боря, long до) {
      this.mcfriend$боря = боря;
      this.mcfriend$до = до;
      Brain<?> мозг = ((MobEntity)this).getBrain();
      if (мозг.isMemoryInState(MemoryModuleType.LOOK_TARGET, MemoryModuleState.REGISTERED) && !Threat.занят((MobEntity)this)) {
         мозг.remember(MemoryModuleType.LOOK_TARGET, new EntityLookTarget(боря, true));
      }
   }

   @Override
   public BoryaEntity mcfriend$кого() {
      MobEntity сам = (MobEntity)this;
      BoryaEntity боря = this.mcfriend$боря;
      if (боря != null && боря.isAlive() && боря.getWorld() == сам.getWorld() && сам.getWorld().getTime() <= this.mcfriend$до) {
         return боря;
      }

      this.mcfriend$боря = null;
      return null;
   }
}
