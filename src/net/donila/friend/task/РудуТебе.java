package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class РудуТебе implements Task {
   static final int RANK = 12;
   static final double БЛИЖЕ = 2.5;
   static final int ДОЛЬШЕ = 300;
   static final long ПРОСЬБА_ЖИВЁТ = 600L;
   private PlayerEntity ты;
   private int с;
   private final Посылка посылка = new Посылка();
   private int trip = -1;
   private boolean кончил;

   @Override
   public String name() {
      return "отдаёт свою руду";
   }

   @Override
   public String doing() {
      return "несёт тебе свою руду";
   }

   @Override
   public int rank() {
      return 12;
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      }

      Кирка к = who.кирка();
      return к.рудуТебеВ >= 0L && who.getWorld().getTime() - к.рудуТебеВ <= 600L && !who.isSleeping() && !who.вОбмороке() && к.рудуТебе(who) != null;
   }

   @Override
   public void begin(BoryaEntity who) {
      this.ты = who.кирка().рудуТебе(who);
      this.с = who.age;
      this.посылка.сброс();
      this.trip = -1;
      this.кончил = this.ты == null || who.кирка().своя(who).isEmpty();
      who.кирка().рудуТебеВ = -1L;
      if (!this.кончил) {
         McFriend.LOGGER.info("Боря: «Отдай мне руду» — несу тебе свою руду: {}", who.кирка().своя(who));
      }
   }

   @Override
   public void tick(BoryaEntity who) {
      if (!this.кончил && this.ты != null) {
         boolean долго = who.age - this.с > 300;
         if (!(who.distanceTo(this.ты) <= 2.5) && (!долго || !(who.distanceTo(this.ты) <= 5.0))) {
            if (долго) {
               McFriend.LOGGER.info("Боря: «Отдай мне руду» — до тебя не дошёл, руда пока у меня");
               this.кончил = true;
            } else {
               if (this.посылка.пора(who, this.ты.getPos(), 2.0)) {
                  BlockPos к = Spots.near(who.getWorld(), Spots.of(who.getWorld()), this.ты.getBlockPos(), 1, 2, 2, 2, who.getBlockPos(), who.getHeight());
                  this.посылка.кТебе(who, к != null ? к : this.ты.getBlockPos(), this.ты.getPos(), 2.0);
                  this.trip = who.trip();
               }
            }
         } else {
            who.stop();
            Gaze.at(who, this.ты.getEyePos());
            this.кинуть(who);
            this.кончил = true;
         }
      }
   }

   private void кинуть(BoryaEntity who) {
      Кирка к = who.кирка();
      int кинул = 0;
      Map<Item, Integer> отдаёт = new LinkedHashMap<>(к.своя(who));
      int себе = ЖелезныеВещи.оставитьСебе(who, отдаёт);

      for (Entry<Item, Integer> е : отдаёт.entrySet()) {
         int осталось = е.getValue();

         while (осталось > 0) {
            ItemStack взял = Toss.take(who.bag(), new ItemStack((ItemConvertible)е.getKey()), Math.min(осталось, е.getKey().getMaxCount()));
            if (взял.isEmpty()) {
               break;
            }

            осталось -= взял.getCount();
            кинул += взял.getCount();
            к.отдал(е.getKey(), взял.getCount());
            Toss.подНоги(who, взял, this.ты.getPos());
         }
      }

      if (кинул > 0) {
         Remark.сказать(who, Lines.ШАХТА_ОТДАЛ_РУДУ, null);
      }

      if (себе > 0) {
         Remark.сказать(who, Lines.ШАХТА_ОСТАВИЛ_СЕБЕ, null);
      }

      McFriend.LOGGER.info("Боря: «Отдай мне руду» — кинул тебе {} шт., себе оставил {}", кинул, себе);
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончил || this.ты == null || !this.ты.isAlive();
   }

   @Override
   public void end(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      Gaze.отпустить(who, this.ты != null ? this.ты.getEyePos() : null);
      this.ты = null;
      this.trip = -1;
   }

   public static void нажал(BoryaEntity who, PlayerEntity ты) {
      if (who.getWorld() instanceof ServerWorld мир) {
         who.кирка().рудуТебеВ = мир.getTime();
         who.кирка().рудуТебеКому = ты.getUuid();
      }
   }
}
