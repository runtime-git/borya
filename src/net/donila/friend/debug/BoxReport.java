package net.donila.friend.debug;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;
import net.minecraft.util.math.BlockPos;

public record BoxReport(boolean hasA, BlockPos a, boolean hasB, BlockPos b) implements CustomPayload {
   public static final Id<BoxReport> TYPE = new Id(McFriend.id("box"));
   public static final PacketCodec<PacketByteBuf, BoxReport> CODEC = CustomPayload.codecOf(BoxReport::write, BoxReport::read);

   public static BoxReport none() {
      return new BoxReport(false, BlockPos.ORIGIN, false, BlockPos.ORIGIN);
   }

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.writeBoolean(this.hasA);
      buf.writeBlockPos(this.a);
      buf.writeBoolean(this.hasB);
      buf.writeBlockPos(this.b);
   }

   private static BoxReport read(PacketByteBuf buf) {
      return new BoxReport(buf.readBoolean(), buf.readBlockPos(), buf.readBoolean(), buf.readBlockPos());
   }
}
