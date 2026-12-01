package net.donila.friend.okno;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Meter;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;

public record ОкноБориСостояние(
   int боря,
   int x,
   int y,
   int z,
   float здоровье,
   float здоровьеИз,
   float сытость,
   float сытостьИз,
   float силы,
   float силыИз,
   String дело,
   ItemStack значок,
   int значокОсобый,
   ItemStack вРуке,
   ItemStack вЛевой,
   float солнце,
   float дождь,
   float гроза,
   float блоки,
   int вещи
) implements CustomPayload {
   public static final Id<ОкноБориСостояние> TYPE = new Id(McFriend.id("borya_window_state"));
   public static final PacketCodec<RegistryByteBuf, ОкноБориСостояние> CODEC = PacketCodec.ofStatic(ОкноБориСостояние::записать, ОкноБориСостояние::прочитать);

   public static ОкноБориСостояние из(BoryaEntity б) {
      Meter сыт = б.meters().get("сытость");
      Meter сил = б.meters().get("энергия");
      ДелоСтрокой.Дело дело = ДелоСтрокой.из(б);
      return new ОкноБориСостояние(
         б.getId(),
         б.getBlockX(),
         б.getBlockY(),
         б.getBlockZ(),
         б.getHealth(),
         б.getMaxHealth(),
         сыт == null ? 0.0F : (float)сыт.value(),
         сыт == null ? 0.0F : (float)сыт.max(),
         сил == null ? 0.0F : (float)сил.value(),
         сил == null ? 0.0F : (float)сил.max(),
         дело.строка(),
         дело.значок(),
         дело.особый(),
         б.getMainHandStack().copy(),
         б.getOffHandStack().copy(),
         б.getWorld().getDimension().getSkyAngle(б.getWorld().getTimeOfDay()),
         б.getWorld().getRainGradient(1.0F),
         б.getWorld().getThunderGradient(1.0F),
         б.запасБлоков().доляВОкне(б),
         б.запасДерева().вещиВОкне() | б.запасЖелеза().вОкне()
      );
   }

   private static void записать(RegistryByteBuf buf, ОкноБориСостояние с) {
      buf.writeVarInt(с.боря);
      buf.writeVarInt(с.x);
      buf.writeVarInt(с.y);
      buf.writeVarInt(с.z);
      buf.writeFloat(с.здоровье);
      buf.writeFloat(с.здоровьеИз);
      buf.writeFloat(с.сытость);
      buf.writeFloat(с.сытостьИз);
      buf.writeFloat(с.силы);
      buf.writeFloat(с.силыИз);
      buf.writeString(с.дело);
      ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, с.значок);
      buf.writeByte(с.значокОсобый);
      ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, с.вРуке);
      ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, с.вЛевой);
      buf.writeFloat(с.солнце);
      buf.writeFloat(с.дождь);
      buf.writeFloat(с.гроза);
      buf.writeFloat(с.блоки);
      buf.writeVarInt(с.вещи);
   }

   private static ОкноБориСостояние прочитать(RegistryByteBuf buf) {
      return new ОкноБориСостояние(
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readString(),
         (ItemStack)ItemStack.OPTIONAL_PACKET_CODEC.decode(buf),
         buf.readByte(),
         (ItemStack)ItemStack.OPTIONAL_PACKET_CODEC.decode(buf),
         (ItemStack)ItemStack.OPTIONAL_PACKET_CODEC.decode(buf),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readVarInt()
      );
   }

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }
}
