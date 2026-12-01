package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDamage;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.entity.projectile.PersistentProjectileEntity.PickupPermission;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap.Type;

public final class Fight implements Task {
   static final int RANK = 56;
   public static boolean всегда;
   public static final String БЕЗ_ДРАКИ = "mcfriend.без_драки";
   static final float КУЛАК = 2.0F;
   static final double ДОСТАТЬ = 2.6;
   static final int УДАР_КАЖДЫЕ = 12;
   static final int ОТХОД = 8;
   static final double НА_БОРЮ = 16.0;
   public static final double НА_ТЕБЯ = 32.0;
   static final double ДЕРЖИТ = 40.0;
   static final int НЕ_ДОСТАЛ = 200;
   static final int ПОСЛЕ_БРОСИЛ = 100;
   static final int ДЕРЖИТ_БЕЗ_ЦЕЛИ = 30;
   static final int СМЕНА_ЦЕЛИ = 20;
   private static final double ЛУК_БЛИЖЕ = 5.0;
   private static final double ЛУК_ДАЛЬШЕ = 16.0;
   private static final int ЛУК_НАТЯГ = 20;
   private static final int ЛУК_ПАУЗА = 10;
   private static final float ЛУК_РАЗБРОС = 2.0F;
   private static final float ЛУК_УРОН = 3.0F;
   private static final int ВБОК_С_ТИКА = 12;
   private static final int ВБОК_С_ТИКА_НА_СТУПЕНЬКУ = 4;
   private static final int ВБОК_ПОСЛЕ = 5;
   private static final double ВБОК_ПРЯМО = 5.0;
   private static final double ВБОК_ЗА_ТИК = 0.28;
   private static final double ХОД_ЗА_ТИК = 2.158;
   private static final double ЛУК_ВПЕРЁД = 0.5;
   private static final double ЛУК_НИЖЕ_ГЛАЗ = 0.2;
   private static final double ОТСКОК = 8.0;
   private static final int ОТСКОК_ТИКОВ = 30;
   private static final double КРИПЕР_ОПАСНО = 6.0;
   private static final double БЕГОМ_ЗА_ТИК = 0.28;
   private static final int РАЗБЕГ = 3;
   private static final int ЯМА_СМОТРИТ = 6;
   private static final int ЯМА_ВЫШЕ = 2;
   private static final double КРИПЕР_ОТБРОС = 0.5;
   private long отскокДо;
   private static final double ЩИТ_ВБЛИЗИ = 4.0;
   private static final int НЕ_К_ТЕБЕ_ПОСЛЕ = 40;
   static final int ЗАДЕВАЕТ_ОТ = 60;
   static final int ЗАДЕВАЕТ_РАЗБРОС = 40;
   static final int ФРАЗА_НЕ_ЧАЩЕ = 300;
   static final int ФРАЗА_ЧЕРЕЗ = 10;
   static final int ПЕРЕКЛЮЧЕНИЕ = 100;
   static final int ПЕРЕКЛЮЧЕНИЕ_ЗА_СПИНОЙ = 20;
   private static final Map<UUID, BoryaEntity> БОРЯ_БИЛ = new ConcurrentHashMap<>();
   private static final Map<UUID, Float> ТВОЙ_УРОН = new ConcurrentHashMap<>();
   private final Map<UUID, Float> мойУрон = new HashMap<>();
   private final Set<UUID> битые = new HashSet<>();
   private final Set<String> группыБитых = new HashSet<>();
   private UUID отскокСказанПро;
   private UUID щитСказанПро;
   private boolean криперРванул;
   private static final Map<UUID, Long> КРИПЕР_ДРАКИ = new ConcurrentHashMap<>();
   private final Map<UUID, PersistentProjectileEntity> летятВБорю = new HashMap<>();
   public static final int ИЗРЕДКА = 3;
   private MobEntity цель;
   private boolean бил;
   private boolean кончилось;
   private long сбилиВ = -1L;
   private long натягиваетС;
   private long готовВ;
   private long послалВ = -4611686018427387904L;
   private BlockPos куда;
   private BlockPos отскокКуда;
   private long отскокВ = -4611686018427387904L;
   private long вбокДо = -4611686018427387904L;
   private int вбокСторона = 1;
   private int отходит;
   private long доставалС = -1L;
   private long неБратьсяДо = -4611686018427387904L;
   private long фразаВ = -4611686018427387904L;
   private long фразаДракиВ = -1L;
   private double труднее = Double.MAX_VALUE;
   private boolean изЗаСпины;
   private long бежитЗаСпинуС = -1L;
   private long безЦелиС = -1L;
   private long задетьВ = -1L;
   private LivingEntity наКого;
   private long переключилВ = -4611686018427387904L;
   private long сменилЦельВ = -4611686018427387904L;
   private int ударов;
   private boolean доСмерти;
   static final double ОТБИВАЕТСЯ_БЛИЖЕ = 8.0;
   private static final double МИМО_РЯДОМ = 2.5;
   private static final double ТОЛПА_СЧИТАЕТ = 8.0;
   private static final double ТОЛПА_ДЕРЖИТ = 2.0;
   private static final double ТОЛПА_ДВИЖЕТСЯ = 0.02;
   private static final int ТОЛПА_ЖДЁТ = 60;
   private long толпаЖдётС = -1L;
   private static final double СПЕРЕДИ_УГОЛ = 70.0;
   private static final double СПЕРЕДИ_СЧИТАЕТ = 10.0;
   private static final double СПЕРЕДИ_ЗА_ЩИТОМ = 2.5;
   private static final int СПЕРЕДИ_ТИКОВ = 60;
   private long спередиС = -1L;
   private long спередиНеДо = -4611686018427387904L;
   private static final double ДОСТАТЬ_СВЕРХУ = 3.0;
   private static final double ПРЫЖОК_ЗАПАС = 0.15;
   private static final int ПРОМАХ_БЕЗ_ПРЫЖКА = 20;
   private static final float В_ПРЫЖКЕ = 1.5F;
   private static final int ПРЫЖОК_ТИКОВ = 16;
   private static final int ПРЫЖОК_ДО_СПУСКА = 6;
   private static final int ПРЫЖОК_ДО_ЗЕМЛИ = 12;
   private long прыгнулВ = -1L;
   private long безПрыжкаДо = -4611686018427387904L;
   private BlockPos прыгнулНа = BlockPos.ORIGIN;
   static final int ОПЫТ_ГОЛЕМ = 5;

   private void побил(MobEntity м) {
      this.битые.add(м.getUuid());
      this.группыБитых.add(Enemies.группа(м));
   }

   private void забытьБитых() {
      this.битые.clear();
      this.группыБитых.clear();
   }

   public static boolean ждалВзрыва(Entity кто, long когда) {
      Long был = кто == null ? null : КРИПЕР_ДРАКИ.get(кто.getUuid());
      return был != null && когда - был <= 100L;
   }

   boolean доСмерти() {
      return this.доСмерти;
   }

   public static void register() {
      ServerLivingEntityEvents.AFTER_DAMAGE.register((AfterDamage)(кто, откуда, база, сколько, блок) -> {
         if (кто instanceof MobEntity && откуда.getAttacker() instanceof PlayerEntity) {
            if (ТВОЙ_УРОН.size() > 256) {
               ТВОЙ_УРОН.clear();
            }

            ТВОЙ_УРОН.merge(кто.getUuid(), сколько, Float::sum);
         }
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(кто, откуда) -> {
         if (кто instanceof MobEntity м) {
            BoryaEntity боря = БОРЯ_БИЛ.remove(м.getUuid());
            ТВОЙ_УРОН.remove(м.getUuid());
            if (боря != null && боря.isAlive()) {
               опыт(боря, м);
            }
         }
      });
   }

   private static void опыт(BoryaEntity who, MobEntity м) {
      int вес = м instanceof IronGolemEntity ? 5 : (int)Math.min(Уверенность.вес(м, Снаряжение.незеритВесь(who)), 50.0);
      int уровень = FightProgress.добавитьОпыт(вес);
      McFriend.LOGGER
         .info(
            "Боря: опыт боя +{} за {}, теперь {}/{}, уровень {}",
            new Object[]{вес, м.getName().getString(), FightProgress.опыт(), FightProgress.нужноОпыта(), FightProgress.уровень()}
         );
      if (уровень > 0 && who.getWorld() instanceof ServerWorld мир) {
         мир.spawnParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
         who.показалУровень();

         for (PlayerEntity игрок : мир.getPlayers()) {
            if (игрок.distanceTo(who) <= 32.0) {
               игрок.sendMessage(Text.translatable("mcfriend.fight.level", new Object[]{уровень}), true);
               игрок.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0F, 1.0F);
               игрок.playSoundToPlayer((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.PLAYERS, 0.8F, 1.0F);
               игрок.sendMessage(
                  Text.translatable("mcfriend.fight.level_chat", new Object[]{уровень, Text.keybind("key.mcfriend.skills")}).formatted(Formatting.GREEN), false
               );
            }
         }
      }
   }

   @Override
   public String name() {
      return "дерётся";
   }

   @Override
   public int rank() {
      return 56;
   }

   @Override
   public String doing() {
      return this.цель == null ? "" : this.цель.getName().getString();
   }

   private static boolean наНегоВПути(BoryaEntity who) {
      MobEntity м = who.враги().нацелился(who);
      return м == null || !(м.distanceTo(who) <= 8.0) && who.hurtTime <= 0 ? who.hurtTime > 0 && who.getAttacker() instanceof Monster : true;
   }

   @Override
   public boolean claims(BoryaEntity who) {
      if (this.изЗаСпины && !(who.tasks().current() instanceof Fight) && злыхНет(who)) {
         this.изЗаСпины = false;
         this.бежитЗаСпинуС = -1L;
         this.труднее = Double.MAX_VALUE;
         this.забытьБитых();
      }

      if (!this.изЗаСпины && Foe.бежитКТебе(who)) {
         this.изЗаСпины = true;
         this.бежитЗаСпинуС = who.getWorld().getTime();
      }

      this.считатьЗаСпиной(who);
      boolean загнан = Foe.загнан(who);
      if ((всегда || OpenSkills.бой())
         && !who.getCommandTags().contains("mcfriend.без_драки")
         && who.isAlive()
         && !who.погиб()
         && !who.isSleeping()
         && !who.ordered()
         && (загнан || !Tiredness.устал(who) && who.getWorld().getTime() >= this.неБратьсяДо && (!who.вПутиДомой() || наНегоВПути(who)))
         && who.нораОткрыть().isEmpty()) {
         if (who.tasks().current() instanceof Foe foe && foe.укрылся()) {
            return false;
         } else {
            MobEntity м = this.кого(who);
            if (м != null && загнан) {
               McFriend.LOGGER.info("Боря: ни убежать, ни зарыться — дерусь до конца");
               this.доСмерти = true;
               return true;
            }

            boolean берётся = м != null && Foe.можноВДраку(who, м) && Уверенность.осилит(who, м) && !раненНаТебе(who, м);
            if (!берётся && м != null && this.цель != null && who.getWorld().getTime() - this.сбилиВ <= 1L) {
               this.бросил(who, this.цель, true);
            }

            return берётся;
         }
      } else {
         return false;
      }
   }

   private void считатьЗаСпиной(BoryaEntity who) {
      if (this.бежитЗаСпинуС >= 0L) {
         long сейчас = who.getWorld().getTime();
         if (Foe.заСпиной(who)) {
            this.бежитЗаСпинуС = -1L;
            this.неБратьсяДо = сейчас + 100L;
         } else if (Foe.бежитКТебе(who)) {
            this.неБратьсяДо = сейчас + 100L;
         } else if (сейчас - this.бежитЗаСпинуС > 40L) {
            this.бежитЗаСпинуС = -1L;
         }
      }
   }

   static boolean возьмётся(BoryaEntity who, MobEntity м) {
      return (всегда || OpenSkills.бой())
         && !who.getCommandTags().contains("mcfriend.без_драки")
         && who.isAlive()
         && !who.погиб()
         && !who.isSleeping()
         && !who.ordered()
         && !Tiredness.устал(who)
         && who.нораОткрыть().isEmpty()
         && Уверенность.осилит(who, м)
         && !раненНаТебе(who, м)
         && !who.вПутиДомой();
   }

   private static boolean раненНаТебе(BoryaEntity who, MobEntity м) {
      return who.ранен() && Threat.наКого(м) instanceof PlayerEntity && Уверенность.вплотную(м);
   }

   private MobEntity кого(BoryaEntity who) {
      Enemies враги = who.враги();
      if (this.цель != null && this.цель.isAlive() && this.цель.getWorld() == who.getWorld() && this.цель.distanceTo(who) <= 40.0) {
         long сейчас = who.getWorld().getTime();
         MobEntity ближе = this.ближеЦели(who, враги, сейчас);
         if (ближе != null) {
            return ближе;
         }

         if (this.бил || Threat.наКого(this.цель) != null) {
            this.безЦелиС = -1L;
            return this.цель;
         }

         if (this.безЦелиС < 0L) {
            this.безЦелиС = сейчас;
         }

         if (сейчас - this.безЦелиС <= 30L) {
            return this.цель;
         }
      }

      MobEntity наБорю = враги.нацелился(who);
      if (наБорю != null && наБорю.distanceTo(who) <= 16.0 && (this.бил || враги.видит(наБорю) || наБорю.distanceTo(who) < 4.0)) {
         return наБорю;
      }

      if (who.вПутиДомой() && who.hurtTime > 0 && who.getAttacker() instanceof MobEntity ударил && Enemies.злой(ударил) && ударил.distanceTo(who) <= 16.0) {
         return ударил;
      }

      PlayerEntity ты = who.getWorld().getClosestPlayer(who, 32.0);
      if (ты != null && !ты.isSpectator()) {
         MobEntity наТебя = враги.наТебя(ты);
         if (наТебя == null || !this.бил && !враги.видит(наТебя)) {
            return ты.getAttacking() instanceof MobEntity бьёшь
                  && бьёшь.isAlive()
                  && Enemies.злой(бьёшь)
                  && враги.видит(бьёшь)
                  && ты.age - ты.getLastAttackTime() <= 60
               ? бьёшь
               : null;
         } else {
            return наТебя;
         }
      } else {
         return null;
      }
   }

   private MobEntity ближеЦели(BoryaEntity who, Enemies враги, long сейчас) {
      if (сейчас - this.сменилЦельВ < 20L) {
         return null;
      } else {
         MobEntity наБорю = враги.нацелился(who);
         if (наБорю != null && наБорю != this.цель && !(наБорю.distanceTo(who) > 16.0) && (this.бил || враги.видит(наБорю) || наБорю.distanceTo(who) < 4.0)) {
            return наБорю.distanceTo(who) < this.цель.distanceTo(who) ? наБорю : null;
         } else {
            return null;
         }
      }
   }

   @Override
   public void begin(BoryaEntity who) {
      this.кончилось = false;
      this.отходит = 0;
      this.куда = null;
      this.доставалС = -1L;
      boolean свежая = !this.бил && !this.изЗаСпины;
      if (свежая) {
         this.труднее = Double.MAX_VALUE;
         this.забытьБитых();
      }

      who.дерётся(true);
      who.безЛопаты(true);
      MobEntity м = this.кого(who);
      if (м == null) {
         this.кончилось = true;
      } else {
         if (свежая) {
            who.снаряжение().достатьМеч(who, м);
         } else {
            who.снаряжение().вернутьМеч(who, м);
         }

         long сейчас = who.getWorld().getTime();
         if (м != this.цель) {
            this.сНовым(who, м);
         }

         if (!this.изЗаСпины && сейчас - this.фразаВ >= 300L) {
            this.фразаДракиВ = сейчас + 10L;
         }
      }
   }

   private void передДракой(BoryaEntity who, MobEntity м, long сейчас) {
      if (this.фразаДракиВ >= 0L && сейчас >= this.фразаДракиВ) {
         this.фразаДракиВ = -1L;
         if (!this.бил) {
            this.фразаВ = сейчас;
            boolean наТебе = Threat.наКого(м) instanceof PlayerEntity;
            McFriend.LOGGER
               .info(
                  "Боря: дерусь — {} в {} бл, {}, сумма {} из {}",
                  new Object[]{
                     м.getName().getString(),
                     String.format(Locale.ROOT, "%.1f", м.distanceTo(who)),
                     наТебе ? "на тебе, помогаю" : "на мне",
                     String.format(Locale.ROOT, "%.1f", Уверенность.сумма(who, м)),
                     String.format(Locale.ROOT, "%.1f", Уверенность.запас(who))
                  }
               );
            if (наТебе) {
               this.помочь(who, м);
            } else {
               Remark.сказать(who, Lines.БОЙ_ДЕРУСЬ, this, Уверенность.метки(who, м));
            }
         }
      }
   }

   private void помочь(BoryaEntity who, MobEntity м) {
      Set<String> метки = Уверенность.метки(who, м);
      List<String> точнее = new ArrayList<>();
      if (метки.contains("много")) {
         точнее.add("много");
      }

      for (String примета : Enemies.ПРИМЕТЫ) {
         if (метки.contains(примета)) {
            точнее.add(примета);
         }
      }

      String группа = Enemies.группа(м);
      if (!группа.isEmpty()) {
         точнее.add(группа);
      }

      for (String метка : точнее) {
         if (Lines.сМеткой(Lines.БОЙ_ПОМОГАЮ, метка)) {
            Remark.сказать(who, Lines.БОЙ_ПОМОГАЮ, this, метки, Set.of(метка));
            return;
         }
      }

      Set<String> общие = new HashSet<>(метки);
      общие.removeAll(Enemies.ГРУППЫ);
      общие.removeAll(Enemies.ПРИМЕТЫ);
      общие.remove("много");
      Remark.сказать(who, Lines.БОЙ_ПОМОГАЮ, this, общие);
   }

   static float силаОхоты(BoryaEntity who, MobEntity м) {
      double сумма = Уверенность.сумма(who, м);
      return сумма <= 0.0 ? 1.0F : (float)MathHelper.clamp(Уверенность.запас(who, Уверенность.стрелкиВСчёте(who, м), м) / сумма - 1.0, 0.0, 1.0);
   }

   static boolean бьёт(BoryaEntity who, MobEntity м) {
      return who.tasks().current() instanceof Fight драка && драка.цель == м;
   }

   private void сНовым(BoryaEntity who, MobEntity м) {
      this.цель = м;
      this.сменилЦельВ = who.getWorld().getTime();
      who.eyes().стеречь(м);
      this.безЦелиС = -1L;
      this.наКого = Threat.наКого(м);
      this.переключилВ = -4611686018427387904L;
      who.враги().заметил(м);
   }

   @Override
   public void tick(BoryaEntity who) {
      if (!this.кончилось) {
         long тик = who.getWorld().getTime();
         if (this.цель instanceof CreeperEntity крипер) {
            if (!крипер.isAlive() && крипер.getHealth() > 0.0F && !this.криперРванул) {
               this.рванул(who, крипер, тик);
            } else if (крипер.isAlive()) {
               КРИПЕР_ДРАКИ.put(крипер.getUuid(), тик);
            }
         }

         if (тик % 200L == 0L) {
            КРИПЕР_ДРАКИ.values().removeIf(когда -> тик - когда > 200L);
         }

         this.мимо(who);
         MobEntity м = this.кого(who);
         if (м == null) {
            this.победил(who);
         } else if (this.доСмерти || Уверенность.осилит(who, м) && !Tiredness.устал(who) && !раненНаТебе(who, м)) {
            if (м != this.цель) {
               this.сНовым(who, м);
            }

            long сейчас = who.getWorld().getTime();
            if (this.прыгнулВ >= 0L && who.isOnGround() && сейчас - this.прыгнулВ > 2L) {
               this.прыгнулВ = -1L;
               this.безПрыжкаДо = сейчас + 20L;
            }

            who.охотаСила(силаОхоты(who, м));
            who.eyes().бой(17);
            this.передДракой(who, м, сейчас);
            this.труднее = Math.min(this.труднее, Уверенность.сильнее(who, м));
            who.снаряжение().дерётся(who);
            this.вражда(who, м, сейчас);
            who.eyes().смотреть(м);
            who.враги().стеречь(м);
            Lines.Фраза фраза = who.bubble().фразаСейчас();
            if (фраза != null && фраза.пятится() && who.bubble().моя(this) && м instanceof CreeperEntity && Enemies.шипит(м) && who.distanceTo(м) < 6.0) {
               McFriend.LOGGER.info("Боря: крипер зашипел — «{}» обрываю", фраза.текст());
               who.bubble().замолчать();
               фраза = null;
            }

            if (фраза != null && фраза.пятится() && who.bubble().моя(this)) {
               if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
                  who.stop();
               }

               Fear.шагНазад(who, м);
            } else {
               double даль = this.прыгнулВ >= 0L && !who.isOnGround() ? поЗемле(who, м) : who.distanceTo(м);
               if (!this.луком(who, м, даль, сейчас)) {
                  if (!(м instanceof CreeperEntity крипер && this.сКрипером(who, крипер, даль, сейчас))) {
                     if (!this.уклоняется(who, м, сейчас)) {
                        if (!this.держатьСпереди(who, м, сейчас)) {
                           if (!this.вТолпе(who, м, даль, сейчас)) {
                              if (!(даль > (this.прыгнулВ >= 0L && !who.isOnGround() ? 3.0 : 2.6)) && who.canSee(м)) {
                                 this.доставалС = -1L;
                                 if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
                                    who.stop();
                                 }

                                 this.куда = null;
                                 if (!this.задел(who, м, сейчас)) {
                                    if (арбалет(м)
                                       && (целится(м) || летит(who, м))
                                       && наБорю(who, м)
                                       && Снаряжение.умеетЩит(who)
                                       && who.снаряжение().достатьЩит(who)) {
                                       who.поднятьЩит();
                                    } else if (this.прыгнулВ < 0L || !this.вПрыжке(who, м, сейчас)) {
                                       if (сейчас < this.готовВ - 6L || !this.прыгнуть(who, м, сейчас)) {
                                          if (сейчас >= this.готовВ) {
                                             who.опуститьЩит();
                                             this.ударить(who, м, сейчас, падает(who));
                                          } else {
                                             if (Снаряжение.умеетЩит(who) && наБорю(who, м) && who.снаряжение().достатьЩит(who)) {
                                                who.поднятьЩит();
                                             } else {
                                                who.опуститьЩит();
                                             }

                                             if (this.отходит > 0) {
                                                this.отходит--;
                                                Fear.шагНазад(who, м);
                                             }
                                          }
                                       }
                                    }
                                 }
                              } else if (this.прыгнулВ >= 0L
                                 || м instanceof CreeperEntity
                                 || сейчас < this.готовВ - 6L
                                 || !who.canSee(м)
                                 || !this.прыгнуть(who, м, сейчас)) {
                                 this.подойти(who, м, сейчас);
                              }
                           }
                        }
                     }
                  }
               }
            }
         } else {
            this.бросил(who, м, false);
         }
      }
   }

   private boolean луком(BoryaEntity who, MobEntity м, double даль, long сейчас) {
      boolean рванёт = м instanceof CreeperEntity && Enemies.шипит(м) && даль < 6.0;
      if (!(даль < 5.0) && !(даль > 16.0) && !рванёт && Снаряжение.умеетЛук(who) && who.canSee(м) && !наЛинии(who, м)) {
         who.снаряжение().достатьЛук(who);
         if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
            who.stop();
         }

         this.куда = null;
         this.доставалС = -1L;
         if ((целится(м) || летит(who, м)) && наБорю(who, м) && Снаряжение.умеетЩит(who) && who.снаряжение().достатьЩит(who)) {
            who.поднятьЩит();
            return true;
         }

         who.опуститьЩит();
         if (!who.isUsingItem()) {
            if (сейчас >= this.готовВ && !who.снаряжение().лукТолькоВзял(who)) {
               who.setCurrentHand(Hand.MAIN_HAND);
               this.натягиваетС = сейчас;
            }
         } else if (сейчас - this.натягиваетС >= 20L) {
            this.выстрел(who, м, сейчас);
         }

         return true;
      } else {
         if (who.isUsingItem() && who.getActiveItem().isOf(Items.BOW)) {
            who.clearActiveItem();
         }

         who.снаряжение().убратьЛук(who, м);
         return false;
      }
   }

   private boolean сКрипером(BoryaEntity who, CreeperEntity крипер, double даль, long сейчас) {
      if (даль <= 2.6 && сейчас >= this.готовВ && сейчас >= this.отскокДо && who.canSee(крипер)) {
         who.опуститьЩит();
         return false;
      }

      if (Enemies.шипит(крипер) && даль < 6.0) {
         if (!успеет(who, крипер) && Снаряжение.умеетЩит(who) && who.снаряжение().достатьЩит(who)) {
            if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
               who.stop();
            }

            Fear.телом(who, крипер);
            who.поднятьЩит();
            if (!крипер.getUuid().equals(this.щитСказанПро)) {
               this.щитСказанПро = крипер.getUuid();
               Remark.сказать(who, Lines.БОЙ_КРИПЕР_ЩИТ, this);
            }

            return true;
         } else {
            who.опуститьЩит();
            this.отскочить(who, крипер, сейчас);
            this.отскокСказать(who, крипер);
            return true;
         }
      } else if (сейчас < this.отскокДо) {
         who.опуститьЩит();
         this.отскочить(who, крипер, сейчас);
         if (Enemies.шипит(крипер)) {
            this.отскокСказать(who, крипер);
         }

         return true;
      } else {
         return false;
      }
   }

   private void отскокСказать(BoryaEntity who, CreeperEntity крипер) {
      if (!крипер.getUuid().equals(this.отскокСказанПро)) {
         this.отскокСказанПро = крипер.getUuid();
         Remark.сказать(who, Lines.БОЙ_КРИПЕР_ОТСКОК, this);
      }
   }

   private void рванул(BoryaEntity who, CreeperEntity крипер, long сейчас) {
      this.криперРванул = true;
      boolean задело = сейчас - who.взрывомВ() <= 5L;
      McFriend.LOGGER.info("Боря: крипер рванул, {}", задело ? "задело" : "цел");
      Remark.сказать(who, задело ? Lines.БОЙ_КРИПЕР_ЗАДЕЛО : Lines.БОЙ_КРИПЕР_ЦЕЛ, this);
   }

   public static void рванулЗадело(BoryaEntity who) {
      McFriend.LOGGER.info("Боря: крипер рванул, задело");
      Remark.сказать(who, Lines.БОЙ_КРИПЕР_ЗАДЕЛО, null);
   }

   private void мимо(BoryaEntity who) {
      Vec3d грудь = who.getPos().add(0.0, who.getHeight() * 0.5, 0.0);

      for (PersistentProjectileEntity стрела : who.getWorld()
         .getEntitiesByClass(
            PersistentProjectileEntity.class, who.getBoundingBox().expand(24.0), с -> с.isAlive() && с.getOwner() instanceof MobEntity м && Enemies.злой(м)
         )) {
         Vec3d скорость = стрела.getVelocity();
         if (скорость.lengthSquared() > 0.25 && скорость.dotProduct(грудь.subtract(стрела.getPos())) > 0.0) {
            this.летятВБорю.putIfAbsent(стрела.getUuid(), стрела);
         }
      }

      Iterator<PersistentProjectileEntity> и = this.летятВБорю.values().iterator();

      while (и.hasNext()) {
         PersistentProjectileEntity стрела = и.next();
         Vec3d скорость = стрела.getVelocity();
         boolean летит = стрела.isAlive() && скорость.lengthSquared() > 0.25 && скорость.dotProduct(грудь.subtract(стрела.getPos())) > 0.0;
         if (!летит) {
            и.remove();
            if (стрела.isAlive() && стрела.getPos().distanceTo(грудь) <= 2.5 && !who.стрелаПопала(стрела.getUuid()) && who.getRandom().nextInt(3) == 0) {
               McFriend.LOGGER.info("Боря: стрела мимо");
               Remark.сказать(who, Lines.БОЙ_МИМО, this);
            }
         }
      }
   }

   private void отскочить(BoryaEntity who, MobEntity от, long сейчас) {
      BlockPos цель = who.цельХода();
      boolean бежитТуда = this.отскокКуда != null && this.отскокКуда.equals(цель) && (who.ищетДорогу() || !who.getRoute().isEmpty());
      if (!бежитТуда || !(цель.getSquaredDistance(от.getBlockPos()) > who.getBlockPos().getSquaredDistance(от.getBlockPos()))) {
         if (this.отскокКуда == null || сейчас - this.отскокВ >= 10L) {
            this.куда = Foe.прочьОт(who, от, 8.0, 0);
            if (this.куда == null) {
               double прочьX = who.getX() - от.getX();
               double прочьZ = who.getZ() - от.getZ();
               double даль = Math.max(0.01, Math.hypot(прочьX, прочьZ));
               int x = MathHelper.floor(who.getX() + прочьX / даль * 8.0);
               int z = MathHelper.floor(who.getZ() + прочьZ / даль * 8.0);
               this.куда = new BlockPos(x, who.getWorld().getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            }

            this.послалВ = сейчас;
            this.отскокВ = сейчас;
            who.hurry(true);
            who.sendTo(this.куда);
            this.отскокКуда = who.цельХода();
            ActionLog.отскок(who, от, this.куда);
         }
      }
   }

   private static boolean целится(MobEntity м) {
      if (!Enemies.стрелок(м)) {
         return false;
      } else {
         return арбалет(м) ? заряжен(м) : м.isUsingItem() && м.getItemUseTime() >= 6;
      }
   }

   static boolean арбалет(MobEntity м) {
      return м.getMainHandStack().getItem() instanceof CrossbowItem || м.getOffHandStack().getItem() instanceof CrossbowItem;
   }

   static boolean заряжен(MobEntity м) {
      return CrossbowItem.isCharged(м.getMainHandStack()) || CrossbowItem.isCharged(м.getOffHandStack());
   }

   private static boolean наБорю(BoryaEntity who, MobEntity м) {
      return Threat.наКого(м) == who;
   }

   private static boolean летит(BoryaEntity who, MobEntity стрелок) {
      Vec3d грудь = who.getPos().add(0.0, who.getHeight() * 0.5, 0.0);

      for (PersistentProjectileEntity стрела : who.getWorld()
         .getEntitiesByClass(PersistentProjectileEntity.class, who.getBoundingBox().expand(24.0), с -> с.isAlive() && с.getOwner() == стрелок)) {
         Vec3d скорость = стрела.getVelocity();
         if (скорость.lengthSquared() > 0.25 && скорость.dotProduct(грудь.subtract(стрела.getPos())) > 0.0) {
            return true;
         }
      }

      return false;
   }

   static boolean успеет(BoryaEntity who, CreeperEntity крипер) {
      return успеет(who, крипер, 0);
   }

   private static boolean успеет(BoryaEntity who, CreeperEntity крипер, int позже) {
      if (вЯме(who, крипер)) {
         return false;
      }

      double надо = 6.0 - who.distanceTo(крипер);
      if (надо <= 0.0) {
         return true;
      }

      double осталось = 30.0 - крипер.getClientFuseTime(1.0F) * 28.0;
      return позже + 3 + надо / 0.28 < осталось;
   }

   static boolean вЯме(BoryaEntity who, MobEntity от) {
      double dx = who.getX() - от.getX();
      double dz = who.getZ() - от.getZ();
      double даль = Math.max(0.01, Math.hypot(dx, dz));
      int ноги = who.getBlockY();

      for (int шаг = 1; шаг <= 6; шаг++) {
         int x = MathHelper.floor(who.getX() + dx / даль * шаг);
         int z = MathHelper.floor(who.getZ() + dz / даль * шаг);
         BlockPos земля = Spots.ground(who.getWorld(), x, z, ноги, 3, 4, who.getHeight());
         if (земля == null || земля.getY() - ноги >= 2) {
            return true;
         }
      }

      return false;
   }

   private boolean уклоняется(BoryaEntity who, MobEntity м, long сейчас) {
      if (Enemies.стрелок(м) && !Снаряжение.умеетЩит(who) && наБорю(who, м)) {
         double кX = м.getX() - who.getX();
         double кZ = м.getZ() - who.getZ();
         double даль = Math.max(0.01, Math.hypot(кX, кZ));
         float лицом = (float)(MathHelper.atan2(кZ, кX) * 180.0F / (float)Math.PI) - 90.0F;
         float вперёд = (float)MathHelper.clamp((даль - 5.0) / 4.0, -0.5, 1.0);
         boolean арбалетЗаряжен = арбалет(м) && заряжен(м);
         if (арбалетЗаряжен || м.isUsingItem() && м.getActiveItem().isOf(Items.BOW) && м.getItemUseTime() >= 4) {
            boolean начат = сейчас <= this.вбокДо;
            if (!начат) {
               int сторона = -this.вбокСторона;
               Fight.Бок туда = боком(who, лицом, вперёд, сторона);
               Fight.Бок обратно = боком(who, лицом, вперёд, -сторона);
               if (туда == Fight.Бок.НЕЛЬЗЯ || туда == Fight.Бок.СТУПЕНЬКА && обратно == Fight.Бок.РОВНО) {
                  сторона = -сторона;
               }

               Fight.Бок бок = боком(who, лицом, вперёд, сторона);
               if (бок == Fight.Бок.СТУПЕНЬКА || арбалетЗаряжен || м.getItemUseTime() >= 12) {
                  начат = true;
                  this.вбокСторона = сторона;
                  ActionLog.вбок(
                     who,
                     м,
                     м.getItemUseTime(),
                     бок == Fight.Бок.НЕЛЬЗЯ
                        ? "некуда: по бокам стена, яма или вода"
                        : (сторона > 0 ? "боком влево" : "боком вправо") + (бок == Fight.Бок.СТУПЕНЬКА ? ", на ступеньку" : "")
                  );
               }
            }

            if (начат) {
               this.вбокДо = сейчас + 5L;
            }
         }

         if (сейчас > this.вбокДо) {
            return false;
         }

         if (боком(who, лицом, вперёд, this.вбокСторона) == Fight.Бок.НЕЛЬЗЯ) {
            if (боком(who, лицом, вперёд, -this.вбокСторона) == Fight.Бок.НЕЛЬЗЯ) {
               return false;
            }

            this.вбокСторона = -this.вбокСторона;
         }

         if (who.isOnGround() && ступенькаВпереди(who, лицом, вперёд, this.вбокСторона)) {
            who.setSprinting(false);
            who.getJumpControl().setActive();
         }

         if (who.цельХода() != null || who.ищетДорогу()) {
            who.stop();
         }

         this.куда = null;
         who.setYaw(лицом);
         who.setBodyYaw(лицом);
         who.ходом(вперёд, this.вбокСторона, 0.28 / (2.158 * who.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED)));
         who.опуститьЩит();
         if (даль <= 2.6 && сейчас >= this.готовВ && who.canSee(м)) {
            this.ударить(who, м, сейчас, падает(who));
         }

         return true;
      } else {
         return false;
      }
   }

   private boolean держатьСпереди(BoryaEntity who, MobEntity м, long сейчас) {
      if (Снаряжение.умеетЩит(who) && сейчас >= this.спередиНеДо) {
         List<MobEntity> злые = new ArrayList<>();
         MobEntity ближний = null;

         for (MobEntity з : who.враги().злые()) {
            if (!Enemies.стрелок(з) || !арбалет(з)) {
               double даль = з.distanceTo(who);
               if (з.isAlive() && даль <= 10.0 && (наБорю(who, з) || даль <= 4.0)) {
                  злые.add(з);
                  ближний = ближний != null && !(даль < ближний.distanceTo(who)) ? ближний : з;
               }
            }
         }

         if (злые.size() < 2) {
            this.спередиС = -1L;
            return false;
         }

         double гx = м.getX() - who.getX();
         double гz = м.getZ() - who.getZ();
         double гд = Math.max(0.01, Math.hypot(гx, гz));
         double порог = Math.cos(Math.toRadians(70.0));
         boolean всеСпереди = true;

         for (MobEntity з : злые) {
            double x = з.getX() - who.getX();
            double z = з.getZ() - who.getZ();
            double д = Math.max(0.01, Math.hypot(x, z));
            всеСпереди &= (x * гx + z * гz) / (д * гд) >= порог;
         }

         if (всеСпереди) {
            this.спередиС = -1L;
            return false;
         }

         if (this.спередиС < 0L) {
            this.спередиС = сейчас;
         } else if (сейчас - this.спередиС > 60L) {
            this.спередиС = -1L;
            this.спередиНеДо = сейчас + 60L;
            return false;
         }

         double cx = 0.0;
         double cz = 0.0;

         for (MobEntity з : злые) {
            cx += з.getX() / злые.size();
            cz += з.getZ() / злые.size();
         }

         double ux = who.getX() - cx;
         double uz = who.getZ() - cz;
         if (Math.hypot(ux, uz) < 0.5) {
            ux = who.getX() - ближний.getX();
            uz = who.getZ() - ближний.getZ();
         }

         double ud = Math.max(0.01, Math.hypot(ux, uz));
         ux /= ud;
         uz /= ud;
         double надо = 0.0;

         for (MobEntity з : злые) {
            double вдоль = (з.getX() - cx) * ux + (з.getZ() - cz) * uz;
            double поперёк = Math.abs((з.getX() - cx) * -uz + (з.getZ() - cz) * ux);
            надо = Math.max(надо, вдоль + поперёк / Math.tan(Math.toRadians(60.0)));
         }

         BlockPos туда = BlockPos.ofFloored(cx + ux * (надо + 1.0), who.getY(), cz + uz * (надо + 1.0));
         if (ближний.distanceTo(who) <= 2.5 && who.снаряжение().достатьЩит(who)) {
            who.поднятьЩит();
         } else {
            who.опуститьЩит();
         }

         if (who.цельХода() != null || who.ищетДорогу()) {
            who.stop();
         }

         this.куда = null;
         if (!Fear.лицомК(who, м, туда)) {
            this.спередиС = -1L;
            this.спередиНеДо = сейчас + 60L;
            return false;
         }

         if (who.distanceTo(м) <= 2.6 && сейчас >= this.готовВ && who.canSee(м)) {
            who.опуститьЩит();
            this.ударить(who, м, сейчас, падает(who));
         }

         return true;
      } else {
         return false;
      }
   }

   private boolean вТолпе(BoryaEntity who, MobEntity м, double даль, long сейчас) {
      if (м instanceof CreeperEntity) {
         this.толпаЖдётС = -1L;
         return false;
      }

      List<MobEntity> злые = new ArrayList<>();
      MobEntity ближний = null;

      for (MobEntity з : who.враги().злые()) {
         if (з.isAlive() && !(з instanceof CreeperEntity) && наБорю(who, з) && з.distanceTo(who) <= 8.0) {
            злые.add(з);
            ближний = ближний != null && !(з.distanceTo(who) < ближний.distanceTo(who)) ? ближний : з;
         }
      }

      if (злые.size() < 2) {
         this.толпаЖдётС = -1L;
         return false;
      }

      if (ближний.distanceTo(who) < 2.0 && this.отТолпы(who, м, злые, ближний)) {
         if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
            who.stop();
         }

         this.куда = null;
         this.толпаЖдётС = -1L;
         if (даль <= 2.6 && сейчас >= this.готовВ && who.canSee(м)) {
            who.опуститьЩит();
            this.ударить(who, м, сейчас, падает(who));
         }

         return true;
      } else {
         if (даль <= 2.6) {
            this.толпаЖдётС = -1L;
            return false;
         }

         boolean движутся = false;

         for (MobEntity з : злые) {
            движутся |= !з.isAiDisabled() && Math.hypot(з.getX() - з.prevX, з.getZ() - з.prevZ) > 0.02;
         }

         if (!движутся) {
            this.толпаЖдётС = -1L;
            return false;
         }

         if (this.толпаЖдётС < 0L) {
            this.толпаЖдётС = сейчас;
         }

         if (сейчас - this.толпаЖдётС > 60L) {
            return false;
         }

         if (who.цельХода() != null || who.ищетДорогу()) {
            who.stop();
         }

         this.куда = null;
         return true;
      }
   }

   private boolean отТолпы(BoryaEntity who, MobEntity м, List<MobEntity> злые, MobEntity ближний) {
      double cx = 0.0;
      double cz = 0.0;

      for (MobEntity з : злые) {
         cx += з.getX() / злые.size();
         cz += з.getZ() / злые.size();
      }

      double ux = who.getX() - cx;
      double uz = who.getZ() - cz;
      if (Math.hypot(ux, uz) < 0.5) {
         ux = who.getX() - ближний.getX();
         uz = who.getZ() - ближний.getZ();
      }

      double ud = Math.max(0.01, Math.hypot(ux, uz));
      BlockPos туда = BlockPos.ofFloored(who.getX() + ux / ud * 2.0, who.getY(), who.getZ() + uz / ud * 2.0);
      return Fear.лицомК(who, м, туда);
   }

   private static Fight.Бок боком(BoryaEntity who, float лицом, float вперёд, int сторона) {
      Fight.Бок итог = Fight.Бок.РОВНО;

      for (int шаг = 1; шаг <= 2; шаг++) {
         BlockPos земля = землёйПоХоду(who, лицом, вперёд, сторона, 0.8 * шаг);
         if (земля == null) {
            return Fight.Бок.НЕЛЬЗЯ;
         }

         if (земля.getY() > who.getBlockY()) {
            BlockPos над = who.getBlockPos().up(2);
            if (!Terrain.passable(who.getWorld(), над) || !Terrain.passable(who.getWorld(), над.up())) {
               return Fight.Бок.НЕЛЬЗЯ;
            }

            итог = Fight.Бок.СТУПЕНЬКА;
         }
      }

      return итог;
   }

   private static boolean ступенькаВпереди(BoryaEntity who, float лицом, float вперёд, int сторона) {
      BlockPos земля = землёйПоХоду(who, лицом, вперёд, сторона, 1.4);
      return земля != null && земля.getY() == who.getBlockY() + 1;
   }

   private static BlockPos землёйПоХоду(BoryaEntity who, float лицом, float вперёд, int сторона, double даль) {
      double sin = MathHelper.sin(лицом * (float) (Math.PI / 180.0));
      double cos = MathHelper.cos(лицом * (float) (Math.PI / 180.0));
      double x = сторона * cos - вперёд * sin;
      double z = вперёд * cos + сторона * sin;
      double длина = Math.max(0.01, Math.hypot(x, z));
      BlockPos земля = Spots.ground(
         who.getWorld(),
         MathHelper.floor(who.getX() + x / длина * даль),
         MathHelper.floor(who.getZ() + z / длина * даль),
         who.getBlockY(),
         2,
         1,
         who.getHeight()
      );
      return земля != null && !Terrain.burning(who.getWorld(), земля) && !Terrain.burning(who.getWorld(), земля.down()) ? земля : null;
   }

   private static boolean наЛинии(BoryaEntity who, MobEntity м) {
      Vec3d от = who.getEyePos();
      Vec3d до = м.getEyePos();

      for (PlayerEntity ты : who.getWorld().getPlayers()) {
         if (!ты.isSpectator() && мешает(ты, от, до)) {
            return true;
         }
      }

      for (LivingEntity кто : who.getWorld()
         .getEntitiesByClass(
            LivingEntity.class,
            new Box(от, до).expand(1.0),
            к -> к != who && к != м && к.isAlive() && !(к instanceof PlayerEntity) && !(к instanceof MobEntity моб && Enemies.злой(моб))
         )) {
         if (мешает(кто, от, до)) {
            return true;
         }
      }

      return false;
   }

   private static boolean мешает(LivingEntity кто, Vec3d от, Vec3d до) {
      Box кругом = кто.getBoundingBox().expand(0.5);
      return кругом.contains(от) || кругом.raycast(от, до).isPresent();
   }

   private void выстрел(BoryaEntity who, MobEntity м, long сейчас) {
      who.clearActiveItem();
      this.готовВ = сейчас + 10L;
      ItemStack лук = who.getMainHandStack();
      PersistentProjectileEntity стрела = ProjectileUtil.createArrowProjectile(who, new ItemStack(Items.ARROW), 1.0F, лук);
      стрела.pickupType = Снаряжение.бесконечный(лук) ? PickupPermission.CREATIVE_ONLY : PickupPermission.ALLOWED;
      double кудаX = м.getX() - who.getX();
      double кудаZ = м.getZ() - who.getZ();
      double вдаль = Math.max(0.01, Math.hypot(кудаX, кудаZ));
      стрела.refreshPositionAfterTeleport(who.getX() + кудаX / вдаль * 0.5, who.getEyeY() - 0.2, who.getZ() + кудаZ / вдаль * 0.5);
      кудаX = м.getX() - стрела.getX();
      кудаZ = м.getZ() - стрела.getZ();
      стрела.setVelocity(кудаX, м.getBodyY(0.3333) - стрела.getY() + Math.hypot(кудаX, кудаZ) * 0.2, кудаZ, 1.6F, 2.0F);
      who.playSound(SoundEvents.ENTITY_ARROW_SHOOT, 1.0F, 1.0F / (who.getRandom().nextFloat() * 0.4F + 0.8F));
      who.getWorld().spawnEntity(стрела);
      Снаряжение.минусСтрела(who, лук);
      лук.damage(1, who, EquipmentSlot.MAINHAND);
      if (who.getMainHandStack().isEmpty()) {
         McFriend.LOGGER.info("Боря: лук сломался");
         Remark.сказать(who, Lines.БОЙ_СЛОМАЛОСЬ, this, Set.of("лук"));
      } else if (!Снаряжение.естьСтрелы(who)) {
         McFriend.LOGGER.info("Боря: стрелы кончились");
         Remark.сказать(who, Lines.БОЙ_СТРЕЛ_НЕТ, this);
      }

      БОРЯ_БИЛ.put(м.getUuid(), who);
      this.побил(м);
      this.мойУрон.merge(м.getUuid(), 3.0F, Float::sum);
      this.бил = true;
      this.ударов++;
   }

   private void подойти(BoryaEntity who, MobEntity м, long сейчас) {
      if (this.доставалС < 0L) {
         this.доставалС = сейчас;
      }

      if (сейчас - this.доставалС > 200L) {
         McFriend.LOGGER.info("Боря: драка — {} не достать, бросаю", м.getName().getString());
         this.неБратьсяДо = сейчас + 100L;
         this.кончилось = true;
      } else {
         BlockPos там = м.getBlockPos();
         boolean стрелок = Enemies.стрелок(м);
         boolean наНего = наБорю(who, м);
         boolean щит = стрелок && Снаряжение.умеетЩит(who);
         if (щит && наНего && (целится(м) || летит(who, м)) && who.снаряжение().достатьЩит(who)) {
            who.поднятьЩит();
         } else if (!стрелок && наНего && who.distanceTo(м) <= 4.0 && Снаряжение.умеетЩит(who) && who.снаряжение().достатьЩит(who)) {
            who.поднятьЩит();
         } else {
            who.опуститьЩит();
         }

         boolean уехал = this.куда == null || там.getSquaredDistance(this.куда) > 2.25;
         if (уехал && сейчас - this.послалВ >= 10L) {
            this.послалВ = сейчас;
            this.куда = там;
            who.hurry(true);
            who.догоняет(who.distanceTo(м) > 6.0);
            who.sendTo(там);
         }
      }
   }

   private boolean прыгнуть(BoryaEntity who, MobEntity м, long сейчас) {
      if (Снаряжение.умеетПрыжок(who) && сейчас >= this.безПрыжкаДо && who.isOnGround() && !who.isTouchingWater() && !who.isInLava() && !who.isClimbing()) {
         if (м instanceof CreeperEntity крипер && Enemies.шипит(крипер) && !успеет(who, крипер, 12)) {
            return false;
         } else {
            double шёл = шёлКБоре(who, м);
            if (!(поЗемле(who, м) - шёл * 6.0 > 2.6) && !достанет(who, м, шагКБоре(who, м, шёл))) {
               for (MobEntity з : who.враги().злые()) {
                  if (з != м && з.isAlive() && наБорю(who, з) && достанет(who, з, шагКБоре(who, з, шёлКБоре(who, з)))) {
                     return false;
                  }
               }

               BlockPos над = who.getBlockPos().up(2);
               if (Terrain.passable(who.getWorld(), над) && Terrain.passable(who.getWorld(), над.up())) {
                  who.setSprinting(false);
                  who.setVelocity(0.0, who.getVelocity().y, 0.0);
                  this.отходит = 0;
                  who.getJumpControl().setActive();
                  this.прыгнулВ = сейчас;
                  this.прыгнулНа = who.getBlockPos();
                  return true;
               } else {
                  return false;
               }
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean падает(BoryaEntity who) {
      return Снаряжение.умеетПрыжок(who) && !who.isOnGround() && who.getVelocity().y < 0.0 && !who.isTouchingWater() && !who.isClimbing();
   }

   private boolean вПрыжке(BoryaEntity who, MobEntity м, long сейчас) {
      if (who.isOnGround()) {
         return сейчас - this.прыгнулВ <= 2L;
      }

      if (сейчас - this.прыгнулВ > 16L) {
         this.прыгнулВ = -1L;
         return false;
      }

      if (сейчас >= this.готовВ && who.getVelocity().y < 0.0 && поЗемле(who, м) <= 3.0 && who.canSee(м)) {
         who.опуститьЩит();
         this.прыгнулВ = -1L;
         this.ударить(who, м, сейчас, true);
         Fear.назадВПрыжке(who, м, this.прыгнулНа);
      }

      return true;
   }

   private static double шёлКБоре(BoryaEntity who, MobEntity м) {
      double dx = who.getX() - м.getX();
      double dz = who.getZ() - м.getZ();
      double даль = Math.max(0.01, Math.hypot(dx, dz));
      return ((м.getX() - м.prevX) * dx + (м.getZ() - м.prevZ) * dz) / даль;
   }

   private static double шагКБоре(BoryaEntity who, MobEntity м, double шёл) {
      if (!м.isAiDisabled() && Threat.наКого(м) == who) {
         double скорость = м.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
         return Math.max(шёл, 2.158 * скорость * скорость);
      } else {
         return шёл;
      }
   }

   private static boolean достанет(BoryaEntity who, MobEntity м, double шаг) {
      double dx = who.getX() - м.getX();
      double dz = who.getZ() - м.getZ();
      double даль = Math.max(0.01, Math.hypot(dx, dz));
      double сдвиг = Math.max(0.0, Math.min(даль, шаг * 6.0));
      double вбок = Math.sqrt(2.04) - 0.6 + 0.15;
      return м.getBoundingBox().offset(dx / даль * сдвиг, 0.0, dz / даль * сдвиг).expand(вбок, 0.0, вбок).intersects(who.getBoundingBox());
   }

   private static double поЗемле(LivingEntity кто, LivingEntity до) {
      return Math.hypot(до.getX() - кто.getX(), до.getZ() - кто.getZ());
   }

   private void ударить(BoryaEntity who, MobEntity м, long сейчас, boolean вПрыжке) {
      this.готовВ = сейчас + 12L;
      this.отходит = 8;
      who.swingHand(Hand.MAIN_HAND);
      float было = м.getHealth();
      ItemStack меч = who.getMainHandStack();
      boolean мечом = Снаряжение.ступеньМеча(меч) > 0;
      float сила = мечом ? Снаряжение.урон(меч, м) : 2.0F;
      boolean размах = мечом && Снаряжение.умеетРазмах(who);
      БОРЯ_БИЛ.put(м.getUuid(), who);
      boolean крипер = м instanceof CreeperEntity;
      if (крипер) {
         this.отскокДо = сейчас + 30L;
      }

      PlayerEntity былНа = Threat.наКого(м) instanceof PlayerEntity на ? на : null;
      boolean попал = м.damage(who.getDamageSources().mobAttack(who), вПрыжке ? сила * 1.5F : сила);
      ActionLog.бьёт(who, м, попал, было, м.getHealth(), вПрыжке);
      if (попал) {
         големНаТебе(м, былНа);
      }

      if (попал) {
         if (крипер) {
            м.takeKnockback(0.5, who.getX() - м.getX(), who.getZ() - м.getZ());
         }

         who.onAttacking(м);
         if (вПрыжке && who.getWorld() instanceof ServerWorld мир) {
            мир.getChunkManager().sendToOtherNearbyPlayers(who, new EntityAnimationS2CPacket(м, 4));
            who.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 1.0F);
         } else {
            who.playSound(мечом ? SoundEvents.ENTITY_PLAYER_ATTACK_STRONG : SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, 1.0F, 1.0F);
         }

         this.мойУрон.merge(м.getUuid(), Math.max(0.0F, было - м.getHealth()), Float::sum);
         this.побил(м);
         this.бил = true;
         this.ударов++;
         if (размах) {
            this.размах(who, м, сила);
         }

         if (мечом) {
            меч.damage(1, who, EquipmentSlot.MAINHAND);
            if (who.getMainHandStack().isEmpty()) {
               McFriend.LOGGER.info("Боря: меч сломался");
               Remark.сказать(who, Lines.БОЙ_СЛОМАЛОСЬ, this, Set.of("меч"));
               who.снаряжение().достатьМеч(who, м);
            }
         }
      }
   }

   private void размах(BoryaEntity who, MobEntity м, float сила) {
      boolean задел = false;

      for (MobEntity другой : who.getWorld()
         .getEntitiesByClass(MobEntity.class, м.getBoundingBox().expand(1.0, 0.25, 1.0), д -> д != м && д.isAlive() && Enemies.злой(д))) {
         LivingEntity на = Threat.наКого(другой);
         if ((на == who || на instanceof PlayerEntity) && !(who.squaredDistanceTo(другой) > 9.0)) {
            float было = другой.getHealth();
            БОРЯ_БИЛ.put(другой.getUuid(), who);
            PlayerEntity другойНа = Threat.наКого(другой) instanceof PlayerEntity тот ? тот : null;
            if (другой.damage(who.getDamageSources().mobAttack(who), сила / 2.0F)) {
               големНаТебе(другой, другойНа);
               другой.takeKnockback(0.4, who.getX() - другой.getX(), who.getZ() - другой.getZ());
               this.мойУрон.merge(другой.getUuid(), Math.max(0.0F, было - другой.getHealth()), Float::sum);
               this.побил(другой);
               задел = true;
            }
         }
      }

      if (задел && who.getWorld() instanceof ServerWorld мир) {
         double кудаX = м.getX() - who.getX();
         double кудаZ = м.getZ() - who.getZ();
         double даль = Math.max(0.01, Math.hypot(кудаX, кудаZ));
         who.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0F, 1.0F);
         мир.spawnParticles(
            ParticleTypes.SWEEP_ATTACK, who.getX() + кудаX / даль, who.getBodyY(0.5), who.getZ() + кудаZ / даль, 0, кудаX / даль, 0.0, кудаZ / даль, 0.0
         );
      }
   }

   private boolean задел(BoryaEntity who, MobEntity м, long сейчас) {
      if (this.бил
         && Threat.наКого(м) instanceof PlayerEntity
         && Уверенность.вплотную(м)
         && м.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE) != null
         && !големЦел(м)) {
         if (this.задетьВ < 0L) {
            this.задетьВ = сейчас + 60L + who.getRandom().nextInt(41);
         }

         if (сейчас < this.задетьВ) {
            return false;
         }

         this.задетьВ = сейчас + 60L + who.getRandom().nextInt(41);
         float угол = (float)(Math.atan2(who.getZ() - м.getZ(), who.getX() - м.getX()) * 180.0 / Math.PI) - 90.0F;
         м.setYaw(угол);
         м.setHeadYaw(угол);
         м.setBodyYaw(угол);
         м.swingHand(Hand.MAIN_HAND);
         boolean попал = м.tryAttack(who);
         McFriend.LOGGER
            .info(
               "Боря: {} на тебе задел меня, попал {}, здоровье {}",
               new Object[]{м.getName().getString(), попал, String.format(Locale.ROOT, "%.1f", who.getHealth())}
            );
         return попал;
      } else {
         return false;
      }
   }

   static boolean големЦел(MobEntity м) {
      return м instanceof IronGolemEntity && м.getHealth() > м.getMaxHealth() / 2.0F;
   }

   private static void големНаТебе(MobEntity м, PlayerEntity былНа) {
      if (былНа != null && былНа.isAlive() && големЦел(м)) {
         м.setAttacker(былНа);
         if (м instanceof Angerable злится) {
            злится.setAngryAt(былНа.getUuid());
         }

         м.setTarget(былНа);
      }
   }

   private void вражда(BoryaEntity who, MobEntity м, long сейчас) {
      PlayerEntity ты = who.getWorld().getClosestPlayer(who, 32.0);
      float мой = this.мойУрон.getOrDefault(м.getUuid(), 0.0F);
      float твой = ты == null ? 0.0F : ТВОЙ_УРОН.getOrDefault(м.getUuid(), 0.0F);
      boolean заТобой = this.изЗаСпины && ты != null && ты.canTakeDamage();
      if (мой <= 0.0F && твой <= 0.0F && !заТобой) {
         this.наКого = Threat.наКого(м);
      } else {
         LivingEntity должен = (LivingEntity)(!(твой > мой) && !заТобой ? who : ты);
         if (должен == who && ты != null && големЦел(м)) {
            должен = ты;
         }

         if (заТобой) {
            for (MobEntity другой : who.враги().злые()) {
               if (другой != м && другой.isAlive() && другой.getTarget() == who && Уверенность.вплотную(другой)) {
                  другой.setTarget(ты);
               }
            }
         }

         if (должен != this.наКого) {
            boolean заСпиной = ты != null && who.distanceTo(ты) < 3.0;
            if (this.наКого == null || !this.наКого.isAlive() || сейчас - this.переключилВ >= (заСпиной ? 20 : 100)) {
               this.наКого = должен;
               this.переключилВ = сейчас;
            }
         }

         if (this.наКого != null && this.наКого.isAlive() && м.getTarget() != this.наКого) {
            м.setTarget(this.наКого);
         }
      }
   }

   private void победил(BoryaEntity who) {
      this.кончилось = true;
      boolean ещё = this.изЗаСпины && !злыхНет(who);
      double былоТруднее = this.труднее;
      if (this.бил && !this.криперРванул) {
         boolean вместе = this.цель != null && ТВОЙ_УРОН.containsKey(this.цель.getUuid());
         McFriend.LOGGER
            .info(
               "Боря: драка кончилась, ударов {}, злых {}, здоровье {}{}",
               new Object[]{this.ударов, this.битые.size(), String.format(Locale.ROOT, "%.1f", who.getHealth()), вместе ? ", вместе с тобой" : ""}
            );
         Set<String> метки = new HashSet<>();
         метки.add(Уверенность.тон(this.труднее));
         метки.add(this.битые.size() > 1 ? "много злых" : "один злой");
         if (вместе) {
            метки.add("вместе");
         }

         if (this.группыБитых.size() == 1
            && (this.группыБитых.contains("крипер") || this.группыБитых.contains("скелет") || this.группыБитых.contains("ведьма"))) {
            метки.addAll(this.группыБитых);
         }

         if (this.группыБитых.size() == 1 && this.группыБитых.contains("ведьма")) {
            Remark.сказать(who, Lines.БОЙ_ПОБЕДИЛ, this, метки, Set.of("ведьма"));
         } else {
            Remark.сказать(who, Lines.БОЙ_ПОБЕДИЛ, this, метки);
         }
      }

      this.забыть();
      this.изЗаСпины = ещё;
      if (ещё) {
         this.труднее = былоТруднее;
      } else {
         this.забытьБитых();
      }
   }

   private static boolean злыхНет(BoryaEntity who) {
      return who.враги().злые().stream().noneMatch(м -> м.isAlive() && м.distanceTo(who) <= 40.0);
   }

   private void бросил(BoryaEntity who, MobEntity м, boolean отУдара) {
      this.кончилось = true;
      long сейчас = who.getWorld().getTime();
      this.неБратьсяДо = сейчас + 100L;
      this.бежитЗаСпинуС = сейчас;
      Set<String> метки = new HashSet<>(Enemies.про(м));
      метки.add(!отУдара && !(who.getHealth() < who.getMaxHealth() * 0.6F) ? "ещё" : "ранен");
      boolean помогал = this.бил && ТВОЙ_УРОН.containsKey(м.getUuid());
      McFriend.LOGGER
         .info(
            "Боря: бросаю драку — сумма {} из {}, здоровье {}",
            new Object[]{
               String.format(Locale.ROOT, "%.1f", Уверенность.сумма(who, м)),
               String.format(Locale.ROOT, "%.1f", Уверенность.запас(who)),
               String.format(Locale.ROOT, "%.1f", who.getHealth())
            }
         );
      Remark.сказать(who, помогал ? Lines.БОЙ_ИЗВИНИ : Lines.БОЙ_БРОСАЮ, this, метки);
      double былоТруднее = Math.min(this.труднее, Уверенность.сильнее(who, м));
      this.забыть();
      this.труднее = былоТруднее;
      this.изЗаСпины = true;
   }

   private void забыть() {
      this.цель = null;
      this.бил = false;
      this.криперРванул = false;
      this.отскокСказанПро = null;
      this.щитСказанПро = null;
      this.летятВБорю.clear();
      this.труднее = Double.MAX_VALUE;
      this.ударов = 0;
      this.наКого = null;
      this.мойУрон.clear();
      this.задетьВ = -1L;
      this.фразаДракиВ = -1L;
   }

   @Override
   public boolean done(BoryaEntity who) {
      return this.кончилось;
   }

   @Override
   public void end(BoryaEntity who) {
      this.сбилиВ = !this.кончилось && who.tasks().вытесняет() == null ? who.getWorld().getTime() : -1L;
      this.доСмерти = false;
      if (who.isUsingItem()) {
         who.clearActiveItem();
      }

      who.дерётся(false);
      who.безЛопаты(false);
      who.hurry(false);
      who.догоняет(false);
      who.eyes().отпустить();
      if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
         who.stop();
      }
   }

   private enum Бок {
      НЕЛЬЗЯ,
      РОВНО,
      СТУПЕНЬКА;
   }
}
