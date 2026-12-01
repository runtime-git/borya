package net.donila.friend.home;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Sleep;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.TypeFilter;

public final class NightSkip {
   static final int НАДПИСЬ_КАЖДЫЕ = 20;
   public static final String ИДЁТ = "mcfriend.sleep.borya_going";
   public static final String ЗАСЫПАЕТ = "mcfriend.sleep.borya_falling_asleep";
   public static final String ЗЛИТСЯ = "mcfriend.sleep.borya_angry";
   public static final String НЕ_НАШЁЛ = "mcfriend.sleep.borya_no_bed";
   public static volatile String надпись;
   public static volatile long надписьКогда = -1L;

   private NightSkip() {
   }

   public static boolean можно(ServerWorld мир) {
      List<? extends BoryaEntity> бори = мир.getEntitiesByType(TypeFilter.instanceOf(BoryaEntity.class), LivingEntity::isAlive);
      if (бори.isEmpty()) {
         return true;
      }

      boolean спятВсе = true;

      for (BoryaEntity боря : бори) {
         if (!Sleep.спитДолго(боря) && !боря.вОбмороке()) {
            спятВсе = false;
         }
      }

      if (спятВсе) {
         return true;
      }

      if (мир.getTime() % 20L == 0L) {
         boolean ненашёл = false;
         boolean идёт = false;
         boolean злится = false;

         for (BoryaEntity боря : бори) {
            if (!Sleep.спитДолго(боря) && !боря.isSleeping() && !боря.вОбмороке()) {
               if (мир.getTime() < боря.обиделсяДо()) {
                  злится = true;
               } else {
                  боря.кровать().проверить(боря);
                  if (Sleep.идётСпать(боря)) {
                     идёт = true;
                  } else {
                     ненашёл = true;
                  }
               }
            }
         }

         String ключ = злится
            ? "mcfriend.sleep.borya_angry"
            : (ненашёл ? "mcfriend.sleep.borya_no_bed" : (идёт ? "mcfriend.sleep.borya_going" : "mcfriend.sleep.borya_falling_asleep"));
         Text текст = Text.translatable(ключ);

         for (ServerPlayerEntity игрок : мир.getPlayers()) {
            if (игрок.isSleeping()) {
               игрок.sendMessage(текст, true);
            }
         }

         надпись = ключ;
         надписьКогда = мир.getTime();
      }

      return false;
   }
}
