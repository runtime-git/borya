package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class ПроситКусочек implements Task {
   static final int RANK = 11;
   static final double РЯДОМ = 8.0;
   static final double ПОДОЙТИ = 2.5;
   static final int ПОСЛЕ = 30;
   private PlayerEntity ты;
   private int неЕшьС = -1;
   private boolean идёт;
   private BlockPos куда;
   private int послалВ;

   @Override
   public String name() {
      return "просит кусочек";
   }

   @Override
   public int rank() {
      return 11;
   }

   @Override
   public String doing() {
      return this.идёт ? "подходит к тебе" : "смотрит, как ты ешь";
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (!(who.getWorld() instanceof ServerWorld мир && !who.isSleeping() && !who.вОбмороке() && !who.погиб() && !who.злится())) {
         return false;
      } else if (!who.голод().ждётОтвета() && who.голод().кусочекДали() == null) {
         Task сейчас = who.tasks().current();
         return сейчас != null
               && !(сейчас instanceof NothingToDo)
               && !(сейчас instanceof HomeIdle)
               && !(сейчас instanceof УВхода)
               && !(сейчас instanceof Follow)
            ? false
            : Поесть.просилБыКусочек(who, Поесть.сытость(who)) && кто(who, мир) != null;
      } else {
         return false;
      }
   }

   private static PlayerEntity кто(BoryaEntity who, ServerWorld мир) {
      PlayerEntity ты = мир.getClosestPlayer(who, 8.0);
      return ты != null && !ты.isSpectator() && ты.isAlive() && Поесть.тыЕшь(ты) && who.canSee(ты) ? ты : null;
   }

   @Override
   public void begin(BoryaEntity who) {
      ServerWorld мир = (ServerWorld)who.getWorld();
      this.ты = кто(who, мир);
      this.неЕшьС = -1;
      this.идёт = false;
      this.куда = null;
      this.послалВ = 0;
      if (this.ты != null) {
         long сейчас = мир.getTime();
         if (who.голод().можноКусочек(сейчас) && Remark.сказать(who, Lines.ЕДА_ТЫ_ЕШЬ, this)) {
            who.голод().кусочек(this.ты.getUuid(), сейчас);
         }

         McFriend.LOGGER.info("Боря: ты ешь, а я голоден и своей еды нет — подхожу, смотрю, прошу кусочек");
      }
   }

   @Override
   public void tick(BoryaEntity who) {
      if (this.ты != null && who.getWorld() instanceof ServerWorld мир) {
         Gaze.глазами(who, this.ты);
         if (Поесть.тыЕшь(this.ты)) {
            this.неЕшьС = -1;
         } else if (this.неЕшьС < 0) {
            this.неЕшьС = who.age;
         }

         boolean подКрышей = who.погода().вУкрытии() && мир.hasRain(this.ты.getBlockPos().up());
         double до = who.distanceTo(this.ты);
         if (до > 3.0 && !подКрышей) {
            BlockPos где = this.ты.getBlockPos();
            if (!this.идёт || who.age - this.послалВ >= 10 && где.getSquaredDistance(this.куда) > 2.25) {
               who.sendTo(где);
               this.идёт = true;
               this.куда = где;
               this.послалВ = who.age;
            }
         } else if (this.идёт && (до <= 2.5 || подКрышей)) {
            who.stop();
            this.идёт = false;
            this.куда = null;
         }
      }
   }

   @Override
   public boolean done(BoryaEntity who) {
      if (this.ты == null || !this.ты.isAlive() || this.ты.isSpectator() || this.ты.getWorld() != who.getWorld()) {
         return true;
      } else if (who.голод().кусочекДали() != null || who.голод().ждётОтвета()) {
         return true;
      } else {
         return !(who.distanceTo(this.ты) > 16.0) && Поесть.просилБыКусочек(who, Поесть.сытость(who)) ? this.неЕшьС >= 0 && who.age - this.неЕшьС > 30 : true;
      }
   }

   @Override
   public void end(BoryaEntity who) {
      if (this.идёт) {
         who.stop();
         this.идёт = false;
      }

      Gaze.отпустить(who, this.ты);
      this.ты = null;
      this.куда = null;
   }
}
