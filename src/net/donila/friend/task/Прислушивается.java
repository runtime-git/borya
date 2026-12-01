package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class Прислушивается implements Task {
   static final int RANK = 11;
   static final int ДОЛЬШЕ = 120;
   static final int ЗАМИРАЕТ = 25;
   static final int СЛУШАЕТ_ОТ = 20;
   static final int СЛУШАЕТ_ДО = 40;
   private int сказатьВ;
   private boolean сказал;
   static final double ТЫ_ПОШЁЛ = 0.6;
   static final double МЕЖДУ = 1.5;
   static final double ЖМЁТСЯ = 1.2;
   private MobEntity моб;
   private Vec3d звук;
   private PlayerEntity ты;
   private boolean небоится;
   private boolean кончил;
   private int с;
   private Vec3d тыГде;
   private int тыПошёлВ;
   private int trip = -1;
   private boolean наМесте;

   @Override
   public String name() {
      return "прислушивается";
   }

   @Override
   public String doing() {
      return this.небоится ? "встал между тобой и звуком" : "жмётся к тебе";
   }

   @Override
   public int rank() {
      return 11;
   }

   @Override
   public boolean claims(BoryaEntity who) {
      return who.tasks().current() == this ? !this.кончил : who.подЗемлёй().услышал(who) != null;
   }

   @Override
   public void begin(BoryaEntity who) {
      this.моб = who.подЗемлёй().взятьУслышанного();
      this.ты = ПодЗемлёй.ты(who);
      this.с = who.age;
      this.кончил = this.моб == null || this.ты == null;
      this.trip = -1;
      this.наМесте = false;
      this.тыПошёлВ = -1;
      if (!this.кончил) {
         who.подЗемлёй().слушает(who, this.моб);
         who.враги().оглянулся(this.моб);
         this.звук = this.моб.getEyePos();
         this.небоится = ПодЗемлёй.небоится(who, this.моб);
         this.тыГде = this.ты.getPos();
         who.stop();
         who.eyes().смотреть(this.звук, false);
         this.сказал = false;
         this.сказатьВ = this.с + 20 + who.getRandom().nextInt(21);
         McFriend.LOGGER
            .info(
               "Боря: под землёй слышу злого, не вижу — {} в {} бл: {}",
               new Object[]{
                  this.моб.getType().getName().getString(),
                  String.format(Locale.ROOT, "%.1f", this.моб.distanceTo(who)),
                  this.небоится ? "встаю между тобой и звуком" : "жмусь к тебе"
               }
            );
      }
   }

   @Override
   public void tick(BoryaEntity who) {
      if (!this.кончил && this.ты != null) {
         who.eyes().бой(this.небоится ? 10 : 15);
         Gaze.at(who, this.звук);
         boolean пошёл = this.ты.getPos().distanceTo(this.тыГде) > 0.6;
         if (пошёл && this.тыПошёлВ < 0) {
            this.тыПошёлВ = who.age;
         }

         if (!this.сказал && (who.age >= this.сказатьВ || this.тыПошёлВ >= 0 && who.age - this.тыПошёлВ >= 25)) {
            this.сказал = true;
            long рано = who.подЗемлёй().проВидРано(who, this.моб);
            boolean сказано = рано < 0L && ПодЗемлёй.сказатьПроЗлого(who, this.моб, this, false, this.небоится);
            if (сказано) {
               who.подЗемлёй().проВидСказал(who, this.моб);
            }

            McFriend.LOGGER
               .info(
                  "Боря: дослушал — слышно злых, не видных: {}{}",
                  who.враги().слышноНевидных(),
                  сказано ? "" : (рано >= 0L ? ", промолчал: про этот вид говорил " + рано + " с назад" : ", промолчал")
               );
         }

         if (пошёл) {
            if (who.age - this.тыПошёлВ >= 25) {
               this.кончил = true;
            }
         } else {
            if (this.trip < 0 && !this.наМесте && who.age - this.с >= 10) {
               BlockPos место = this.место(who);
               if (место != null && !(who.getPos().distanceTo(Vec3d.ofBottomCenter(место)) <= 0.8)) {
                  who.sendTo(место);
                  this.trip = who.trip();
               } else {
                  this.наМесте = true;
               }
            }
         }
      }
   }

   private BlockPos место(BoryaEntity who) {
      Vec3d т = this.ты.getPos();
      Vec3d кЗвуку = this.звук.subtract(т).multiply(1.0, 0.0, 1.0);
      if (кЗвуку.length() < 0.001) {
         кЗвуку = who.getPos().subtract(т).multiply(1.0, 0.0, 1.0);
      }

      if (кЗвуку.length() < 0.001) {
         return null;
      }

      Vec3d точка = т.add(кЗвуку.normalize().multiply(this.небоится ? 1.5 : -1.2));
      BlockPos ц = BlockPos.ofFloored(точка);
      BlockPos лучшая = null;
      double ближе = Double.MAX_VALUE;

      for (int dx = -1; dx <= 1; dx++) {
         for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
               BlockPos к = ц.add(dx, dy, dz);
               if (!к.equals(this.ты.getBlockPos()) && Terrain.standable(who.getWorld(), к, who.getHeight())) {
                  double даль = Vec3d.ofBottomCenter(к).squaredDistanceTo(точка);
                  if (даль < ближе) {
                     ближе = даль;
                     лучшая = к;
                  }
               }
            }
         }
      }

      return лучшая;
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончил || this.ты == null || !this.ты.isAlive() || this.моб == null || who.age - this.с > 120 || who.враги().видит(this.моб);
   }

   @Override
   public void end(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      if (this.звук != null) {
         Gaze.отпустить(who, this.звук);
      }

      this.моб = null;
      this.ты = null;
      this.trip = -1;
   }
}
