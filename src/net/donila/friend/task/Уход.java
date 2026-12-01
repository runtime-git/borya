package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper.WrapperLookup;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import net.minecraft.world.PersistentState.Type;

public final class Уход extends PersistentState {
   public static final boolean ВКЛЮЧЁН = true;
   static final int ЧАСТИЦ = 320;
   private static final String ИМЯ = "mcfriend_borya_left";
   private static final Type<Уход> FACTORY = new Type(Уход::new, Уход::load, null);
   private boolean ушёл;

   private Уход() {
   }

   private static Уход load(NbtCompound тег, WrapperLookup реестры) {
      Уход у = new Уход();
      у.ушёл = тег.getBoolean("ушёл");
      return у;
   }

   public NbtCompound writeNbt(NbtCompound nbt, WrapperLookup registryLookup) {
      nbt.putBoolean("ушёл", this.ушёл);
      return nbt;
   }

   private static Уход of(MinecraftServer сервер) {
      return (Уход)сервер.getOverworld().getPersistentStateManager().getOrCreate(FACTORY, "mcfriend_borya_left");
   }

   public static boolean ушёл(World мир) {
      return мир instanceof ServerWorld с && of(с.getServer()).ушёл;
   }

   public static void забытьДляПроверки(ServerWorld мир) {
      Уход у = of(мир.getServer());
      у.ушёл = false;
      у.markDirty();
   }

   public static void register() {
      ServerEntityEvents.ENTITY_LOAD.register((Load)(сущность, мир) -> {
         if (сущность instanceof BoryaEntity && ушёл(мир)) {
            McFriend.LOGGER.info("Боря: он ушёл из этого мира навсегда — не появляется");
            сущность.discard();
         }
      });
   }

   static void предупредить(BoryaEntity who, PlayerEntity ты) {
      McFriend.LOGGER.info("Боря: замуровал — ты снова заложил проход: предупреждаю");
      who.bubble().замолчать();
      if (ты != null) {
         who.ворчать(Lines.ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ, Set.of(), ты);
         ты.sendMessage(Text.translatable("mcfriend.walled.warn").formatted(Formatting.RED));
      } else {
         who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ);
      }
   }

   static void сказатьПрощай(BoryaEntity who, PlayerEntity ты) {
      who.bubble().замолчать();
      if (ты != null) {
         who.ворчать(Lines.ЗАМУРОВАН_УХОЖУ, Set.of(), ты);
      } else {
         who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_УХОЖУ);
      }
   }

   static void уйти(BoryaEntity who, ServerWorld мир) {
      if (!who.isRemoved()) {
         Vec3d где = who.getPos();
         мир.spawnParticles(ParticleTypes.PORTAL, где.x, где.y + who.getHeight() * 0.5, где.z, 320, 0.6, who.getHeight() * 0.5, 0.6, 0.8);
         мир.playSound(null, где.x, где.y, где.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.NEUTRAL, 1.0F, 1.0F);
         LightningEntity молния = (LightningEntity)EntityType.LIGHTNING_BOLT.create(мир);
         if (молния != null) {
            молния.refreshPositionAfterTeleport(где.x, где.y, где.z);
            мир.spawnEntity(молния);
         }

         for (ServerPlayerEntity игрок : мир.getServer().getPlayerManager().getPlayerList()) {
            игрок.sendMessage(Text.translatable("mcfriend.walled.left").formatted(Formatting.RED));
         }

         Уход у = of(мир.getServer());
         у.ушёл = true;
         у.markDirty();
         McFriend.LOGGER.info("Боря: ушёл из этого мира навсегда, у {} {} {}", new Object[]{Math.round(где.x), Math.round(где.y), Math.round(где.z)});
         who.discard();
      }
   }
}
