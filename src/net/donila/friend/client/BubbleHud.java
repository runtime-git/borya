package net.donila.friend.client;

import java.util.List;
import net.donila.friend.client.mixin.GuiTexts;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Speaks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class BubbleHud {
   private static BubbleHud.Где где = BubbleHud.Где.НАД_ИНВЕНТАРЁМ;
   private static final double ДАЛЕКО = 24.0;
   private static final double МИМО = 40.0;
   private static final int НАД_НИЗОМ = 62;
   private static final int ШИРИНА = 220;
   private static final int БЕЛЫЙ = -1;
   private static final int ФОН = Integer.MIN_VALUE;
   private static double поднята;
   private static long поднятаВ;

   private BubbleHud() {
   }

   public static BubbleHud.Где где() {
      return где;
   }

   public static void где(BubbleHud.Где выбор) {
      где = выбор;
   }

   public static boolean надГоловой() {
      return где != BubbleHud.Где.НАД_ИНВЕНТАРЁМ;
   }

   public static void draw(DrawContext холст) {
      MinecraftClient игра = MinecraftClient.getInstance();
      if (игра.player != null && игра.world != null && !игра.options.hudHidden) {
         Entity говорящий = найти(игра.player);
         if (говорящий != null) {
            String текст = ((Speaks)говорящий).bubble().текст();
            TextRenderer шрифт = игра.textRenderer;
            List<OrderedText> строки = шрифт.wrapLines(Text.literal(текст), 220);
            if (!строки.isEmpty()) {
               int середина = холст.getScaledWindowWidth() / 2;
               int низ = холст.getScaledWindowHeight() - 62 - (int)Math.round(подъём(игра, холст.getScaledWindowHeight(), 9));

               for (int i = строки.size() - 1; i >= 0; i--) {
                  OrderedText строка = строки.get(i);
                  int ширина = шрифт.getWidth(строка);
                  int x = середина - ширина / 2;
                  int y = низ - (строки.size() - 1 - i) * (9 + 2);
                  холст.fill(x - 3, y - 2, x + ширина + 3, y + 9, Integer.MIN_VALUE);
                  холст.drawText(шрифт, строка, x, y, -1, true);
               }
            }
         }
      }
   }

   private static double подъём(MinecraftClient игра, int высота, int строка) {
      double нужно = 0.0;
      int верх = высота - 62 - 2;
      int низПлашки = высота - 62 + строка;
      GuiTexts гуи = (GuiTexts)игра.inGameHud;
      if (гуи.mcfriend$таймерИмени() > 0 && !гуи.mcfriend$предметИмени().isEmpty()) {
         int имя = высота - 59 + (игра.interactionManager != null && !игра.interactionManager.hasStatusBars() ? 14 : 0);
         if (низПлашки > имя - 3 && верх < имя + строка + 2) {
            нужно = Math.max(нужно, низПлашки - (имя - 3));
         }
      }

      if (гуи.mcfriend$таймерСтроки() > 0) {
         int строкаДействия = высота - 68 - 4;
         if (низПлашки - нужно > строкаДействия - 4 && верх - нужно < строкаДействия + строка + 2) {
            нужно = низПлашки - (строкаДействия - 4);
         }
      }

      long сейчас = Util.getMeasuringTimeMs();
      double шаг = Math.min(1.0, (сейчас - поднятаВ) / 1000.0);
      поднятаВ = сейчас;
      поднята = поднята + (нужно - поднята) * (1.0 - Math.exp(-шаг / 0.08));
      if (Math.abs(нужно - поднята) < 0.3) {
         поднята = нужно;
      }

      return поднята;
   }

   private static Entity найти(PlayerEntity игрок) {
      Entity лучший = null;
      double ближе = 576.0;

      for (Entity рядом : игрок.getWorld().getOtherEntities(игрок, игрок.getBoundingBox().expand(24.0))) {
         if (рядом instanceof Speaks говорит && рядом instanceof LivingEntity) {
            Bubble облако = говорит.bubble();
            String текст = облако.текст();
            if (текст != null && !текст.isEmpty() && (где != BubbleHud.Где.НАД_ГОЛОВОЙ || !смотрит(игрок, рядом))) {
               double даль = игрок.squaredDistanceTo(рядом);
               if (даль < ближе) {
                  ближе = даль;
                  лучший = рядом;
               }
            }
         }
      }

      return лучший;
   }

   private static boolean смотрит(PlayerEntity игрок, Entity кто) {
      Vec3d куда = игрок.getRotationVec(1.0F).normalize();
      Vec3d туда = кто.getEyePos().subtract(игрок.getEyePos());
      double длина = туда.length();
      if (длина < 1.0E-4) {
         return true;
      }

      double косинус = куда.dotProduct(туда.multiply(1.0 / длина));
      double угол = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, косинус))));
      return угол > 40.0 ? false : игрок.canSee(кто);
   }

   @Environment(EnvType.CLIENT)
   public enum Где {
      НАД_ГОЛОВОЙ,
      НАД_ИНВЕНТАРЁМ,
      И_ТАМ_И_ТАМ;
   }
}
