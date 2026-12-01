package net.donila.friend.entity;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record МирЗагружен() implements CustomPayload {
   public static final Id<МирЗагружен> TYPE = new Id(McFriend.id("world_loaded"));
   public static final PacketCodec<PacketByteBuf, МирЗагружен> CODEC = CustomPayload.codecOf(МирЗагружен::write, МирЗагружен::read);

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
   }

   private static МирЗагружен read(PacketByteBuf buf) {
      return new МирЗагружен();
   }
}
