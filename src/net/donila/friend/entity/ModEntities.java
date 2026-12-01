package net.donila.friend.entity;

import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.EntityType.Builder;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public class ModEntities {
   public static final EntityType<FriendEntity> FRIEND = (EntityType<FriendEntity>)Registry.register(
      Registries.ENTITY_TYPE, McFriend.id("friend"), Builder.create(FriendEntity::new, SpawnGroup.CREATURE).dimensions(0.6F, 1.8F).build("friend")
   );
   public static final EntityType<WalkerEntity> WALKER = (EntityType<WalkerEntity>)Registry.register(
      Registries.ENTITY_TYPE, McFriend.id("walker"), Builder.create(WalkerEntity::new, SpawnGroup.CREATURE).dimensions(0.6F, 1.8F).build("walker")
   );
   public static final EntityType<BoryaEntity> BORYA = (EntityType<BoryaEntity>)Registry.register(
      Registries.ENTITY_TYPE,
      McFriend.id("borya"),
      Builder.create(BoryaEntity::new, SpawnGroup.CREATURE).dimensions(0.6F, 1.8F).maxTrackingRange(10).build("borya")
   );

   public static void register() {
      FabricDefaultAttributeRegistry.register(FRIEND, FriendEntity.createAttributes());
      FabricDefaultAttributeRegistry.register(WALKER, WalkerEntity.createAttributes());
      FabricDefaultAttributeRegistry.register(BORYA, WalkerEntity.createAttributes());
   }
}
