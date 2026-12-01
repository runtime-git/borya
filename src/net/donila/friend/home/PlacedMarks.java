package net.donila.friend.home;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record PlacedMarks(long[] cells) implements CustomPayload {
   public static final Id<PlacedMarks> TYPE = new Id(McFriend.id("placed_marks"));
   public static final PacketCodec<PacketByteBuf, PlacedMarks> CODEC = CustomPayload.codecOf(PlacedMarks::write, PlacedMarks::read);

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.writeLongArray(this.cells);
   }

   private static PlacedMarks read(PacketByteBuf buf) {
      return new PlacedMarks(buf.readLongArray());
   }
}
