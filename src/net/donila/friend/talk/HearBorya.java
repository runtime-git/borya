package net.donila.friend.talk;

import java.util.EnumSet;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Threat;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.Goal.Control;
import net.minecraft.entity.mob.MobEntity;

public final class HearBorya extends Goal {
   private final MobEntity зверь;
   private BoryaEntity боря;

   public HearBorya(MobEntity зверь) {
      this.зверь = зверь;
      this.setControls(EnumSet.of(Control.LOOK));
   }

   public boolean canStart() {
      if (Threat.занят(this.зверь)) {
         this.боря = null;
         return false;
      } else {
         this.боря = ((Hears)this.зверь).mcfriend$кого();
         return this.боря != null;
      }
   }

   public boolean shouldContinue() {
      return this.canStart();
   }

   public void start() {
      this.зверь.getNavigation().stop();
   }

   public void stop() {
      this.боря = null;
   }

   public boolean shouldRunEveryTick() {
      return true;
   }

   public void tick() {
      if (this.боря != null) {
         this.зверь.getLookControl().lookAt(this.боря.getX(), this.боря.getEyeY(), this.боря.getZ());
      }
   }
}
