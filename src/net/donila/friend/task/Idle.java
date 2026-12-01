package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class Idle {
   private final boolean голова;
   private static final double LOOK_DISTANCE = 8.0;
   private static final float TURN_MOST = 135.0F;
   private static final float PITCH_MOST = 35.0F;
   private static final float PITCH_STEP = 4.0F;
   private static final double STEP_SPEED = 0.8;
   private static final double STEP_DONE = 0.25;
   private static final double STEP_SLOW_FROM = 0.8;
   private static final double STEP_SLOWEST = 0.4;
   private static final int STEP_LIMIT = 40;
   private static final int AFTER_STEP_MIN = 8;
   private static final int AFTER_STEP_MAX = 20;
   private int nextTurn;
   private boolean looking;
   private float yaw;
   private float pitch;
   private float shownPitch;
   private BlockPos step;
   private int stepTicks;
   private Spots.Columns columns;

   Idle() {
      this(true);
   }

   Idle(boolean голова) {
      this.голова = голова;
   }

   void reset(BoryaEntity who, Spots.Columns columns) {
      this.columns = columns;
      this.looking = false;
      this.step = null;
      this.nextTurn = this.interval(who);
   }

   boolean stepping() {
      return this.step != null;
   }

   void halt() {
      this.step = null;
      this.looking = false;
   }

   void tick(BoryaEntity who, boolean mayStep) {
      if (who.eyes().оглядывается()) {
         this.step = null;
         this.looking = false;
      } else if (this.step != null) {
         this.shuffle(who);
      } else {
         if (--this.nextTurn <= 0) {
            this.nextTurn = this.interval(who);
            if (mayStep && who.getRandom().nextDouble() < Settings.get().idleStepAsideChance()) {
               BlockPos spot = Spots.aside(who.getWorld(), this.columns, who);
               if (spot != null && who.погода().вСухомУДождя() && !(who.getWorld() instanceof ServerWorld мир && Shelter.сухо(мир, spot))) {
                  spot = null;
               }

               if (spot != null) {
                  this.step = spot;
                  this.stepTicks = 0;
                  this.shuffle(who);
                  return;
               }
            }

            this.turn(who);
         }

         if (this.looking && this.голова) {
            this.shownPitch = this.shownPitch + MathHelper.clamp(this.pitch - this.shownPitch, -4.0F, 4.0F);
            Vec3d eye = who.getEyePos();
            Gaze.at(who, eye.add(Vec3d.fromPolar(this.shownPitch, this.yaw).multiply(8.0)));
         }
      }
   }

   private void turn(BoryaEntity who) {
      this.yaw = who.bodyYaw + (who.getRandom().nextFloat() * 2.0F - 1.0F) * 135.0F;
      this.pitch = (who.getRandom().nextFloat() - who.getRandom().nextFloat()) * 35.0F;
      if (!this.looking) {
         this.shownPitch = who.getPitch();
         this.looking = true;
      }
   }

   private void shuffle(BoryaEntity who) {
      Vec3d centre = Vec3d.ofBottomCenter(this.step);
      double dx = centre.x - who.getX();
      double dz = centre.z - who.getZ();
      double gap = Math.sqrt(dx * dx + dz * dz);
      if (!(gap <= 0.25) && ++this.stepTicks <= 40) {
         double speed = 0.8 * MathHelper.clamp(gap / 0.8, 0.4, 1.0);
         who.getMoveControl().moveTo(centre.x, centre.y, centre.z, speed);
         if (this.голова) {
            who.getLookControl().lookAt(centre.x, who.getEyeY(), centre.z);
         }
      } else {
         this.step = null;
         this.looking = false;
         this.nextTurn = 8 + who.getRandom().nextInt(13);
      }
   }

   private int interval(BoryaEntity who) {
      Settings settings = Settings.get();
      int least = settings.idleLookAroundMinTicks();
      int most = settings.idleLookAroundMaxTicks();
      return least + who.getRandom().nextInt(most - least + 1);
   }
}
