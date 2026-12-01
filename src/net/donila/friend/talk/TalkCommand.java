package net.donila.friend.talk;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class TalkCommand {
   private static final double NEAR = 32.0;

   private TalkCommand() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal("mcfriend")
                     .then(
                        CommandManager.literal("answer")
                           .then(
                              CommandManager.argument("line", LongArgumentType.longArg(1L))
                                 .then(CommandManager.argument("index", IntegerArgumentType.integer(-1)).executes(TalkCommand::answer))
                           )
                     ))
                  .then(CommandManager.literal("talk").executes(TalkCommand::test))
            )
         );
   }

   private static int answer(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
      ServerPlayerEntity player = ((ServerCommandSource)context.getSource()).getPlayerOrThrow();
      Talk.Reply reply = Talk.answer(LongArgumentType.getLong(context, "line"), IntegerArgumentType.getInteger(context, "index"), player);
      player.sendMessage(Text.literal(reply.taken() ? "→ " + reply.text() : "(" + reply.text() + ")").formatted(Formatting.GRAY));
      return reply.taken() ? 1 : 0;
   }

   private static int test(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
      ServerPlayerEntity player = ((ServerCommandSource)context.getSource()).getPlayerOrThrow();
      BoryaEntity who = null;
      double best = 1024.0;

      for (BoryaEntity one : player.getServerWorld().getNonSpectatingEntities(BoryaEntity.class, player.getBoundingBox().expand(32.0))) {
         double distance = one.squaredDistanceTo(player);
         if (distance < best) {
            best = distance;
            who = one;
         }
      }

      if (who == null) {
         player.sendMessage(Text.literal("(Бори рядом нет)").formatted(Formatting.GRAY));
         return 0;
      } else {
         BoryaEntity speaker = who;
         Talk.Line line = Talk.begin(
            speaker,
            player,
            "проверка",
            "Проверка разговора. Выбери ответ или промолчи.",
            List.of("да", "нет", "не знаю"),
            true,
            20,
            speaker.switched("говорить через ЛЛМ"),
            null
         );
         line.then = answer -> player.sendMessage(Text.literal("<" + speaker.getName().getString() + "> понял: «" + answer + "»"));
         return 1;
      }
   }
}
