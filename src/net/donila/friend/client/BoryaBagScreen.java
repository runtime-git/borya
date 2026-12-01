package net.donila.friend.client;

import net.donila.friend.entity.BoryaBag;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class BoryaBagScreen extends HandledScreen<BoryaBag> {
   private static final Identifier СУНДУК = Identifier.ofVanilla("textures/gui/container/generic_54.png");
   private static final String ПОДПИСЬ = "в руке";
   private static final String БРОНЯ = "броня";
   private static final int ВЛЕВО = 12;
   private static final int ВВЕРХ = 18;
   private static final int ВПРАВО = 28;
   private static final int ВНИЗ = 107;

   public BoryaBagScreen(BoryaBag menu, PlayerInventory твой, Text title) {
      super(menu, твой, title);
      this.backgroundHeight = 204;
      this.playerInventoryTitleY = this.backgroundHeight - 94;
   }

   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      super.render(context, mouseX, mouseY, delta);
      this.drawMouseoverTooltip(context, mouseX, mouseY);
   }

   protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
      int x = (this.width - this.backgroundWidth) / 2;
      int y = (this.height - this.backgroundHeight) / 2;
      int рядов = 5;
      context.drawTexture(СУНДУК, x, y, 0, 0, this.backgroundWidth, рядов * 18 + 17);
      context.drawTexture(СУНДУК, x, y + рядов * 18 + 17, 0, 126, this.backgroundWidth, 96);
      context.fill(x + 7 + 144, y + 17 + 54, x + 7 + 162, y + 17 + 72, -3750202);
      int sx = x + -30;
      int sy = y + 18;
      int л = sx - 12;
      int в = sy - 18;
      int п = sx + 28;
      int н = sy + 107;
      context.fill(л, в, п, н, -16777216);
      context.fill(л + 1, в + 1, п - 1, н - 1, -3750202);
      context.fill(л + 1, в + 1, п - 2, в + 2, -1);
      context.fill(л + 1, в + 1, л + 2, н - 2, -1);
      context.fill(л + 2, н - 2, п - 1, н - 1, -11184811);
      context.fill(п - 2, в + 2, п - 1, н - 1, -11184811);
      context.drawTexture(СУНДУК, sx - 1, sy - 1, 7, 17, 18, 18);

      for (int i = 0; i < 4; i++) {
         context.drawTexture(СУНДУК, sx - 1, y + 48 + i * 18 - 1, 7, 17, 18, 18);
      }
   }

   protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
      super.drawForeground(context, mouseX, mouseY);
      int ширина = this.textRenderer.getWidth("в руке");
      context.drawText(this.textRenderer, "в руке", -22 - ширина / 2, 7, -12566464, false);
      ширина = this.textRenderer.getWidth("броня");
      context.drawText(this.textRenderer, "броня", -22 - ширина / 2, 38, -12566464, false);
   }

   protected boolean isClickOutsideBounds(double mouseX, double mouseY, int left, int top, int button) {
      int sx = left + -30;
      int sy = top + 18;
      boolean наПлашке = mouseX >= sx - 12 && mouseX < sx + 28 && mouseY >= sy - 18 && mouseY < sy + 107;
      return !наПлашке && super.isClickOutsideBounds(mouseX, mouseY, left, top, button);
   }
}
