package net.donila.friend.home;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record BoryaBeds(long[] heads) implements CustomPayload {
   public static final Id<BoryaBeds> TYPE = new Id(McFriend.id("borya_beds"));
   public static final PacketCodec<PacketByteBuf, BoryaBeds> CODEC = CustomPayload.codecOf(BoryaBeds::write, BoryaBeds::read);

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.writeLongArray(this.heads);
   }

   private static BoryaBeds read(PacketByteBuf buf) {
      return new BoryaBeds(buf.readLongArray());
   }
}
