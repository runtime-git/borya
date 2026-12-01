package net.donila.friend.debug;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record ChiselMode(boolean on) implements CustomPayload {
   public static final Id<ChiselMode> TYPE = new Id(McFriend.id("chisel_mode"));
   public static final PacketCodec<PacketByteBuf, ChiselMode> CODEC = CustomPayload.codecOf(ChiselMode::write, ChiselMode::read);

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.writeBoolean(this.on);
   }

   private static ChiselMode read(PacketByteBuf buf) {
      return new ChiselMode(buf.readBoolean());
   }
}
