package net.donila.friend.client;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Отметка;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.EditBoxWidget;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)
public final class MarkScreen extends Screen {
   private static final int ШИРИНА = 360;
   private static final int ВЫСОТА = 80;
   private final int номер;
   private EditBoxWidget поле;
   private String набрано = "";

   private MarkScreen(int номер) {
      super(Text.translatable("mcfriend.mark.title"));
      this.номер = номер;
   }

   public static void открыть(MinecraftClient игра) {
      int номер = Отметка.следующая();
      McFriend.LOGGER.info("ОТМЕТКА {} | ==== нажал клавишу, {} ====", номер, игра.fpsDebugString);
      IntegratedServer сервер = игра.getServer();
      if (сервер != null) {
         сервер.execute(() -> Отметка.снимок(сервер, номер));
      }

      игра.setScreen(new MarkScreen(номер));
   }

   protected void init() {
      if (this.поле != null) {
         this.набрано = this.поле.getText();
      }

      int ширина = Math.min(360, this.width - 40);
      int слева = (this.width - ширина) / 2;
      int сверху = this.height / 2 - 40;
      this.поле = new EditBoxWidget(this.textRenderer, слева, сверху, ширина, 80, Text.empty(), this.title);
      this.поле.setMaxLength(2000);
      this.поле.setText(this.набрано);
      this.addDrawableChild(this.поле);
      this.setInitialFocus(this.поле);
      this.addDrawableChild(
         ButtonWidget.builder(Text.translatable("mcfriend.mark.save"), кнопка -> this.close())
            .dimensions(this.width / 2 - 60, сверху + 80 + 8, 120, 20)
            .build()
      );
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if ((keyCode == 257 || keyCode == 335) && !Screen.hasShiftDown()) {
         this.close();
         return true;
      } else {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   public void close() {
      Отметка.текст(this.номер, this.поле.getText());
      if (this.client != null && this.client.player != null) {
         this.client.player.sendMessage(Text.translatable("mcfriend.mark.saved", new Object[]{this.номер}), false);
      }

      super.close();
   }

   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      super.render(context, mouseX, mouseY, delta);
      int сверху = this.поле.getY();
      List<OrderedText> строки = this.textRenderer.wrapLines(Text.translatable("mcfriend.mark.hint"), Math.min(360, this.width - 40));
      int где = сверху - 8 - строки.size() * (9 + 1);
      context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, где - 9 - 6, 16777215);

      for (OrderedText строка : строки) {
         context.drawCenteredTextWithShadow(this.textRenderer, строка, this.width / 2, где, 12632256);
         где += 9 + 1;
      }
   }
}
