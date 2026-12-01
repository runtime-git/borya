package net.donila.friend.move;

import net.donila.friend.item.Чары;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

public final class Breaking {
   private static final double WITH_TOOL = 30.0;
   private static final double WITHOUT_TOOL = 100.0;

   private Breaking() {
   }

   public static double ticks(BlockView level, BlockPos pos, BlockState state, ItemStack tool) {
      return ticks(level, pos, state, tool, 0.0, 1.0, true);
   }

   public static double ticks(BlockView level, BlockPos pos, BlockState state, LivingEntity holder) {
      return ticks(level, pos, state, holder.getMainHandStack(), mining(holder), haste(holder), holder.isOnGround());
   }

   public static double ticksКакНаЗемле(BlockView level, BlockPos pos, BlockState state, LivingEntity holder) {
      return ticks(level, pos, state, holder.getMainHandStack(), mining(holder), haste(holder), true);
   }

   public static double mining(LivingEntity holder) {
      return value(holder, EntityAttributes.PLAYER_MINING_EFFICIENCY, 0.0);
   }

   public static double haste(LivingEntity holder) {
      return value(holder, EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, 1.0);
   }

   private static double value(LivingEntity holder, RegistryEntry<EntityAttribute> what, double fallback) {
      EntityAttributeInstance instance = holder.getAttributeInstance(what);
      return instance == null ? fallback : instance.getValue();
   }

   public static double ticks(BlockView level, BlockPos pos, BlockState state, ItemStack tool, double efficiency, double haste, boolean onGround) {
      if (state.isAir()) {
         return 0.0;
      }

      if (state.getBlock() instanceof FluidBlock) {
         return 1000000.0;
      }

      double hardness = state.getHardness(level, pos);
      if (hardness < 0.0) {
         return 1000000.0;
      }

      if (hardness == 0.0) {
         return 0.0;
      }

      double per = perHardness(state, tool, efficiency, haste, onGround);
      return per >= 1000000.0 ? 1000000.0 : hardness * per;
   }

   public static double perHardness(BlockState state, ItemStack tool, double efficiency, double haste, boolean onGround) {
      double speed = tool.isEmpty() ? 1.0 : tool.getMiningSpeedMultiplier(state);
      if (speed > 1.0) {
         speed += Чары.эффективность(tool);
      }

      speed *= haste;
      if (!onGround) {
         speed /= 5.0;
      }

      return speed <= 0.0 ? 1000000.0 : divisor(state, tool) / speed;
   }

   private static double divisor(BlockState state, ItemStack tool) {
      if (!state.isToolRequired()) {
         return 30.0;
      } else {
         return !tool.isEmpty() && tool.isSuitableFor(state) ? 30.0 : 100.0;
      }
   }

   public static boolean сДобычей(BlockState state, ItemStack tool) {
      return !state.isToolRequired() || !tool.isEmpty() && tool.isSuitableFor(state);
   }

   public static boolean лучшеДляДобычи(boolean сДобычейНовой, double ценаНовой, boolean сДобычейВыбранной, double цена) {
      return сДобычейНовой != сДобычейВыбранной ? сДобычейНовой : ценаНовой < цена;
   }

   public static boolean breakable(BlockView level, BlockPos pos, BlockState state) {
      return !state.isAir() && !(state.getBlock() instanceof FluidBlock) && state.getHardness(level, pos) >= 0.0;
   }
}
