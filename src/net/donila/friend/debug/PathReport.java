package net.donila.friend.debug;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;
import net.minecraft.util.math.BlockPos;

public record PathReport(
   int entityId, List<BlockPos> route, int nextNode, List<BlockPos> attempt, BlockPos target, List<BlockPos> rejected, List<BlockPos> queued
) implements CustomPayload {
   public static final Id<PathReport> TYPE = new Id(McFriend.id("paths"));
   public static final PacketCodec<PacketByteBuf, PathReport> CODEC = CustomPayload.codecOf(PathReport::write, PathReport::read);

   public static List<BlockPos> pointsOf(Path path) {
      if (path == null) {
         return List.of();
      }

      List<BlockPos> points = new ArrayList<>(path.getLength());

      for (int i = 0; i < path.getLength(); i++) {
         points.add(path.getNodePos(i));
      }

      return points;
   }

   public Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.writeVarInt(this.entityId);
      writePositions(buf, this.route);
      buf.writeVarInt(this.nextNode);
      writePositions(buf, this.attempt);
      buf.writeBoolean(this.target != null);
      if (this.target != null) {
         buf.writeBlockPos(this.target);
      }

      writePositions(buf, this.rejected);
      writePositions(buf, this.queued);
   }

   private static PathReport read(PacketByteBuf buf) {
      int id = buf.readVarInt();
      List<BlockPos> route = readPositions(buf);
      int nextNode = buf.readVarInt();
      List<BlockPos> attempt = readPositions(buf);
      BlockPos target = buf.readBoolean() ? buf.readBlockPos() : null;
      return new PathReport(id, route, nextNode, attempt, target, readPositions(buf), readPositions(buf));
   }

   private static void writePositions(PacketByteBuf buf, List<BlockPos> positions) {
      buf.writeVarInt(positions.size());

      for (BlockPos pos : positions) {
         buf.writeBlockPos(pos);
      }
   }

   private static List<BlockPos> readPositions(PacketByteBuf buf) {
      int count = buf.readVarInt();
      List<BlockPos> positions = new ArrayList<>(count);

      for (int i = 0; i < count; i++) {
         positions.add(buf.readBlockPos());
      }

      return positions;
   }
}
