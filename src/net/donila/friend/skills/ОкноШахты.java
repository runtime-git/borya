package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record ОкноШахты() implements CustomPayload {
   public static final Id<ОкноШахты> TYPE = new Id(McFriend.id("mine_window_open"));
   public static final PacketCodec<PacketByteBuf, ОкноШахты> CODEC = CustomPayload.codecOf(ОкноШахты::write, ОкноШахты::read);

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
   }

   private static ОкноШахты read(PacketByteBuf buf) {
      return new ОкноШахты();
   }
}
