package net.donila.friend.entity;

import java.util.EnumSet;
import net.donila.friend.perception.Eyes;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.Goal.Control;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class MineGoal extends Goal {
   static final double REACH = 3.2;
   private static final int SWING_TICKS = 6;
   private static final int GIVE_UP_TICKS = 100;
   private final FriendEntity friend;
   private BlockPos target;
   private double progress;
   private int walkedTicks;
   private int sinceSwing;

   public MineGoal(FriendEntity friend) {
      this.friend = friend;
      this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
   }

   public boolean canStart() {
      if (!this.friend.hasPickaxe()) {
         return false;
      } else {
         BlockPos wanted = this.friend.getMiningTarget();
         if (wanted == null) {
            return false;
         } else if (!this.friend.canWalkTo(wanted)) {
            this.friend.forgetMiningTarget(wanted);
            return false;
         } else {
            return true;
         }
      }
   }

   public boolean shouldContinue() {
      if (this.target != null && this.friend.hasPickaxe()) {
         return !Eyes.isOre(this.friend.getWorld().getBlockState(this.target)) ? false : this.walkedTicks < 100;
      } else {
         return false;
      }
   }

   public void start() {
      this.target = this.friend.getMiningTarget();
      this.progress = 0.0;
      this.walkedTicks = 0;
      this.sinceSwing = 0;
   }

   public void stop() {
      this.clearCracks();
      if (this.target != null && this.walkedTicks >= 100) {
         this.friend.forgetMiningTarget(this.target);
      }

      this.target = null;
      this.friend.getNavigation().stop();
   }

   public boolean shouldRunEveryTick() {
      return true;
   }

   public void tick() {
      if (this.target != null) {
         Vec3d centre = Vec3d.ofCenter(this.target);
         this.friend.getLookControl().lookAt(centre.x, centre.y, centre.z);
         double distance = this.friend.getEyePos().distanceTo(centre);
         if (distance > 3.2) {
            BlockPos current = this.friend.getMiningTarget();
            if (current != null && !current.equals(this.target)) {
               double toCurrent = this.friend.getEyePos().distanceTo(Vec3d.ofCenter(current));
               if (toCurrent < distance) {
                  this.clearCracks();
                  this.target = current;
                  this.progress = 0.0;
                  this.walkedTicks = 0;
                  this.friend.getNavigation().stop();
                  return;
               }
            }

            this.walkedTicks++;
            this.progress = 0.0;
            this.clearCracks();
            if (this.friend.getNavigation().isNearPathStartPos()) {
               this.friend.forgetMiningTarget(this.target);
               this.target = null;
            } else {
               if (this.friend.getNavigation().isIdle()) {
                  this.friend.getNavigation().startMovingTo(centre.x, centre.y, centre.z, 1.0);
               }
            }
         } else {
            this.friend.getNavigation().stop();
            BlockState state = this.friend.getWorld().getBlockState(this.target);
            if (++this.sinceSwing >= 6) {
               this.sinceSwing = 0;
               this.friend.swingHand(Hand.MAIN_HAND);
               BlockSoundGroup sound = state.getSoundGroup();
               this.friend
                  .getWorld()
                  .playSound(null, this.target, sound.getHitSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
               this.spitChips(state);
            }

            this.progress = this.progress + this.stepFor(state);
            this.friend.getWorld().setBlockBreakingInfo(this.friend.getId(), this.target, Math.min(9, (int)(this.progress * 10.0)));
            if (this.progress >= 1.0) {
               this.friend.getWorld().breakBlock(this.target, true, this.friend);
               this.friend.onMined(this.target);
               this.clearCracks();
               this.target = null;
            }
         }
      }
   }

   private double stepFor(BlockState state) {
      float hardness = state.getHardness(this.friend.getWorld(), this.target);
      if (hardness < 0.0F) {
         return 0.0;
      }

      if (hardness == 0.0F) {
         return 1.0;
      }

      ItemStack tool = this.friend.getEquippedStack(EquipmentSlot.MAINHAND);
      float speed = tool.getMiningSpeedMultiplier(state);
      boolean right = tool.isSuitableFor(state);
      return speed / hardness / (right ? 30.0 : 100.0);
   }

   private void spitChips(BlockState state) {
      if (this.friend.getWorld() instanceof ServerWorld level) {
         Vec3d var7 = Vec3d.ofCenter(this.target);
         Vec3d toFriend = this.friend.getEyePos().subtract(var7);
         Direction face = Direction.getFacing(toFriend.x, toFriend.y, toFriend.z);
         Vec3d spot = var7.add(face.getOffsetX() * 0.55, face.getOffsetY() * 0.55, face.getOffsetZ() * 0.55);
         level.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, state), spot.x, spot.y, spot.z, 6, 0.12, 0.12, 0.12, 0.02);
      }
   }

   private void clearCracks() {
      if (this.target != null) {
         this.friend.getWorld().setBlockBreakingInfo(this.friend.getId(), this.target, -1);
      }
   }

   public static boolean isPickaxe(ItemStack stack) {
      return stack.isIn(ItemTags.PICKAXES);
   }
}
