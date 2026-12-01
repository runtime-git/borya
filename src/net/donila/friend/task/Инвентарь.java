package net.donila.friend.task;

import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class Инвентарь {
   public static final double С_КНОПКОЙ = 32.0;
   public static final double БЕЗ_КНОПКИ = 64.0;
   public static final double ТЫ_БЛИЖЕ = 10.0;
   static final long ВЫКИНУЛ_ПЕРЕРЫВ = 1200L;
   static final long НЕ_ДОШЁЛ_ПЕРЕРЫВ = 2400L;
   static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
   private Инвентарь.Запрос запрос;
   private boolean предупредил;
   private long выкинулФразаВ = -4611686018427387904L;
   private long неДошёлДо = -4611686018427387904L;
   private long смотрелВ = -4611686018427387904L;
   private ItemEntity некудаПро;
   private long некудаДо;
   static final int НЕКУДА_ПЕРЕРЫВ = 100;

   public Инвентарь.Запрос запрос() {
      return this.запрос;
   }

   void снятьЗапрос() {
      this.запрос = null;
   }

   void разгрузился() {
      this.предупредил = false;
   }

   void неДошёл(long сейчас) {
      this.неДошёлДо = сейчас + 2400L;
   }

   BlockPos сундук(BoryaEntity who, ServerWorld мир, double даль) {
      return мир.getTime() < this.неДошёлДо ? null : Лишнее.сундук(who, мир, даль);
   }

   public static PlayerEntity ты(BoryaEntity who) {
      return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 10.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
   }

   public void подбор(BoryaEntity who, Box коробка, Predicate<ItemEntity> берёт) {
      if (who.getWorld() instanceof ServerWorld мир && who.bag() instanceof SimpleInventory мешок && Лишнее.забит(who)) {
         long сейчас = мир.getTime();
         this.предупредить(who, мир, сейчас);
         if (this.запрос == null || сейчас - this.запрос.когда() > 40L) {
            for (ItemEntity e : мир.getEntitiesByClass(ItemEntity.class, коробка, ex -> ex.isAlive() && берёт.test(ex) && !мешок.canInsert(ex.getStack()))) {
               if (e != this.некудаПро || сейчас >= this.некудаДо) {
                  boolean подарок = e.getOwner() instanceof PlayerEntity;
                  if (подарок || Лишнее.нужнаДелу(who, e)) {
                     this.неВлезло(who, мир, e, подарок, сейчас);
                     return;
                  }
               }
            }
         }
      }
   }

   private void неВлезло(BoryaEntity who, ServerWorld мир, ItemEntity e, boolean подарок, long сейчас) {
      boolean кнопка = who.switched("ходить за мной");
      double даль = кнопка ? 32.0 : 64.0;
      BlockPos сундук = this.сундук(who, мир, даль);
      String что = e.getStack().getName().getString();
      if (сундук == null || !кнопка && подарок) {
         if (сундук != null) {
            this.некудаПро = e;
            this.некудаДо = сейчас + 100L;
         } else {
            ItemStack выкинул = Лишнее.выкинуть(who);
            if (выкинул.isEmpty()) {
               McFriend.LOGGER.info("Боря: инвентарь забит, {} не влезает, выкинуть нечего — лежит", что);
               this.некудаПро = e;
               this.некудаДо = сейчас + 100L;
            } else {
               McFriend.LOGGER
                  .info(
                     "Боря: инвентарь забит, до сундука не дойти — выкинул {} ×{}, беру {}",
                     new Object[]{выкинул.getName().getString(), выкинул.getCount(), что}
                  );
               who.притянуть(e);
               PlayerEntity ты = ты(who);
               if (ты != null && сейчас - this.выкинулФразаВ >= 1200L && !who.злится() && who.ответить(Lines.ИНВ_ВЫКИНУЛ, ты)) {
                  this.выкинулФразаВ = сейчас;
               }
            }
         }
      } else {
         this.запрос = new Инвентарь.Запрос(e, сейчас, даль, кнопка);
         McFriend.LOGGER
            .info(
               "Боря: инвентарь забит, {} не влезает — схожу разгрузиться в сундук {}{}",
               new Object[]{что, сундук.toShortString(), кнопка ? " (с «Иди за мной», догоню)" : ""}
            );
      }
   }

   private void предупредить(BoryaEntity who, ServerWorld мир, long сейчас) {
      if (!this.предупредил && who.switched("ходить за мной") && сейчас - this.смотрелВ >= 40L && !who.злится()) {
         Task дело = who.tasks().current();
         if (дело == null || дело instanceof Follow) {
            this.смотрелВ = сейчас;
            PlayerEntity ты = ты(who);
            if (ты != null && Лишнее.мест(who) != 0 && this.сундук(who, мир, 32.0) == null) {
               if (who.ответить(Lines.ИНВ_ЗАБИТ, ты)) {
                  this.предупредил = true;
                  McFriend.LOGGER.info("Боря: инвентарь забит, дом далеко — сказал тебе, что неплохо бы домой разгрузиться");
               }
            }
         }
      }
   }

   public NbtCompound save() {
      NbtCompound t = new NbtCompound();
      t.putBoolean("Предупредил", this.предупредил);
      t.putLong("ВыкинулФраза", this.выкинулФразаВ);
      t.putLong("НеДошёлДо", this.неДошёлДо);
      return t;
   }

   public void load(NbtCompound t) {
      this.предупредил = t.getBoolean("Предупредил");
      this.выкинулФразаВ = t.contains("ВыкинулФраза") ? t.getLong("ВыкинулФраза") : -4611686018427387904L;
      this.неДошёлДо = t.contains("НеДошёлДо") ? t.getLong("НеДошёлДо") : -4611686018427387904L;
   }

   public record Запрос(ItemEntity вещь, long когда, double даль, boolean кнопка) {
   }
}
