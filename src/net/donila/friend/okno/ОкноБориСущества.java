package net.donila.friend.okno;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mixin.SynchedEntityDataAccess;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker.Entry;
import net.minecraft.entity.data.DataTracker.SerializedEntry;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;

public record ОкноБориСущества(List<ОкноБориСущества.Существо> кто) implements CustomPayload {
   public static final Id<ОкноБориСущества> TYPE = new Id(McFriend.id("borya_window_beings"));
   public static final PacketCodec<RegistryByteBuf, ОкноБориСущества> CODEC = PacketCodec.ofStatic(ОкноБориСущества::записать, ОкноБориСущества::прочитать);
   public static final double ВОКРУГ = 30.0;
   public static final int НЕ_БОЛЬШЕ = 48;
   private static final int КОНЕЦ = 255;

   public static ОкноБориСущества из(BoryaEntity боря) {
      Box где = боря.getBoundingBox().expand(30.0);
      List<Entity> рядом = боря.getWorld()
         .getOtherEntities(
            боря,
            где,
            ex -> !ex.isRemoved()
               && !ex.isSpectator()
               && ex.getType() != EntityType.MARKER
               && ex.getType() != EntityType.INTERACTION
               && ex.getType() != EntityType.AREA_EFFECT_CLOUD
               && МирВокругБори.видноБоре(боря, ex.getX(), ex.getY() + 0.1, ex.getZ())
         );
      рядом.sort(Comparator.<Entity>comparingInt(ex -> ex instanceof LivingEntity ? 0 : 1).thenComparingDouble(боря::squaredDistanceTo));
      List<ОкноБориСущества.Существо> кто = new ArrayList<>();

      for (Entity e : рядом.subList(0, Math.min(48, рядом.size()))) {
         кто.add(снять(e));
      }

      return new ОкноБориСущества(кто);
   }

   static ОкноБориСущества.Существо снять(Entity e) {
      if (e instanceof LivingEntity живое) {
         return снятьЖивое(живое);
      } else {
         List<SerializedEntry<?>> числа = new ArrayList<>();

         for (Entry<?> ч : ((SynchedEntityDataAccess)e.getDataTracker()).mcfriend$все()) {
            if (ч != null) {
               числа.add(ч.toSerialized());
            }
         }

         List<ItemStack> пусто = new ArrayList<>(ОкноБориФигура.МЕСТА.size());

         for (int i = 0; i < ОкноБориФигура.МЕСТА.size(); i++) {
            пусто.add(ItemStack.EMPTY);
         }

         return new ОкноБориСущества.Существо(
            e.getId(),
            Registries.ENTITY_TYPE.getId(e.getType()),
            e.getX(),
            e.getY(),
            e.getZ(),
            e.getYaw(),
            e.getPitch(),
            e.getYaw(),
            e.getYaw(),
            e.age,
            числа,
            пусто,
            0.0F,
            true,
            0,
            0,
            null,
            особое(e)
         );
      }
   }

   static int особое(Entity e) {
      if (e instanceof FallingBlockEntity падает) {
         return Block.getRawIdFromState(падает.getBlockState());
      } else if (e instanceof AbstractDecorationEntity висит) {
         return висит.getHorizontalFacing().getId();
      } else {
         return e instanceof ExperienceOrbEntity шарик ? шарик.getExperienceAmount() : 0;
      }
   }

   static ОкноБориСущества.Существо снятьЖивое(LivingEntity e) {
      List<SerializedEntry<?>> числа = new ArrayList<>();

      for (Entry<?> ч : ((SynchedEntityDataAccess)e.getDataTracker()).mcfriend$все()) {
         if (ч != null) {
            числа.add(ч.toSerialized());
         }
      }

      List<ItemStack> вещи = new ArrayList<>(ОкноБориФигура.МЕСТА.size());

      for (EquipmentSlot место : ОкноБориФигура.МЕСТА) {
         вещи.add(e.getEquippedStack(место).copy());
      }

      return new ОкноБориСущества.Существо(
         e.getId(),
         Registries.ENTITY_TYPE.getId(e.getType()),
         e.getX(),
         e.getY(),
         e.getZ(),
         e.getYaw(),
         e.getPitch(),
         e.bodyYaw,
         e.headYaw,
         e.age,
         числа,
         вещи,
         e.handSwingProgress,
         e.preferredHand != Hand.OFF_HAND,
         e.hurtTime,
         e.deathTime,
         e instanceof PlayerEntity игрок ? игрок.getGameProfile() : null,
         0
      );
   }

   private static void записать(RegistryByteBuf buf, ОкноБориСущества с) {
      buf.writeVarInt(с.кто.size());

      for (ОкноБориСущества.Существо к : с.кто) {
         buf.writeVarInt(к.номер);
         buf.writeIdentifier(к.вид);
         buf.writeDouble(к.x);
         buf.writeDouble(к.y);
         buf.writeDouble(к.z);
         buf.writeFloat(к.поворот);
         buf.writeFloat(к.наклон);
         buf.writeFloat(к.тело);
         buf.writeFloat(к.голова);
         buf.writeVarInt(к.тик);

         for (SerializedEntry<?> ч : к.числа) {
            ч.write(buf);
         }

         buf.writeByte(255);

         for (ItemStack вещь : к.вещи) {
            ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, вещь);
         }

         buf.writeFloat(к.замах);
         buf.writeBoolean(к.правой);
         buf.writeVarInt(к.боль);
         buf.writeVarInt(к.смерть);
         buf.writeBoolean(к.профиль != null);
         if (к.профиль != null) {
            PacketCodecs.GAME_PROFILE.encode(buf, к.профиль);
         }

         buf.writeVarInt(к.особое);
      }
   }

   private static ОкноБориСущества прочитать(RegistryByteBuf buf) {
      int сколько = buf.readVarInt();
      List<ОкноБориСущества.Существо> кто = new ArrayList<>(сколько);

      for (int n = 0; n < сколько; n++) {
         int номер = buf.readVarInt();
         Identifier вид = buf.readIdentifier();
         double x = buf.readDouble();
         double y = buf.readDouble();
         double z = buf.readDouble();
         float поворот = buf.readFloat();
         float наклон = buf.readFloat();
         float тело = buf.readFloat();
         float голова = buf.readFloat();
         int тик = buf.readVarInt();
         List<SerializedEntry<?>> числа = new ArrayList<>();

         for (int номерЧисла = buf.readUnsignedByte(); номерЧисла != 255; номерЧисла = buf.readUnsignedByte()) {
            числа.add(SerializedEntry.fromBuf(buf, номерЧисла));
         }

         List<ItemStack> вещи = new ArrayList<>(ОкноБориФигура.МЕСТА.size());

         for (int i = 0; i < ОкноБориФигура.МЕСТА.size(); i++) {
            вещи.add((ItemStack)ItemStack.OPTIONAL_PACKET_CODEC.decode(buf));
         }

         float замах = buf.readFloat();
         boolean правой = buf.readBoolean();
         int боль = buf.readVarInt();
         int смерть = buf.readVarInt();
         GameProfile профиль = buf.readBoolean() ? (GameProfile)PacketCodecs.GAME_PROFILE.decode(buf) : null;
         int особое = buf.readVarInt();
         кто.add(
            new ОкноБориСущества.Существо(номер, вид, x, y, z, поворот, наклон, тело, голова, тик, числа, вещи, замах, правой, боль, смерть, профиль, особое)
         );
      }

      return new ОкноБориСущества(кто);
   }

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   public record Существо(
      int номер,
      Identifier вид,
      double x,
      double y,
      double z,
      float поворот,
      float наклон,
      float тело,
      float голова,
      int тик,
      List<SerializedEntry<?>> числа,
      List<ItemStack> вещи,
      float замах,
      boolean правой,
      int боль,
      int смерть,
      GameProfile профиль,
      int особое
   ) {
   }
}
