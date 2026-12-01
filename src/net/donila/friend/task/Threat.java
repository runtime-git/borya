package net.donila.friend.task;

import java.util.Optional;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class Threat {
   private static final double ТАРАН = 2.0;

   private Threat() {
   }

   public static boolean угроза(Entity кто) {
      if (!(кто instanceof MobEntity моб && моб.isAlive())) {
         return false;
      } else {
         if (наНас(цель(моб))) {
            return true;
         }

         if (моб instanceof Angerable нейтральный && нейтральный.hasAngerTime()) {
            if (нейтральный.isUniversallyAngry(моб.getWorld())) {
               return true;
            }

            UUID на = нейтральный.getAngryAt();
            if (на != null && моб.getWorld() instanceof ServerWorld мир && наНас(мир.getEntity(на))) {
               return true;
            }
         }

         Optional<Vec3d> куда = память(моб.getBrain(), MemoryModuleType.RAM_TARGET);
         return куда.isPresent() && !моб.getWorld().getOtherEntities(моб, new Box(куда.get(), куда.get()).expand(2.0), Threat::наНас).isEmpty();
      }
   }

   public static boolean занят(MobEntity кто) {
      return цель(кто) != null || память(кто.getBrain(), MemoryModuleType.RAM_TARGET).isPresent();
   }

   public static LivingEntity наКого(MobEntity кто) {
      return цель(кто);
   }

   private static LivingEntity цель(MobEntity кто) {
      LivingEntity цель = кто.getTarget();
      return цель != null && цель.isAlive() ? цель : память(кто.getBrain(), MemoryModuleType.ATTACK_TARGET).filter(LivingEntity::isAlive).orElse(null);
   }

   private static <U> Optional<U> память(Brain<?> мозг, MemoryModuleType<U> какая) {
      return мозг.hasMemoryModule(какая) ? мозг.getOptionalRegisteredMemory(какая) : Optional.empty();
   }

   private static boolean наНас(Entity кто) {
      return кто instanceof PlayerEntity || кто instanceof BoryaEntity;
   }
}
