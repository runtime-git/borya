package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record ВерстакПоказ(boolean on, boolean печка) implements CustomPayload {
   public static final Id<ВерстакПоказ> TYPE = new Id(McFriend.id("table_show"));
   public static final PacketCodec<PacketByteBuf, ВерстакПоказ> CODEC = CustomPayload.codecOf(ВерстакПоказ::write, ВерстакПоказ::read);

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.writeBoolean(this.on);
      buf.writeBoolean(this.печка);
   }

   private static ВерстакПоказ read(PacketByteBuf buf) {
      return new ВерстакПоказ(buf.readBoolean(), buf.readBoolean());
   }
}
