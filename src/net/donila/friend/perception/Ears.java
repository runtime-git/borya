package net.donila.friend.perception;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntry.Reference;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.EntityPositionSource;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.PositionSource;
import net.minecraft.world.event.GameEvent.Emitter;
import net.minecraft.world.event.listener.GameEventListener;

public final class Ears implements GameEventListener {
   public static final int СЛЫШНО = 16;
   private static final int ПОМНИТ = 100;
   private static final int НЕ_БОЛЬШЕ = 32;
   private final PositionSource где;
   private final ArrayDeque<Ears.Звук> звуки = new ArrayDeque<>();
   private static final List<Reference<GameEvent>> СЛУШАЕМ = List.of(
      GameEvent.EXPLODE, GameEvent.PRIME_FUSE, GameEvent.BLOCK_DESTROY, GameEvent.BLOCK_PLACE, GameEvent.CONTAINER_OPEN, GameEvent.BLOCK_OPEN, GameEvent.EAT
   );
   public static final int МОЛНИЮ_СЛЫШНО = 48;
   public static final int ВЗРЫВ_СЛЫШНО = 25;
   private final List<Entity> вотВот = new ArrayList<>();
   private final LinkedHashSet<Integer> молнии = new LinkedHashSet<>();

   public Ears(Entity who) {
      this.где = new EntityPositionSource(who, 1.0F);
   }

   public PositionSource getPositionSource() {
      return this.где;
   }

   public int getRange() {
      return 16;
   }

   private static boolean слушаем(RegistryEntry<GameEvent> что) {
      for (Reference<GameEvent> какой : СЛУШАЕМ) {
         if (что.matchesKey(какой.registryKey())) {
            return true;
         }
      }

      return false;
   }

   public void взрывы(Entity who) {
      if (who.getWorld() instanceof ServerWorld мир) {
         long var8 = мир.getTime();

         for (Entity был : this.вотВот) {
            if (был.getRemovalReason() == RemovalReason.DISCARDED) {
               Vec3d где = был.getPos();
               if (!this.есть(var8, з -> з.это(GameEvent.EXPLODE) && var8 - з.когда() <= 2L && з.где().distanceTo(где) < 4.0)) {
                  this.запомнить(new Ears.Звук(GameEvent.EXPLODE, где, был, var8));
               }
            }
         }

         this.вотВот.clear();
         this.вотВот.addAll(мир.getOtherEntities(who, who.getBoundingBox().expand(25.0), кто -> кто.distanceTo(who) <= 25.0F && рванёт(кто)));
      }
   }

   private static boolean рванёт(Entity кто) {
      if (!кто.isAlive()) {
         return false;
      } else if (кто instanceof TntEntity динамит) {
         return динамит.getFuse() <= 2;
      } else {
         return кто instanceof CreeperEntity крипер
            ? крипер.getClientFuseTime(1.0F) >= 1.0F
            : кто instanceof TntMinecartEntity вагонетка && вагонетка.isPrimed() && вагонетка.getFuseTicks() <= 2;
      }
   }

   public void небо(Entity who) {
      if (who.getWorld() instanceof ServerWorld мир) {
         for (LightningEntity удар : мир.getEntitiesByClass(
            LightningEntity.class, who.getBoundingBox().expand(48.0), ударx -> ударx.isAlive() && ударx.distanceTo(who) <= 48.0F
         )) {
            if (this.молнии.add(удар.getId())) {
               while (this.молнии.size() > 16) {
                  Iterator<Integer> и = this.молнии.iterator();
                  и.next();
                  и.remove();
               }

               this.запомнить(new Ears.Звук(GameEvent.LIGHTNING_STRIKE, удар.getPos(), удар, мир.getTime()));
            }
         }
      }
   }

   public boolean listen(ServerWorld world, RegistryEntry<GameEvent> event, Emitter emitter, Vec3d emitterPos) {
      if (!слушаем(event)) {
         return false;
      }

      this.запомнить(new Ears.Звук(event, emitterPos, emitter.sourceEntity(), world.getTime()));
      return true;
   }

   private void запомнить(Ears.Звук з) {
      this.забыть(з.когда());
      this.звуки.addLast(з);

      while (this.звуки.size() > 32) {
         this.звуки.removeFirst();
      }
   }

   public boolean есть(long сейчас, Predicate<Ears.Звук> какой) {
      this.забыть(сейчас);

      for (Ears.Звук з : this.звуки) {
         if (какой.test(з)) {
            return true;
         }
      }

      return false;
   }

   public Ears.Звук найти(long сейчас, Predicate<Ears.Звук> какой) {
      this.забыть(сейчас);

      for (Ears.Звук з : this.звуки) {
         if (какой.test(з)) {
            return з;
         }
      }

      return null;
   }

   public Ears.Звук взять(long сейчас, Predicate<Ears.Звук> какой) {
      this.забыть(сейчас);
      Iterator<Ears.Звук> и = this.звуки.iterator();

      while (и.hasNext()) {
         Ears.Звук з = и.next();
         if (какой.test(з)) {
            и.remove();
            return з;
         }
      }

      return null;
   }

   private void забыть(long сейчас) {
      while (!this.звуки.isEmpty() && сейчас - this.звуки.peekFirst().когда() > 100L) {
         this.звуки.removeFirst();
      }
   }

   public static String словами(RegistryEntry<GameEvent> что) {
      return что.getKey().<Identifier>map(RegistryKey::getValue).map(Object::toString).orElse("?");
   }

   public record Звук(RegistryEntry<GameEvent> что, Vec3d где, Entity кто, long когда) {
      public boolean это(Reference<GameEvent> какой) {
         return this.что.matchesKey(какой.registryKey());
      }
   }
}
