package net.donila.friend.home;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record PlacedAsk(int radius) implements CustomPayload {
   public static final Id<PlacedAsk> TYPE = new Id(McFriend.id("placed_ask"));
   public static final PacketCodec<PacketByteBuf, PlacedAsk> CODEC = CustomPayload.codecOf(PlacedAsk::write, PlacedAsk::read);

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.writeVarInt(this.radius);
   }

   private static PlacedAsk read(PacketByteBuf buf) {
      return new PlacedAsk(buf.readVarInt());
   }
}
