package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.BlockPos;

public final class Pickup implements Task {
   static final int RANK = 3;
   static final double ДАЛЬ = 8.0;
   static final int ДОЛЬШЕ = 200;
   static final int ПЕРЕПОСЛАТЬ = 20;
   private ItemEntity что;
   private int с;
   private int послалВ;
   private boolean дотянулся;
   private BlockPos куда;

   @Override
   public String name() {
      return "поднимает, что ты бросил";
   }

   @Override
   public int rank() {
      return 3;
   }

   @Override
   public boolean claims(BoryaEntity who) {
      ItemEntity e = who.брошеноМне();
      return e != null && лежит(e) && !достаёт(who, e) && e.distanceTo(who) <= 8.0 && !who.isSleeping() && !who.цветокМусор(e);
   }

   @Override
   public void begin(BoryaEntity who) {
      this.что = who.брошеноМне();
      this.с = who.age;
      this.послалВ = -1073741824;
      this.дотянулся = false;
      this.куда = null;
   }

   @Override
   public void tick(BoryaEntity who) {
      if (this.что != null && this.что.isAlive()) {
         Gaze.глазами(who, this.что);
         if (достаёт(who, this.что)) {
            if (!this.дотянулся) {
               this.дотянулся = true;
               McFriend.LOGGER.info("Боря: дотянулся до {} — жду, когда можно поднять", this.что.getStack().getName().getString());
            }

            who.stop();
         } else {
            if (who.age - this.послалВ >= 20 && (who.цельХода() == null || this.куда == null || this.что.getBlockPos().getSquaredDistance(this.куда) > 2.25)) {
               this.куда = this.что.getBlockPos();
               boolean пошёл = who.sendTo(this.куда);
               this.послалВ = who.age;
               McFriend.LOGGER
                  .info(
                     "Боря: иду за {}, до неё {} бл{}",
                     new Object[]{
                        this.что.getStack().getName().getString(),
                        String.format(Locale.ROOT, "%.1f", this.что.distanceTo(who)),
                        пошёл ? "" : " — ноги не пошли"
                     }
                  );
            }
         }
      }
   }

   @Override
   public void end(BoryaEntity who) {
      who.stop();
      Gaze.отпустить(who, this.что);
      if (this.что != null && this.что.isAlive() && who.age - this.с > 200) {
         McFriend.LOGGER
            .info(
               "Боря: за {} не дошёл за 10 с (до неё {} бл{}), бросаю",
               new Object[]{
                  this.что.getStack().getName().getString(),
                  String.format(Locale.ROOT, "%.1f", this.что.distanceTo(who)),
                  this.дотянулся ? ", дотягивался" : ""
               }
            );
         who.броски().недойти(this.что);
      }

      this.что = null;
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.что == null || !this.что.isAlive() || who.age - this.с > 200 || this.что.distanceTo(who) > 12.0;
   }

   @Override
   public String doing() {
      return "идёт за вещью";
   }

   static boolean лежит(ItemEntity e) {
      return e.isOnGround() || e.getVelocity().lengthSquared() < 0.01;
   }

   static boolean достаёт(BoryaEntity who, ItemEntity e) {
      double рука = Settings.get().pickupReach();
      return who.getBoundingBox().expand(рука, 0.5, рука).intersects(e.getBoundingBox());
   }
}
