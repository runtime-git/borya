package net.donila.friend.debug;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Comparator;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.poi.PointOfInterestTypes;

public final class VillagerInBed {
   private static final double БОРЯ_БЛИЖЕ = 64.0;
   private static final double ПРИЦЕЛ = 6.0;

   private VillagerInBed() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal("житель").requires(кто -> кто.hasPermissionLevel(2)))
                  .executes(c -> положить((ServerCommandSource)c.getSource()))
            )
         );
   }

   private static int положить(ServerCommandSource откуда) throws CommandSyntaxException {
      ServerPlayerEntity ты = откуда.getPlayerOrThrow();
      ServerWorld мир = ты.getServerWorld();
      BlockPos кровать = подПрицелом(мир, ты);
      boolean смотришь = кровать != null;
      if (кровать == null) {
         BoryaEntity боря = мир.getEntitiesByClass(BoryaEntity.class, ты.getBoundingBox().expand(64.0), LivingEntity::isAlive)
            .stream()
            .min(Comparator.comparingDouble(ты::squaredDistanceTo))
            .orElse(null);
         if (боря == null) {
            откуда.sendError(Text.literal("Бори рядом нет (или посмотри на кровать)"));
            return 0;
         }

         кровать = боря.кровать().где();
         if (кровать == null) {
            откуда.sendError(Text.literal("У Бори нет своей кровати — назначь колесом «Это твоя кровать» или посмотри на кровать"));
            return 0;
         }
      }

      BlockState s = мир.getBlockState(кровать);
      if (s.getBlock() instanceof BedBlock && !(Boolean)s.get(BedBlock.OCCUPIED)) {
         VillagerEntity житель = (VillagerEntity)EntityType.VILLAGER.create(мир);
         if (житель == null) {
            return 0;
         }

         житель.refreshPositionAndAngles(кровать.getX() + 0.5, кровать.getY(), кровать.getZ() + 0.5, 0.0F, 0.0F);
         мир.spawnEntity(житель);
         BlockPos место = кровать;
         мир.getPointOfInterestStorage().getPosition(тип -> тип.matchesKey(PointOfInterestTypes.HOME), (тип, где) -> где.equals(место), место, 1);
         житель.getBrain().remember(MemoryModuleType.HOME, GlobalPos.create(мир.getRegistryKey(), кровать));
         житель.sleep(кровать);
         McFriend.LOGGER.info("Боря: /житель — житель лёг в {} {}", смотришь ? "кровать под прицелом" : "кровать Бори", кровать.toShortString());
         откуда.sendFeedback(() -> Text.literal(смотришь ? "Житель лёг в эту кровать." : "Житель лёг в кровать Бори. Ночью Боря придёт и прогонит его."), false);
         return 1;
      } else {
         откуда.sendError(Text.literal(смотришь ? "Эта кровать занята" : "Кровать Бори занята или её нет"));
         return 0;
      }
   }

   private static BlockPos подПрицелом(ServerWorld мир, ServerPlayerEntity ты) {
      if (ты.raycast(6.0, 1.0F, false) instanceof BlockHitResult попал && попал.getType() == Type.BLOCK) {
         BlockPos где = попал.getBlockPos();
         BlockState s = мир.getBlockState(где);
         if (!(s.getBlock() instanceof BedBlock)) {
            return null;
         } else {
            return s.get(BedBlock.PART) == BedPart.HEAD ? где : где.offset((Direction)s.get(BedBlock.FACING));
         }
      } else {
         return null;
      }
   }
}
