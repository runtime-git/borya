package net.donila.friend.debug;

import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap.Type;

final class ПроверкаЛёжа {
   static final int X = -48;
   static final int Z = -240;
   static final List<Проверка.Пункт> ПУНКТЫ = List.of(
      new Проверка.Пункт(
         "Без сознания: лежит, как упал",
         "Боря без сознания у тебя под ногами, в 10 блоках за ним стоит кадавр: это он его уложил. У тебя в руке 3 алмаза и доски. Брось Боре алмаз и пару досок, ударь его пару раз, походи вокруг. Потом напиши /боря очнись.",
         "Пока лежит, тело и голова не поворачиваются ни к кадавру, ни на брошенное, ни на тебя. Руки и ноги не покачиваются. Алмаз и доски лежат рядом, он их не подбирает. Очнулся: кадавр пропадает, Боря встаёт, оглядывается как обычно и подбирает алмаз.",
         ПроверкаЛёжа::лёжа
      )
   );

   private ПроверкаЛёжа() {
   }

   private static int земля(ServerWorld мир, int x, int z) {
      мир.getChunk(x >> 4, z >> 4);
      return мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z);
   }

   private static Проверка.Сцена лёжа(Проверка.Сцена с) {
      ServerWorld мир = с.мир;
      int y = земля(мир, -45, -240);
      с.наМесте(new BlockPos(-45, y, -240), 90.0F);

      for (AnimalEntity зверь : мир.getNonSpectatingEntities(AnimalEntity.class, new Box(-72.0, y - 16, -264.0, -24.0, y + 16, -216.0))) {
         зверь.discard();
      }

      с.ты.getInventory().setStack(с.ты.getInventory().selectedSlot, new ItemStack(Items.DIAMOND, 3));
      с.ты.getInventory().insertStack(new ItemStack(Items.OAK_PLANKS, 16));
      HuskEntity[] кадавры = new HuskEntity[]{null};
      return с.потом(б -> б.requestTeleport(-47.5, земля(мир, -48, -240), -239.5)).когда(б -> кадавры[0] != null && !б.погиб(), б -> {
         кадавры[0].discard();
         McFriend.LOGGER.info("ПРОВЕРКА | лёжа: очнулся — кадавр прочь");
      }).через(20, б -> {
         HuskEntity кадавр = (HuskEntity)EntityType.HUSK.create(мир);
         if (кадавр != null) {
            кадавры[0] = кадавр;
            кадавр.refreshPositionAndAngles(-57.5, земля(мир, -58, -240), -239.5, 270.0F, 0.0F);
            кадавр.setAiDisabled(true);
            кадавр.setSilent(true);
            мир.spawnEntity(кадавр);
            б.setHealth(1.0F);
            б.damage(б.getDamageSources().mobAttack(кадавр), 100.0F);
            McFriend.LOGGER.info("ПРОВЕРКА | лёжа: кадавр уложил Борю, без сознания {}", б.погиб());
         }
      });
   }
}
