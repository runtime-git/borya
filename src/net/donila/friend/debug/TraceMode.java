package net.donila.friend.debug;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record TraceMode(boolean on) implements CustomPayload {
   public static final Id<TraceMode> TYPE = new Id(McFriend.id("trace_mode"));
   public static final PacketCodec<PacketByteBuf, TraceMode> CODEC = CustomPayload.codecOf(TraceMode::write, TraceMode::read);

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.writeBoolean(this.on);
   }

   private static TraceMode read(PacketByteBuf buf) {
      return new TraceMode(buf.readBoolean());
   }
}
