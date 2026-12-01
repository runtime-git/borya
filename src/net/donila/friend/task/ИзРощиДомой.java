package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

final class ИзРощиДомой {
   static final int ДОЛЬШЕ = 2400;
   static final double ДОШЁЛ = 1.0;
   private int начал;
   private final Посылка посылка = new Посылка();

   void начать(BoryaEntity who) {
      this.начал = who.age;
      this.посылка.сброс();
      McFriend.LOGGER.info("Боря: роща — посадил всё, иду домой");
   }

   boolean тик(ServerWorld мир, BoryaEntity who) {
      HomeMemory.Дом дом = who.дом().дом();
      if (дом == null) {
         return true;
      } else if (!(ЗапасБлоков.отКраяДома(дом, who.getX(), who.getZ()) <= 1.0) && who.age - this.начал <= 2400) {
         BlockPos ц = BlockPos.ofFloored(дом.x(), дом.низ(), дом.z());
         this.посылка.к(who, ц, Vec3d.ofBottomCenter(ц), 2.0);
         return false;
      } else {
         McFriend.LOGGER.info("Боря: роща — {}", who.age - this.начал > 2400 ? "домой не дошёл за 2 минуты" : "дома");
         this.стоп(who);
         return true;
      }
   }

   void стоп(BoryaEntity who) {
      if (this.посылка.идёт(who)) {
         who.stop();
      }
   }
}
