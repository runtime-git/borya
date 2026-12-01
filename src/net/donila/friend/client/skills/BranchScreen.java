package net.donila.friend.client.skills;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.OpenSkills;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.TooltipBackgroundRenderer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;

@Environment(EnvType.CLIENT)
public class BranchScreen extends Screen {
   private static final int ШИР = 370;
   private static final int ВЫС = 244;
   private static final int РАМКА = 9;
   private static final int ШАПКА = 40;
   private static final int КОЛ = 70;
   private static final int ШАГ = 46;
   private static final int КАРТ_Ш = 374;
   private static final int КАРТ_В = 253;
   private static final Identifier КРИТ = Identifier.ofVanilla("textures/particle/critical_hit.png");
   private static final Identifier ВЗМАХ = Identifier.ofVanilla("textures/particle/sweep_3.png");
   private static final Identifier ОПЫТ_ФОН = Identifier.ofVanilla("hud/experience_bar_background");
   private static final Identifier ОПЫТ = Identifier.ofVanilla("hud/experience_bar_progress");
   private final Screen родитель;
   private final Branches.Ветка ветка;
   private static final int ВЫЕЗД = 160;
   private static final int ВОЗВРАТ = 120;
   private static final int ПОДСКАЗКА_МС = 160;
   private static final float РОСТ_ЗНАЧКА = 0.12F;
   private final Map<String, BranchScreen.Ход> ход = new HashMap<>();
   private Branches.Узел под;
   private long подсказкаС;

   public BranchScreen(Screen родитель, Branches.Ветка ветка) {
      super(Text.literal(ветка.название()));
      this.родитель = родитель;
      this.ветка = ветка;
   }

   public void close() {
      this.client.setScreen(this.родитель);
   }

   public boolean shouldPause() {
      return false;
   }

   private Branches.Вид вид(Branches.Узел n) {
      if (n.вид() == Branches.Вид.ПУСТО) {
         return Branches.Вид.ПУСТО;
      } else {
         return OpenSkills.открыт(this.ветка.id(), n.id()) ? Branches.Вид.ЕСТЬ : Branches.Вид.МОЖНО;
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0 && this.под != null && this.вид(this.под) == Branches.Вид.МОЖНО) {
         if (BoryaProgress.взять(this.под.id())) {
            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            SkillSounds.звук(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.22, 1.1);
            SkillSounds.звук(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.5, 1.0);
         } else {
            SkillSounds.звук((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 0.35, 0.7);
         }

         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   private static int цх(Branches.Узел n) {
      return 10 + n.ст() * 70 - 35;
   }

   private static int цу(Branches.Узел n) {
      return 72 + n.ряд() * 46;
   }

   private float масштаб() {
      Window окно = this.client.getWindow();
      return (float)(FightScreen.пикселейНаТочку(окно, 370, 244) / окно.getScaleFactor());
   }

   private BranchScreen.Ход ход(Branches.Узел n) {
      return this.ход.computeIfAbsent(n.id(), id -> new BranchScreen.Ход());
   }

   private static double сПерелётом(double t) {
      double c1 = 1.70158;
      double c3 = c1 + 1.0;
      return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
   }

   private static double плавно(double t) {
      return t * t * (3.0 - 2.0 * t);
   }

   private static int рост(double v) {
      return v > 0.66 ? 2 : (v > 0.2 ? 1 : 0);
   }

   private void навести(Branches.Узел над, long now) {
      for (Branches.Узел n : this.ветка.узлы()) {
         BranchScreen.Ход х = this.ход(n);
         int цель = n == над ? 1 : 0;
         if (х.цель != цель) {
            х.цель = цель;
            х.от = х.v;
            х.t0 = now;
            х.идёт = true;
         }
      }
   }

   private void шаг(long now) {
      for (BranchScreen.Ход х : this.ход.values()) {
         if (х.идёт) {
            double t = Math.min(1.0, (double)(now - х.t0) / (х.цель == 1 ? 160 : 120));
            х.v = х.цель == 1 ? х.от + (1.0 - х.от) * сПерелётом(t) : х.от * (1.0 - плавно(t));
            х.идёт = t < 1.0;
         }
      }
   }

   private Branches.Узел найти(double x, double y) {
      if (this.под != null && Math.hypot(x + 0.5 - цх(this.под), y + 0.5 - цу(this.под)) <= 19.0) {
         return this.под;
      }

      for (Branches.Узел n : this.ветка.узлы()) {
         if (Math.hypot(x + 0.5 - цх(n), y + 0.5 - цу(n)) <= 16.0) {
            return n;
         }
      }

      return null;
   }

   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      this.renderBackground(context, mouseX, mouseY, delta);
      long now = Util.getMeasuringTimeMs();
      float k = this.масштаб();
      Window окно = this.client.getWindow();
      double gs = окно.getScaleFactor();
      double p = k * gs;
      float x0 = (float)(Math.floor((окно.getFramebufferWidth() - 370.0 * p) / 2.0) / gs);
      float y0 = (float)(Math.floor((окно.getFramebufferHeight() - 244.0 * p) / 2.0 + 3.0 * p) / gs);
      Branches.Узел над = this.найти((mouseX - x0) / k, (mouseY - y0) / k);
      if (над != this.под) {
         this.под = над;
         this.навести(над, now);
         if (над != null) {
            SkillSounds.звук((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 0.15, 1.6 * (SkillSounds.разброс() * 0.05 + 1.0));
            this.подсказкаС = now;
         }
      }

      this.шаг(now);
      MatrixStack pose = context.getMatrices();
      pose.push();
      pose.translate(x0, y0, 0.0F);
      pose.scale(k, k, 1.0F);
      RenderSystem.enableBlend();
      context.drawTexture(this.ветка.окно(), -2, -7, 0.0F, 0.0F, 374, 253, 374, 253);
      this.связи(context);

      for (Branches.Узел n : this.ветка.узлы()) {
         this.кружок(context, n, рост(this.ход(n).v));
      }

      List<Branches.Узел> поПорядку = new ArrayList<>(this.ветка.узлы());
      поПорядку.sort((a, b) -> Double.compare(this.ход(a).v, this.ход(b).v));

      for (Branches.Узел n : поПорядку) {
         this.значок(context, n, this.ход(n).v);
      }

      this.опыт(context);
      if (this.под != null) {
         this.подсказка(context, this.под, now, (this.width - x0) / k);
      }

      pose.pop();
   }

   private void связи(DrawContext g) {
      for (int r = 0; r < 4; r++) {
         if (!this.ветка.безСвязей().contains(r)) {
            Branches.Узел пред = null;

            for (int ст = 1; ст <= 5; ст++) {
               Branches.Узел n = this.узел(r, ст);
               if (n != null) {
                  if (пред != null) {
                     int x1 = цх(пред);
                     int x2 = цх(n);
                     int y = цу(n);
                     boolean вкл = this.вид(пред) == Branches.Вид.ЕСТЬ && this.вид(n) == Branches.Вид.ЕСТЬ;
                     g.fill(x1 - 1, y - 1, x2 + 2, y + 2, -956301312);
                     g.fill(x1, y, x2 + 1, y + 1, вкл ? -1 : -8224120);
                  }

                  пред = n;
               }
            }
         }
      }
   }

   private Branches.Узел узел(int ряд, int ст) {
      for (Branches.Узел n : this.ветка.узлы()) {
         if (n.ряд() == ряд && n.ст() == ст) {
            return n;
         }
      }

      return null;
   }

   private void кружок(DrawContext g, Branches.Узел n, int рост) {
      int cx = цх(n);
      int cy = цу(n);
      g.draw();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      g.drawGuiTexture(McFriend.id("skills/branch_shadow"), cx - 26, cy - 24, 52, 52);
      Branches.Вид в = this.вид(n);
      if (в == Branches.Вид.ЕСТЬ) {
         g.drawGuiTexture(McFriend.id("skills/branch_gold_" + рост), cx - 24, cy - 24, 48, 48);
      }

      g.drawGuiTexture(McFriend.id(в == Branches.Вид.ПУСТО ? "skills/branch_empty_" + рост : "skills/borya_3_" + рост), cx - 24, cy - 24, 48, 48);
   }

   private void значок(DrawContext g, Branches.Узел n, double f) {
      if (n.вид() == Branches.Вид.ПУСТО) {
         g.drawText(this.textRenderer, "?", цх(n) - 2, цу(n) - 4, 10132122, true);
      } else {
         float cx = цх(n) + n.sx();
         float cy = цу(n) + n.sy() - (float)Math.max(0.0, f);
         float к = 1.0F + 0.12F * (float)f;
         float кт = 1.0F + 0.04F * (float)f;
         float сдв = 2.0F + (float)Math.max(0.0, f);
         float ал = (float)Math.min(1.0, Math.max(0.0, f * 4.0));
         float тень = 0.6F - 0.1F * (float)Math.max(0.0, f);
         boolean веер = !n.веер().isEmpty() && f > 0.001;
         if (веер) {
            for (Branches.Веер в : n.веер()) {
               this.предмет(g, в.что(), cx + сдв, cy + сдв, кт, в.угол() * (float)f, n.рукX(), n.рукY(), 0.0F, 0.0F, 0.0F, 0.0F, ал * тень);
            }
         }

         this.предмет(g, n.значок(), cx + сдв, cy + сдв, кт, 0.0F, n.рукX(), n.рукY(), 1.0F, 0.0F, 0.0F, 0.0F, тень);
         if (веер) {
            for (Branches.Веер в : n.веер()) {
               this.предмет(g, в.что(), cx, cy, к, в.угол() * (float)f, n.рукX(), n.рукY(), 2.0F, 1.0F, 1.0F, 1.0F, ал);
            }
         }

         if (n.знак() == Branches.Знак.ВЗМАХ) {
            this.поверх(g, ВЗМАХ, cx, cy, к, 0, 0, 16, 32, 3.0F, 0.75F);
         }

         this.предмет(g, n.значок(), cx, cy, к, 0.0F, n.рукX(), n.рукY(), 4.0F, 1.0F, 1.0F, 1.0F, 1.0F);
         if (n.знак() == Branches.Знак.КРИТ) {
            this.поверх(g, КРИТ, cx, cy, к, 8, 0, 8, 8, 400.0F, 1.0F);
         }
      }
   }

   private void предмет(DrawContext g, ItemStack s, float x, float y, float мас, float угол, float px, float py, float z, float r, float gg, float b, float a) {
      MatrixStack pose = g.getMatrices();
      pose.push();
      pose.translate(x + px * мас, y + py * мас, z);
      if (угол != 0.0F) {
         pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(угол));
      }

      pose.translate(-16.0F * мас - px * мас, -16.0F * мас - py * мас, 0.0F);
      pose.scale(2.0F * мас, 2.0F * мас, 1.0F);
      RenderSystem.setShaderColor(r, gg, b, a);
      g.drawItem(s, 0, 0);
      g.draw();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      pose.pop();
   }

   private void поверх(DrawContext g, Identifier tex, float x, float y, float мас, int u, int v, int размер, int текстура, float z, float a) {
      MatrixStack pose = g.getMatrices();
      pose.push();
      pose.translate(x - 16.0F * мас, y - 16.0F * мас, z);
      pose.scale(2.0F * мас, 2.0F * мас, 1.0F);
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, a);
      g.drawTexture(tex, u, v, размер, размер, 0.0F, 0.0F, текстура, текстура, текстура, текстура);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      pose.pop();
   }

   private void опыт(DrawContext g) {
      int ox = 185;
      int oy = 40;
      g.draw();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      g.drawGuiTexture(ОПЫТ_ФОН, ox - 91, oy, 182, 5);
      int пw = (int)Math.floor(182.0F * BoryaProgress.доля());
      if (пw > 0) {
         g.drawGuiTexture(ОПЫТ, 182, 5, 0, 0, ox - 91, oy, пw, 5);
      }

      int очки = BoryaProgress.очки();
      if (очки > 0) {
         String тк = "Очки: " + очки;
         g.drawText(this.textRenderer, тк, 353 - this.textRenderer.getWidth(тк), oy - 2, 8453920, true);
      }

      String ур = String.valueOf(BoryaProgress.заработано());
      int ux = ox - this.textRenderer.getWidth(ур) / 2 + 1;
      int uy = oy - 9;
      g.drawText(this.textRenderer, ур, ux + 1, uy, 0, false);
      g.drawText(this.textRenderer, ур, ux - 1, uy, 0, false);
      g.drawText(this.textRenderer, ур, ux, uy + 1, 0, false);
      g.drawText(this.textRenderer, ур, ux, uy - 1, 0, false);
      g.drawText(this.textRenderer, ур, ux, uy, 8453920, false);
   }

   private String предыдущий(Branches.Узел n) {
      Branches.Узел пред = this.узел(n.ряд(), n.ст() - 1);
      return пред == null ? "" : пред.имя().toLowerCase(Locale.ROOT);
   }

   private List<FightScreen.Строка> строки(Branches.Узел n) {
      if (n.вид() == Branches.Вид.ПУСТО) {
         return List.of(
            new FightScreen.Строка(this.ветка.ряды().get(n.ряд()) + " — ступень " + n.ст(), 16777215),
            new FightScreen.Строка("Что здесь будет — решим.", 11184810)
         );
      }

      FightScreen.Строка как;
      if (this.вид(n) == Branches.Вид.ЕСТЬ) {
         как = new FightScreen.Строка("Взято", 5635925);
      } else if (!BoryaProgress.доступен(n.id())) {
         как = new FightScreen.Строка("Сначала: " + this.предыдущий(n), 9079434);
      } else {
         как = new FightScreen.Строка("Можно взять — нужно очко", 16755200);
         как.хвост = "твое";
         как.хвост2 = ". Нагибайся";
      }

      List<FightScreen.Строка> стр = new ArrayList<>(List.of(new FightScreen.Строка(n.имя(), 16777215), new FightScreen.Строка(n.что(), 11184810)));
      if (Branches.ЗАБАГОВАНЫ.contains(n.id())) {
         стр.add(new FightScreen.Строка("Пока очень забаговано", 16733525));
      }

      if (!n.место()) {
         стр.add(new FightScreen.Строка("Место в древе — не решено", 9079434));
      }

      стр.add(как);
      return стр;
   }

   private void подсказка(DrawContext g, Branches.Узел n, long now, float справа) {
      List<FightScreen.Строка> строки = this.строки(n);
      double τ = now - this.подсказкаС - 6000.0;

      for (FightScreen.Строка s : строки) {
         if (s.хвост != null) {
            s.шире = FightScreen.зажать(τ / 300.0, 0.0, 1.0);
            s.хвостА = плавно(FightScreen.зажать((τ - 300.0) / 2500.0, 0.0, 1.0));
            double τ2 = τ - 7800.0;
            s.шире2 = FightScreen.зажать(τ2 / 300.0, 0.0, 1.0);
            s.хвост2А = плавно(FightScreen.зажать((τ2 - 300.0) / 2500.0, 0.0, 1.0));
         }
      }

      int w = 0;

      for (FightScreen.Строка s : строки) {
         w = Math.max(w, this.ширина(s));
      }

      int h = строки.size() == 1 ? 8 : строки.size() * 10;
      int cx = цх(n);
      int cy = цу(n);
      int ay = cy - 12;
      boolean вправо = cx + 12 + w + 8 <= справа;
      int ox = вправо ? cx + 12 : cx - 12;
      int x = вправо ? ox + 4 : ox - w - 4;
      int y = ay - h - 4;
      double p = Math.min(1.0, (now - this.подсказкаС) / 160.0);
      double м = Math.max(0.0, сПерелётом(p));
      if (!(м < 0.01)) {
         MatrixStack pose = g.getMatrices();
         pose.push();
         pose.translate(ox, ay, 400.0F);
         pose.scale((float)м, (float)м, 1.0F);
         pose.translate(-ox, -ay, 0.0F);
         TooltipBackgroundRenderer.render(g, x, y, w, h, 0);
         int yy = y;

         for (int i = 0; i < строки.size(); i++) {
            FightScreen.Строка s = строки.get(i);
            int c = 0xFF000000 | s.c;
            g.drawText(this.textRenderer, s.t, x, yy, c, true);
            if (s.хвост != null) {
               this.текст(g, s.хвост, x + this.textRenderer.getWidth(s.t) + 4, yy, FightScreen.сАльфой(c, s.хвостА));
            }

            if (s.хвост2 != null && s.хвост2А > 0.0) {
               int x2 = x + this.textRenderer.getWidth(s.t) + 4 + this.textRenderer.getWidth(s.хвост);
               this.текст(g, s.хвост2, x2, yy, FightScreen.сАльфой(c, s.хвост2А));
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)s.хвост2А);
               FightScreen.картинка(
                  g, FightScreen.ТРОЛЛЬ, x2 + this.textRenderer.getWidth(s.хвост2) + 4, yy + 4 - 6.0, FightScreen.КАРТИНКА_Ш, 12.0, 0, 0, 68, 64, 68, 64
               );
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }

            yy += 10 + (i == 0 ? 2 : 0);
         }

         pose.pop();
      }
   }

   private int ширина(FightScreen.Строка s) {
      int w = this.textRenderer.getWidth(s.t);
      if (s.хвост != null && s.шире > 0.0) {
         w += (int)Math.round((4 + this.textRenderer.getWidth(s.хвост)) * s.шире);
      }

      if (s.хвост2 != null && s.шире2 > 0.0) {
         w += (int)Math.round((this.textRenderer.getWidth(s.хвост2) + 4 + FightScreen.КАРТИНКА_Ш) * s.шире2);
      }

      return w;
   }

   private void текст(DrawContext g, String s, int x, int y, int argb) {
      if (argb >>> 24 >= 4) {
         g.drawText(this.textRenderer, s, x, y, argb, true);
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Ход {
      int цель;
      double от;
      double v;
      long t0 = -1L;
      boolean идёт;
   }
}
