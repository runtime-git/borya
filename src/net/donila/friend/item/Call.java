package net.donila.friend.item;

import java.util.Comparator;
import java.util.List;
import net.donila.friend.entity.WalkerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item.Settings;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class Call extends Item {
   private static final double SEARCH = 1024.0;
   private static final double ASIDE = 1.0;

   public Call(Settings properties) {
      super(properties);
   }

   public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
      ItemStack held = user.getStackInHand(hand);
      if (world.isClient) {
         return TypedActionResult.success(held);
      }

      List<WalkerEntity> walkers = world.getNonSpectatingEntities(WalkerEntity.class, user.getBoundingBox().expand(1024.0));
      if (walkers.isEmpty()) {
         say(user, "Ходока поблизости нет — может, кусок мира не загружен");
         return TypedActionResult.fail(held);
      }

      walkers.sort(Comparator.comparingDouble(user::squaredDistanceTo));
      WalkerEntity walker = walkers.get(0);
      int away = (int)Math.round(Math.sqrt(user.squaredDistanceTo(walker)));
      if (user.isSneaking()) {
         this.bring(world, user, walker, away);
      } else {
         this.go(world, user, walker, away);
      }

      return TypedActionResult.success(held);
   }

   private void go(World level, PlayerEntity player, WalkerEntity walker, int away) {
      if (player instanceof ServerPlayerEntity server && level instanceof ServerWorld world) {
         double x = walker.getX() + 1.0;
         double z = walker.getZ();
         server.teleport(world, x, walker.getY(), z, server.getYaw(), server.getPitch());
         this.puff(level, walker.getBlockPos());
         this.puff(level, BlockPos.ofFloored(x, walker.getY(), z));
         say(player, "Ты у Ходока (было " + away + " бл)");
      }
   }

   private void bring(World level, PlayerEntity player, WalkerEntity walker, int away) {
      BlockPos where = player.getBlockPos();
      walker.stop();
      walker.requestTeleport(where.getX() + 0.5, where.getY(), where.getZ() + 0.5);
      this.puff(level, where);
      say(player, "Ходок здесь (был в " + away + " бл), приказ снят");
   }

   private void puff(World level, BlockPos where) {
      level.playSound(null, where, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 0.6F, 1.4F);
   }

   private static void say(PlayerEntity player, String text) {
      player.sendMessage(Text.literal("[зов] " + text), true);
   }
}
