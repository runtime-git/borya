package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.debug.PathReport;
import net.donila.friend.mind.Mind;
import net.donila.friend.mind.Prompt;
import net.donila.friend.mind.Settings;
import net.donila.friend.perception.Descriptions;
import net.donila.friend.perception.Eyes;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.attribute.DefaultAttributeContainer.Builder;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class FriendEntity extends PathAwareEntity {
   private static final int LOOK_INTERVAL = 5;
   private final Set<Block> known = new HashSet<>();
   private final Mind mind = new Mind();
   private int sinceLastLook = 0;
   private boolean staying = false;
   private final SimpleInventory bag = new SimpleInventory(27);
   private boolean lookRequested = false;
   private BlockPos miningTarget;
   private final Set<BlockPos> spotted = new HashSet<>();
   private static final double FORGET_DISTANCE = 24.0;
   private final Set<BlockPos> shelved = new HashSet<>();
   private static final int RECHECK_PER_LOOK = 3;
   private static final int SWING_DURATION = 6;
   private Vec3d lastSpot;
   private int stillTicks;
   private int stuckReports;
   private static final int REPORT_INTERVAL = 10;
   private static final double REPORT_RANGE = 64.0;
   private int sinceReport;
   private static final String SEP = System.lineSeparator() + "  ";
   private int sinceExplain;
   private String lastExplained = "";

   public FriendEntity(EntityType<? extends PathAwareEntity> type, World level) {
      super(type, level);
      this.setCanPickUpLoot(true);
   }

   protected void initGoals() {
      this.goalSelector.add(0, new SwimGoal(this));
      this.goalSelector.add(1, new EscapeDangerGoal(this, 1.5));
      this.goalSelector.add(2, new PickUpGoal(this));
      this.goalSelector.add(3, new MineGoal(this));
      this.goalSelector.add(4, new SearchGoal(this) {
         @Override
         public boolean canStart() {
            return !FriendEntity.this.staying && super.canStart();
         }
      });
      this.goalSelector.add(5, new WanderAroundFarGoal(this, 1.0) {
         public boolean canStart() {
            return !FriendEntity.this.staying && !FriendEntity.this.isWorking() && super.canStart();
         }
      });
      this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
      this.goalSelector.add(7, new LookAroundGoal(this));
   }

   protected ActionResult interactMob(PlayerEntity player, Hand hand) {
      if (!this.getWorld().isClient()) {
         ItemStack offered = player.getStackInHand(hand);
         if (MineGoal.isPickaxe(offered)) {
            ItemStack had = this.getEquippedStack(EquipmentSlot.MAINHAND);
            this.equipStack(EquipmentSlot.MAINHAND, offered.copyWithCount(1));
            offered.decrement(1);
            if (!had.isEmpty()) {
               this.dropStack(had);
            }

            player.sendMessage(Text.literal("<Друг> Дай сюда. Я попробую этой штукой."));
            return ActionResult.SUCCESS;
         }

         this.staying = !this.staying;
         this.getNavigation().stop();
         player.sendMessage(Text.literal(this.staying ? "<Друг> Хорошо, стою здесь." : "<Друг> Ладно, пойду побродить."));
      }

      return ActionResult.success(this.getWorld().isClient());
   }

   public boolean canImmediatelyDespawn(double distanceSquared) {
      return false;
   }

   public void tick() {
      super.tick();
      if (this.handSwinging) {
         this.handSwingTicks++;
         if (this.handSwingTicks >= 6) {
            this.handSwingTicks = 0;
            this.handSwinging = false;
         }
      } else {
         this.handSwingTicks = 0;
      }

      this.handSwingProgress = this.handSwingTicks / 6.0F;
   }

   private void watchForFreeze() {
      Vec3d here = this.getPos();
      if (this.lastSpot != null && here.squaredDistanceTo(this.lastSpot) < 0.01) {
         this.stillTicks++;
      } else {
         this.stillTicks = 0;
      }

      this.lastSpot = here;
      if (this.stillTicks >= 60 && this.stillTicks % 60 == 0 && this.stuckReports <= 12) {
         this.stuckReports++;
         StringBuilder running = new StringBuilder();

         for (PrioritizedGoal w : this.goalSelector.getGoals()) {
            if (w.isRunning()) {
               running.append(w.getGoal().getClass().getSimpleName()).append('(').append(w.getPriority()).append(") ");
            }
         }

         String mine = this.miningTarget == null
            ? "нет"
            : this.miningTarget.toShortString()
               + " дист="
               + String.format("%.1f", this.getEyePos().distanceTo(Vec3d.ofCenter(this.miningTarget)))
               + " путь="
               + this.canWalkTo(this.miningTarget);
         McFriend.LOGGER
            .info(
               "ЗАЛИП {}с | цели: {}| руда: {} | навигация: done={} stuck={} цель={} | отложено={}",
               new Object[]{
                  this.stillTicks / 20,
                  running,
                  mine,
                  this.getNavigation().isIdle(),
                  this.getNavigation().isNearPathStartPos(),
                  this.getNavigation().getTargetPos(),
                  this.shelved.size()
               }
            );
      }
   }

   private void reportPaths() {
      if (Settings.get().showPaths && ++this.sinceReport >= 10) {
         this.sinceReport = 0;
         if (this.getWorld() instanceof ServerWorld server) {
            BlockPos var12 = null;
            double best = Double.MAX_VALUE;

            for (BlockPos pos : this.shelved) {
               double d = this.squaredDistanceTo(Vec3d.ofCenter(pos));
               if (d < best) {
                  best = d;
                  var12 = pos;
               }
            }

            Path deadEnd = var12 == null ? null : this.getNavigation().findPathTo(var12, 0);
            Path walking = this.getNavigation().getCurrentPath();
            List<BlockPos> rejected = new ArrayList<>(this.shelved);
            List<BlockPos> queued = new ArrayList<>();

            for (BlockPos pos : this.spotted) {
               if (!this.shelved.contains(pos) && !pos.equals(this.miningTarget)) {
                  queued.add(pos);
               }
            }

            PathReport report = new PathReport(
               this.getId(),
               PathReport.pointsOf(walking),
               walking == null ? 0 : walking.getCurrentNodeIndex(),
               PathReport.pointsOf(deadEnd),
               this.miningTarget,
               rejected,
               queued
            );

            for (ServerPlayerEntity player : server.getPlayers()) {
               if (player.squaredDistanceTo(this) < 4096.0) {
                  ServerPlayNetworking.send(player, report);
               }
            }
         }
      }
   }

   protected void mobTick() {
      super.mobTick();
      this.watchForFreeze();
      this.reportPaths();
      PlayerEntity nearby = this.getWorld().getClosestPlayer(this, Settings.get().hearingRange);
      String answer = this.mind.take();
      if (answer != null && nearby != null) {
         this.speak(nearby, answer);
      }

      if (++this.sinceLastLook >= 5 || this.lookRequested) {
         this.sinceLastLook = 0;
         this.lookRequested = false;
         Eyes.Sighting fresh = null;
         List<Eyes.Sighting> seen = Eyes.look(this);

         for (Eyes.Sighting sighting : seen) {
            this.spotted.add(sighting.pos());
            if (!this.known.contains(sighting.block()) && (fresh == null || sighting.distance() < fresh.distance())) {
               fresh = sighting;
            }
         }

         this.miningTarget = this.pickMiningTarget();
         this.explain(seen, this.miningTarget);
         if (fresh != null && nearby != null && !this.mind.isThinking()) {
            if (Settings.get().enabled) {
               this.known.add(fresh.block());
               boolean bright = this.getWorld().getLightLevel(this.getBlockPos()) >= 8;
               String situation = Prompt.noticed(fresh, bright);
               if (!this.mind.ask(nearby.getName().getString(), null, situation)) {
                  this.speak(nearby, "Слушай, тут " + Descriptions.of(fresh.block()) + ". Что это?");
               }
            }
         }
      }
   }

   public boolean canGather(ItemStack stack) {
      return this.bag.canInsert(stack);
   }

   public void collect(ItemEntity item) {
      this.loot(item);
   }

   protected void loot(ItemEntity item) {
      ItemStack stack = item.getStack();
      ItemStack left = this.bag.addStack(stack.copy());
      if (left.getCount() != stack.getCount()) {
         this.triggerItemPickedUpByEntityCriteria(item);
         this.sendPickup(item, stack.getCount() - left.getCount());
         this.playSound(SoundEvents.ENTITY_ITEM_PICKUP, 0.2F, 1.6F);
         if (left.isEmpty()) {
            item.discard();
         } else {
            item.setStack(left);
         }
      }
   }

   public SimpleInventory getBag() {
      return this.bag;
   }

   public void writeCustomDataToNbt(NbtCompound nbt) {
      super.writeCustomDataToNbt(nbt);
      nbt.put("Bag", this.bag.toNbtList(this.getRegistryManager()));
   }

   public void readCustomDataFromNbt(NbtCompound nbt) {
      super.readCustomDataFromNbt(nbt);
      this.bag.readNbtList(nbt.getList("Bag", 10), this.getRegistryManager());
   }

   public void requestLook() {
      this.lookRequested = true;
   }

   public boolean isWorking() {
      return this.hasPickaxe();
   }

   public boolean hasPickaxe() {
      return MineGoal.isPickaxe(this.getEquippedStack(EquipmentSlot.MAINHAND));
   }

   public BlockPos getMiningTarget() {
      return this.miningTarget;
   }

   private BlockPos pickMiningTarget() {
      this.spotted.removeIf(posx -> !Eyes.isOre(this.getWorld().getBlockState(posx)) || this.squaredDistanceTo(Vec3d.ofCenter(posx)) > 576.0);
      this.shelved.retainAll(this.spotted);
      List<BlockPos> candidates = new ArrayList<>(this.spotted);
      candidates.sort(Comparator.comparingDouble(p -> this.squaredDistanceTo(Vec3d.ofCenter(p))));
      int rechecked = 0;
      Iterator var3 = candidates.iterator();

      BlockPos pos;
      while (true) {
         if (!var3.hasNext()) {
            return null;
         }

         pos = (BlockPos)var3.next();
         if (!this.shelved.contains(pos)) {
            break;
         }

         if (rechecked < 3) {
            rechecked++;
            if (this.canWalkTo(pos)) {
               this.shelved.remove(pos);
               break;
            }
         }
      }

      return pos;
   }

   public Set<BlockPos> getSpotted() {
      return this.spotted;
   }

   public boolean isShelved(BlockPos pos) {
      return this.shelved.contains(pos);
   }

   public void forgetMiningTarget(BlockPos pos) {
      if (pos != null) {
         this.shelved.add(pos.toImmutable());
      }

      this.miningTarget = null;
   }

   public void onMined(BlockPos pos) {
      this.shelved.remove(pos);
      this.spotted.remove(pos);
      this.miningTarget = null;
   }

   public boolean canWalkTo(BlockPos pos) {
      if (this.getEyePos().distanceTo(Vec3d.ofCenter(pos)) <= 3.2) {
         return true;
      }

      Path path = this.getNavigation().findPathTo(pos, 1);
      return path != null && path.reachesTarget();
   }

   private void explain(List<Eyes.Sighting> seen, BlockPos chosen) {
      if (Settings.get().explain && ++this.sinceExplain >= 20) {
         this.sinceExplain = 0;
         if (seen.isEmpty()) {
            this.lastExplained = "";
         } else {
            StringBuilder sb = new StringBuilder();
            if (!this.hasPickaxe()) {
               sb.append("нет кирки — не копает вообще. ");
            }

            for (Eyes.Sighting s : seen) {
               String name = Registries.BLOCK.getId(s.block()).getPath();
               sb.append(SEP)
                  .append(name)
                  .append(' ')
                  .append(s.pos().toShortString())
                  .append(" в ")
                  .append(String.format("%.1f", s.distance()))
                  .append(" бл — ");
               if (this.shelved.contains(s.pos())) {
                  sb.append("ОТЛОЖЕНА: дороги не было, жду появления");
               } else if (!this.canWalkTo(s.pos())) {
                  sb.append("НЕ ДОЙТИ: путь не строится");
               } else if (s.pos().equals(chosen)) {
                  sb.append("ЦЕЛЬ — иду копать");
               } else {
                  sb.append("годна, но есть ближе");
               }
            }

            String text = sb.toString();
            if (!text.equals(this.lastExplained)) {
               this.lastExplained = text;
               McFriend.LOGGER.info("ВИЖУ РУДУ: {}", text);
            }
         }
      }
   }

   private void speak(PlayerEntity listener, String line) {
      listener.sendMessage(Text.literal("<Друг> " + line));
   }

   public static Builder createAttributes() {
      return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25);
   }
}
