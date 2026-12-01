package net.donila.friend.debug;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record HoldKeys(boolean forward, boolean sprint, boolean jump) implements CustomPayload {
   public static final Id<HoldKeys> TYPE = new Id(McFriend.id("hold_keys"));
   public static final PacketCodec<PacketByteBuf, HoldKeys> CODEC = CustomPayload.codecOf(HoldKeys::write, HoldKeys::read);

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.writeBoolean(this.forward);
      buf.writeBoolean(this.sprint);
      buf.writeBoolean(this.jump);
   }

   private static HoldKeys read(PacketByteBuf buf) {
      return new HoldKeys(buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
   }
}
