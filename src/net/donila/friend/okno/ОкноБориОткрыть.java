package net.donila.friend.okno;

import net.donila.friend.McFriend;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record ОкноБориОткрыть() implements CustomPayload {
   public static final Id<ОкноБориОткрыть> TYPE = new Id(McFriend.id("borya_window_open"));
   public static final PacketCodec<RegistryByteBuf, ОкноБориОткрыть> CODEC = PacketCodec.unit(new ОкноБориОткрыть());

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }
}
