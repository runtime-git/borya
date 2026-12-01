package net.donila.friend.okno;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record ОкноБориМир(int боря, List<ОкноБориМир.Кусок> куски, long[] убрать) implements CustomPayload {
   public static final Id<ОкноБориМир> TYPE = new Id(McFriend.id("borya_window_world"));
   public static final PacketCodec<RegistryByteBuf, ОкноБориМир> CODEC = PacketCodec.ofStatic(ОкноБориМир::записать, ОкноБориМир::прочитать);

   private static void записать(RegistryByteBuf buf, ОкноБориМир м) {
      buf.writeVarInt(м.боря);
      buf.writeVarInt(м.куски.size());

      for (ОкноБориМир.Кусок к : м.куски) {
         buf.writeLong(к.где);
         buf.writeByteArray(к.блоки);
         buf.writeByteArray(к.небо);
         buf.writeByteArray(к.свет);
      }

      buf.writeVarInt(м.убрать.length);

      for (long где : м.убрать) {
         buf.writeLong(где);
      }
   }

   private static ОкноБориМир прочитать(RegistryByteBuf buf) {
      int боря = buf.readVarInt();
      int сколько = buf.readVarInt();
      List<ОкноБориМир.Кусок> куски = new ArrayList<>(сколько);

      for (int i = 0; i < сколько; i++) {
         куски.add(new ОкноБориМир.Кусок(buf.readLong(), buf.readByteArray(), buf.readByteArray(), buf.readByteArray()));
      }

      long[] убрать = new long[buf.readVarInt()];

      for (int i = 0; i < убрать.length; i++) {
         убрать[i] = buf.readLong();
      }

      return new ОкноБориМир(боря, куски, убрать);
   }

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   public record Кусок(long где, byte[] блоки, byte[] небо, byte[] свет) {
   }
}
