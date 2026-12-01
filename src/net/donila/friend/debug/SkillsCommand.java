package net.donila.friend.debug;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class SkillsCommand {
   private SkillsCommand() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal("навыки")
                           .requires(кто -> кто.hasPermissionLevel(2)))
                        .then(
                           ((LiteralArgumentBuilder)CommandManager.literal("уровень").executes(c -> уровни((ServerCommandSource)c.getSource(), 1)))
                              .then(
                                 CommandManager.argument("сколько", IntegerArgumentType.integer(1, 100))
                                    .executes(c -> уровни((ServerCommandSource)c.getSource(), IntegerArgumentType.getInteger(c, "сколько")))
                              )
                        ))
                     .then(CommandManager.literal("сброс").executes(c -> {
                        FightProgress.сброс();
                        return сказать((ServerCommandSource)c.getSource());
                     })))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal("шахта")
                              .then(
                                 ((LiteralArgumentBuilder)CommandManager.literal("уровень").executes(c -> уровниШахты((ServerCommandSource)c.getSource(), 1)))
                                    .then(
                                       CommandManager.argument("сколько", IntegerArgumentType.integer(1, 100))
                                          .executes(c -> уровниШахты((ServerCommandSource)c.getSource(), IntegerArgumentType.getInteger(c, "сколько")))
                                    )
                              ))
                           .then(CommandManager.literal("опыт").then(CommandManager.argument("сколько", IntegerArgumentType.integer(1, 100000)).executes(c -> {
                              MineProgress.добавитьОпыт(IntegerArgumentType.getInteger(c, "сколько"));
                              return сказатьШахта((ServerCommandSource)c.getSource());
                           }))))
                        .then(CommandManager.literal("сброс").executes(c -> {
                           MineProgress.сброс();
                           return сказатьШахта((ServerCommandSource)c.getSource());
                        }))
                  )
            )
         );
   }

   private static int уровни(ServerCommandSource откуда, int сколько) {
      for (int i = 0; i < сколько; i++) {
         FightProgress.плюсУровень();
      }

      return сказать(откуда);
   }

   private static int сказать(ServerCommandSource откуда) {
      откуда.sendFeedback(() -> Text.literal("Бой: уровень " + FightProgress.уровень() + ", очков " + FightProgress.очки()), false);
      return 1;
   }

   private static int уровниШахты(ServerCommandSource откуда, int сколько) {
      for (int i = 0; i < сколько; i++) {
         MineProgress.плюсУровень();
      }

      return сказатьШахта(откуда);
   }

   private static int сказатьШахта(ServerCommandSource откуда) {
      откуда.sendFeedback(
         () -> Text.literal(
            "Шахта: уровень "
               + MineProgress.уровень()
               + ", очков "
               + MineProgress.очки()
               + ", опыт "
               + MineProgress.опыт()
               + " из "
               + MineProgress.нужноОпыта()
         ),
         false
      );
      return 1;
   }
}
