package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.drop.Drops;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.LightType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;

public final class ПодЗемлёй {
   public static volatile boolean намёкСейчас;
   static final double ДАЛЬ = 16.0;
   static final double ТЫ_ДАЛЬШЕ = 16.0;
   static final long ВИД_РАЗ_В = 2400L;
   static final long УГОЛЬ_РАЗ_В = 3600L;
   static final long МНОГО_РАЗ_В = 2400L;
   static final double ЖИЛА = 3.0;
   static final int ПОЛНО = 3;
   static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
   static final int ТЕМНО = 3;
   private final Map<ПодЗемлёй.Руда, Long> назвалВ = new EnumMap<>(ПодЗемлёй.Руда.class);
   private final Set<ПодЗемлёй.Руда> называл = EnumSet.noneOf(ПодЗемлёй.Руда.class);
   private final Set<BlockPos> названные = new HashSet<>();
   private final Set<BlockPos> тыЛомал = new HashSet<>();
   static final int ЖИЛА_ДАЛЬ = 8;
   static final int ЖИЛА_БЛОКОВ = 64;
   static final long ЛАВА_РАЗ_В = 1200L;
   private long лаваВ = -1200L;
   private long многоВ = -2400L;
   private ПодЗемлёй.Показ ждёт;
   public static volatile boolean последняяЛаваПод;
   static final double ОБРОНИЛ = 10.0;
   static final long ПОМНИТ_ВЫКОПАЛ = 6000L;
   static final long НАВЕРХУ = 40L;
   private final List<ПодЗемлёй.Выкопал> выкопал = new ArrayList<>();
   private ItemEntity обронил;
   private final Set<UUID> недостал = new HashSet<>();
   private final Map<Item, Integer> твоя = new LinkedHashMap<>();
   private long тыНаверхуС = -1L;
   static final double ОТДАТЬ_ИЩЕТ = 64.0;
   private final Map<UUID, Long> слушал = new HashMap<>();
   static final long СЛУШАТЬ_РАЗ_В = 400L;
   private long слушалВ = -400L;
   static final double ЗА_СТЕНОЙ = 8.0;
   static final int МНОГО_ЗЛЫХ = 3;
   private MobEntity слышен;
   static final double НАЗВАТЬ = 0.6666666666666666;
   static final long ТЕМНОТА_РАЗ_В = 1800L;
   static final double ТЕМНОТА_БЛИЖЕ = 16.0;
   static final long ТЕМНОТА_ПОМНИТ = 6000L;
   private final Map<String, Long> темнотаВид = new HashMap<>();
   private final Map<UUID, Long> темнотаПро = new HashMap<>();
   private Vec3d тыГде;
   private Vec3d тыШёл = Vec3d.ZERO;
   static final double ИДЁШЬ = 0.4;
   static final double ЗВЕРЬ_ДАЛЬ = 12.0;
   static final long СПОКОЙНО = 100L;
   private ПодЗемлёй.Встреча встреча;
   private final Map<Identifier, String> вспомнить = new LinkedHashMap<>();
   private long злойЖдёмВ = -4611686018427387904L;
   static final long ПРИМЕТА_РАЗ_В = 2400L;
   static final long ГРАВИЙ_РАЗ_В = 1200L;
   static final int КАПЛИ_ДАЛЬ = 8;
   static final int ЛАВА_СЛЫШНО = 8;
   private final Map<String, Long> приметаВ = new HashMap<>();
   private final Set<BlockPos> капалоГде = new HashSet<>();
   static final double НАВЕРХУ_С = 3.0;
   static final double ВНИЗУ_ДО = -2.0;
   static final double ПОД_НОГАМИ = 4.0;

   public static ПодЗемлёй.Руда руда(BlockState state) {
      if (state.isIn(BlockTags.COAL_ORES)) {
         return ПодЗемлёй.Руда.УГОЛЬ;
      } else if (state.isIn(BlockTags.IRON_ORES)) {
         return ПодЗемлёй.Руда.ЖЕЛЕЗО;
      } else if (state.isIn(BlockTags.REDSTONE_ORES)) {
         return ПодЗемлёй.Руда.КРАСНАЯ;
      } else if (state.isIn(BlockTags.LAPIS_ORES)) {
         return ПодЗемлёй.Руда.ЛАЗУРИТ;
      } else if (state.isIn(BlockTags.GOLD_ORES)) {
         return ПодЗемлёй.Руда.ЗОЛОТО;
      } else if (state.isIn(BlockTags.EMERALD_ORES)) {
         return ПодЗемлёй.Руда.ИЗУМРУД;
      } else {
         return state.isIn(BlockTags.DIAMOND_ORES) ? ПодЗемлёй.Руда.АЛМАЗ : null;
      }
   }

   public ПодЗемлёй.Показ ждёт() {
      return this.ждёт;
   }

   public ПодЗемлёй.Показ взять() {
      ПодЗемлёй.Показ п = this.ждёт;
      this.ждёт = null;
      return п;
   }

   public boolean показГоден(BoryaEntity who, double отМеста) {
      ПодЗемлёй.Показ п = this.ждёт;
      if (п == null) {
         return false;
      } else {
         boolean много = п.нужно().contains("много");
         if (!много && руда(who.getWorld().getBlockState(п.где())) == null) {
            McFriend.LOGGER.info("Боря: под землёй — руды {} уже нет, молчу про неё", п.где().toShortString());
            this.ждёт = null;
            return false;
         } else if (п.откуда() != null && who.getPos().distanceTo(п.откуда()) > отМеста) {
            McFriend.LOGGER.info("Боря: под землёй — ушёл от места, где заметил руду {}, дальше {} бл, молчу про неё", п.где().toShortString(), (int)отМеста);
            this.ждёт = null;
            return false;
         } else {
            return true;
         }
      }
   }

   public ПодЗемлёй.Показ взятьСейчас(BoryaEntity who) {
      ПодЗемлёй.Показ п = this.взять();
      if (п != null && !п.нужно().contains("много")) {
         World мир = who.getWorld();
         BlockPos блок = ближнийВЖиле(мир, who, п.где());
         Map<String, String> слова = new HashMap<>(п.слова());
         if (слова.containsKey("где")) {
            слова.put("где", где(who, блок));
         }

         return new ПодЗемлёй.Показ(блок, Vec3d.ofCenter(блок), п.вид(), п.нужно(), Map.copyOf(слова), п.когда(), п.взгляд(), п.голос(), п.откуда());
      } else {
         return п;
      }
   }

   static BlockPos ближнийВЖиле(World мир, BoryaEntity who, BlockPos где) {
      ПодЗемлёй.Руда какая = руда(мир.getBlockState(где));
      if (какая == null) {
         return где;
      }

      Vec3d глаза = who.getEyePos();
      BlockPos лучшая = где;
      double ближе = Vec3d.ofCenter(где).squaredDistanceTo(глаза);
      int r = (int)Math.ceil(3.0);
      Mutable к = new Mutable();

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               к.set(где.getX() + dx, где.getY() + dy, где.getZ() + dz);
               if (!(к.getSquaredDistance(где) > 9.0) && руда(мир.getBlockState(к)) == какая) {
                  double д = Vec3d.ofCenter(к).squaredDistanceTo(глаза);
                  if (д < ближе && видит(мир, who, к)) {
                     ближе = д;
                     лучшая = к.toImmutable();
                  }
               }
            }
         }
      }

      return лучшая;
   }

   public static void подключить() {
      AttackBlockCallback.EVENT.register((AttackBlockCallback)(ты, мир, рука, где, сторона) -> {
         if (мир instanceof ServerWorld сервер && !ты.isSpectator()) {
            if (мир.getBlockState(где.up()).isOf(Blocks.GRAVEL)) {
               for (BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, ты.getBoundingBox().expand(16.0))) {
                  боря.подЗемлёй().гравийНад(боря, где.up());
               }
            }

            ПодЗемлёй.Руда какая = руда(мир.getBlockState(где));
            if (какая != null) {
               Set<BlockPos> жила = жила(мир, где, какая);

               for (BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, new Box(где).expand(18.0))) {
                  боря.подЗемлёй().тыЛомаешь(боря, где, жила);
               }
            }
         }

         return ActionResult.PASS;
      });
      PlayerBlockBreakEvents.AFTER.register((After)(мир, ты, где, что, блок) -> {
         if (мир instanceof ServerWorld сервер && !ты.isSpectator()) {
            for (BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, ты.getBoundingBox().expand(16.0))) {
               боря.подЗемлёй().тыСломал(боря, ты, где);
               боря.подЗемлёй().тыВыкопал(сервер, где, что);
            }
         }
      });
   }

   void тыЛомаешь(BoryaEntity who, BlockPos где, Set<BlockPos> жила) {
      this.тыЛомал.addAll(жила);
      ПодЗемлёй.Показ п = this.ждёт;
      if (п != null && !п.нужно().contains("много") && жила.stream().anyMatch(б -> б.getSquaredDistance(п.где()) <= 9.0)) {
         this.ждёт = null;
         McFriend.LOGGER.info("Боря: под землёй — ты начал ломать руду {}, молчу про неё", где.toShortString());
      }
   }

   boolean лаваПоказ(ServerWorld мир, BoryaEntity who, BlockPos где, Кирка.Решение какая) {
      long сейчас = мир.getTime();
      ПодЗемлёй.Руда рл = руда(мир.getBlockState(где));
      if (рл != null
         && this.ждёт == null
         && сейчас - this.лаваВ >= 1200L
         && !this.названные.stream().anyMatch(н -> н.getSquaredDistance(где) <= 9.0)
         && ты(who) != null) {
         this.ждёт = new ПодЗемлёй.Показ(
            где.toImmutable(),
            Vec3d.ofCenter(где),
            какая == Кирка.Решение.ЛАВА_У ? Lines.ШАХТА_ЛАВА_У : Lines.ШАХТА_ЛАВА_ЗА,
            лаваМетки(мир, какая, где),
            Map.of("где", где(who, где), "руда", рл.название),
            сейчас,
            null,
            null,
            who.getPos()
         );
         this.назвал(сейчас, рл, где);
         this.лаваВ = сейчас;
         McFriend.LOGGER
            .info(
               "Боря: под землёй — {} в {}, а у неё лава ({}): не трогаю, говорю сразу",
               new Object[]{рл.метка, где.toShortString(), какая == Кирка.Решение.ЛАВА_У ? "видна" : "за камнем"}
            );
         return true;
      } else {
         return false;
      }
   }

   static Set<String> лаваМетки(ServerWorld мир, Кирка.Решение какая, BlockPos где) {
      boolean под = какая == Кирка.Решение.ЛАВА_У && Кирка.жилаНадЛавой(мир, где);
      последняяЛаваПод = под;
      McFriend.LOGGER.info("Боря: под землёй — лава у жилы {}: {}", где.toShortString(), под ? "под ней" : "сбоку");
      return под ? Set.of("под") : Set.of();
   }

   boolean тыЛомалЖилу(BlockPos где) {
      return this.тыЛомал.stream().anyMatch(н -> н.getSquaredDistance(где) <= 9.0);
   }

   static Set<BlockPos> жила(World мир, BlockPos где, ПодЗемлёй.Руда какая) {
      Set<BlockPos> жила = new HashSet<>();
      ArrayDeque<BlockPos> очередь = new ArrayDeque<>();
      жила.add(где.toImmutable());
      очередь.add(где.toImmutable());
      int r = (int)Math.ceil(3.0);

      while (!очередь.isEmpty() && жила.size() < 64) {
         BlockPos б = очередь.poll();

         for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
               for (int dz = -r; dz <= r; dz++) {
                  BlockPos к = б.add(dx, dy, dz);
                  if (!(к.getSquaredDistance(б) > 9.0) && !(к.getSquaredDistance(где) > 64.0) && !жила.contains(к) && руда(мир.getBlockState(к)) == какая) {
                     жила.add(к);
                     очередь.add(к);
                  }
               }
            }
         }
      }

      return жила;
   }

   void тыСломал(BoryaEntity who, PlayerEntity ты, BlockPos где) {
      if (свободен(who) && Теснота.подЗемлёй(who.getWorld(), who.getBlockPos())) {
         World мир = who.getWorld();
         Vec3d глаза = who.getEyePos();
         BlockPos лучшая = null;
         ПодЗемлёй.Руда какая = null;

         for (Direction d : Direction.values()) {
            BlockPos к = где.offset(d);
            ПодЗемлёй.Руда р = руда(мир.getBlockState(к));
            if (р != null && (какая == null || какая.цена < р.цена) && !(Vec3d.ofCenter(к).distanceTo(глаза) > 16.0) && видит(мир, who, к)) {
               лучшая = к;
               какая = р;
            }
         }

         if (лучшая != null && !who.кирка().мояЖила(лучшая) && this.можноНазвать(мир.getTime(), какая, лучшая)) {
            Set<String> нужно = Set.of(какая.метка);
            Set<String> есть = this.называл.contains(какая) ? Set.of(какая.метка, "снова") : Set.of(какая.метка);
            who.смотретьПокаГоворит(Vec3d.ofCenter(лучшая), this);
            if (Remark.сказать(who, Lines.ШАХТА_ВСКРЫЛ, this, есть, нужно)) {
               this.назвал(мир.getTime(), какая, лучшая);
               who.кирка().показал(who, лучшая, какая);
               McFriend.LOGGER.info("Боря: под землёй — ты вскрыл руду: {} в {}", какая.метка, лучшая.toShortString());
            }
         }
      }
   }

   public void tick(BoryaEntity who) {
      if (who.getWorld() instanceof ServerWorld мир) {
         if (who.age % 10 == 0) {
            this.искатьОброненное(мир, who);
            this.следитьНаверху(мир, who);
         }

         if (who.age % 10 == 0) {
            this.следитьЗаТобой(who);
         }

         if (who.age % 20 == 0) {
            this.живое(мир, who);
            this.темнотаБлиже(who);
         }

         if (who.age % 40 == 0) {
            this.приметы(мир, who);
            if (this.ждёт != null && мир.getTime() - this.ждёт.когда() > 600L) {
               this.ждёт = null;
            }

            this.названные.removeIf(к -> к.getSquaredDistance(who.getBlockPos()) > 4096.0);
            this.тыЛомал.removeIf(к -> к.getSquaredDistance(who.getBlockPos()) > 4096.0);
            if (this.ждёт == null && this.встреча == null && !who.постройки().естьВстреча() && свободен(who) && Теснота.подЗемлёй(мир, who.getBlockPos())) {
               PlayerEntity ты = мир.getClosestPlayer(
                  who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive()
               );
               if (ты != null) {
                  this.осмотреть(мир, who);
               }
            }
         }
      }
   }

   private void осмотреть(ServerWorld мир, BoryaEntity who) {
      Vec3d глаза = who.getEyePos();
      BlockPos центр = BlockPos.ofFloored(глаза);
      int r = 16;
      List<BlockPos> видно = new ArrayList<>();
      Mutable к = new Mutable();

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               if (dx * dx + dy * dy + dz * dz <= r * r) {
                  к.set(центр.getX() + dx, центр.getY() + dy, центр.getZ() + dz);
                  if (руда(мир.getBlockState(к)) != null && видит(мир, who, к)) {
                     видно.add(к.toImmutable());
                  }
               }
            }
         }
      }

      if (!видно.isEmpty()) {
         видно.sort(Comparator.comparingDouble(р -> Vec3d.ofCenter(р).squaredDistanceTo(глаза)));
         List<BlockPos> жилы = new ArrayList<>();

         for (BlockPos р : видно) {
            if (жилы.stream().noneMatch(ж -> ж.getSquaredDistance(р) <= 9.0)) {
               жилы.add(р);
            }
         }

         жилы.removeIf(ж -> this.названные.stream().anyMatch(н -> н.getSquaredDistance(ж) <= 9.0));
         жилы.removeIf(ж -> this.тыЛомал.stream().anyMatch(н -> н.getSquaredDistance(ж) <= 9.0));
         PlayerEntity тыВШахте = Кирка.ты(мир, who, 64.0);
         Map<BlockPos, Кирка.Решение> решено = new HashMap<>();
         жилы.removeIf(ж -> {
            Кирка.Решение р = Кирка.вместоПоказа(мир, who, тыВШахте, ж);
            if (р != null) {
               решено.put(ж, р);
            }

            return р == Кирка.Решение.ДОБУДЕТ || р == Кирка.Решение.МОЛЧА;
         });
         if (!жилы.isEmpty()) {
            long сейчас = мир.getTime();
            if (сейчас - this.лаваВ >= 1200L) {
               BlockPos уЛавы = null;
               Кирка.Решение какая = null;

               for (BlockPos ж : жилы) {
                  Кирка.Решение р = решено.get(ж);
                  if ((р == Кирка.Решение.ЛАВА_У || р == Кирка.Решение.ЛАВА_ЗА)
                     && (уЛавы == null || Vec3d.ofCenter(ж).squaredDistanceTo(глаза) < Vec3d.ofCenter(уЛавы).squaredDistanceTo(глаза))) {
                     уЛавы = ж;
                     какая = р;
                  }
               }

               ПодЗемлёй.Руда рл = уЛавы == null ? null : руда(мир.getBlockState(уЛавы));
               if (рл != null) {
                  this.ждёт = new ПодЗемлёй.Показ(
                     уЛавы,
                     Vec3d.ofCenter(уЛавы),
                     какая == Кирка.Решение.ЛАВА_У ? Lines.ШАХТА_ЛАВА_У : Lines.ШАХТА_ЛАВА_ЗА,
                     лаваМетки(мир, какая, уЛавы),
                     Map.of("где", где(who, уЛавы), "руда", рл.название),
                     сейчас,
                     null,
                     null,
                     who.getPos()
                  );
                  this.назвал(сейчас, рл, уЛавы);
                  this.лаваВ = сейчас;
                  McFriend.LOGGER
                     .info(
                        "Боря: под землёй — {} в {}, а у неё лава ({}): не трогаю",
                        new Object[]{рл.метка, уЛавы.toShortString(), какая == Кирка.Решение.ЛАВА_У ? "видна" : "за камнем"}
                     );
                  return;
               }
            }

            if (жилы.size() >= 3 && сейчас - this.многоВ >= 2400L) {
               BlockPos ближняя = ближняя(жилы, глаза);
               this.ждёт = new ПодЗемлёй.Показ(
                  ближняя, Vec3d.ofCenter(ближняя), Lines.ШАХТА_ЗАМЕТИЛ, Set.of("много"), Map.of(), сейчас, null, null, who.getPos()
               );
               this.многоВ = сейчас;
               this.названные.addAll(жилы);
            } else {
               BlockPos лучшая = null;
               ПодЗемлёй.Руда какая = null;

               for (BlockPos ж : жилы) {
                  ПодЗемлёй.Руда р = руда(мир.getBlockState(ж));
                  if (р != null && (какая == null || какая.цена < р.цена)) {
                     лучшая = ж;
                     какая = р;
                  }
               }

               boolean другаяРядом = видно.stream().anyMatch(р -> руда(мир.getBlockState(р)) != ПодЗемлёй.Руда.УГОЛЬ);
               if (какая != null
                  && (какая != ПодЗемлёй.Руда.УГОЛЬ || жилы.size() <= 1 && !другаяРядом)
                  && !who.кирка().мояЖила(лучшая)
                  && this.можноНазвать(сейчас, какая, лучшая)) {
                  Кирка.Решение решение = решено.get(лучшая);
                  if (решение != Кирка.Решение.ЛАВА_У && решение != Кирка.Решение.ЛАВА_ЗА) {
                     BlockState какЕсть = мир.getBlockState(лучшая);
                     if (!Кирка.былаБы(who, какЕсть) || !намёкСейчас && who.getRandom().nextInt(5) != 0) {
                        if (темно(мир, лучшая)) {
                           this.ждёт = new ПодЗемлёй.Показ(
                              лучшая,
                              Vec3d.ofCenter(лучшая),
                              Lines.ШАХТА_ЗАМЕТИЛ,
                              Set.of("в темноте"),
                              Map.of("где", где(who, лучшая), "руда", какая.название),
                              сейчас,
                              какая.взгляд,
                              какая.голос,
                              who.getPos()
                           );
                        } else {
                           this.ждёт = new ПодЗемлёй.Показ(
                              лучшая,
                              Vec3d.ofCenter(лучшая),
                              Lines.ШАХТА_ЗАМЕТИЛ,
                              Set.of(какая.метка),
                              Map.of("где", где(who, лучшая)),
                              сейчас,
                              null,
                              null,
                              who.getPos()
                           );
                        }

                        this.назвал(сейчас, какая, лучшая);
                        McFriend.LOGGER
                           .info("Боря: под землёй — заметил руду: {} в {}, жил {}", new Object[]{какая.метка, лучшая.toShortString(), жилы.size()});
                     } else {
                        намёкСейчас = false;
                        this.ждёт = new ПодЗемлёй.Показ(
                           лучшая,
                           Vec3d.ofCenter(лучшая),
                           Lines.ШАХТА_НЕ_ВЗЯТЬ,
                           Set.of(),
                           Map.of("где", где(who, лучшая), "руда", какая.название, "кирка", Кирка.какаяНужна(какЕсть)),
                           сейчас,
                           null,
                           null,
                           who.getPos()
                        );
                        this.назвал(сейчас, какая, лучшая);
                        McFriend.LOGGER
                           .info("Боря: под землёй — {} в {}: была бы у меня {}", new Object[]{какая.метка, лучшая.toShortString(), Кирка.какаяНужна(какЕсть)});
                     }
                  } else {
                     this.ждёт = new ПодЗемлёй.Показ(
                        лучшая,
                        Vec3d.ofCenter(лучшая),
                        решение == Кирка.Решение.ЛАВА_У ? Lines.ШАХТА_ЛАВА_У : Lines.ШАХТА_ЛАВА_ЗА,
                        лаваМетки(мир, решение, лучшая),
                        Map.of("где", где(who, лучшая), "руда", какая.название),
                        сейчас,
                        null,
                        null,
                        who.getPos()
                     );
                     this.назвал(сейчас, какая, лучшая);
                     McFriend.LOGGER
                        .info(
                           "Боря: под землёй — {} в {}, а у неё лава ({}): не трогаю",
                           new Object[]{какая.метка, лучшая.toShortString(), решение == Кирка.Решение.ЛАВА_У ? "видна" : "за камнем"}
                        );
                  }
               }
            }
         }
      }
   }

   private boolean можноНазвать(long сейчас, ПодЗемлёй.Руда какая, BlockPos где) {
      if (this.названные.stream().anyMatch(н -> н.getSquaredDistance(где) <= 9.0)) {
         return false;
      }

      if (какая.всегда()) {
         return true;
      }

      Long было = this.назвалВ.get(какая);
      return было == null || сейчас - было >= (какая == ПодЗемлёй.Руда.УГОЛЬ ? 3600L : 2400L);
   }

   private void назвал(long сейчас, ПодЗемлёй.Руда какая, BlockPos где) {
      this.назвалВ.put(какая, сейчас);
      this.называл.add(какая);
      this.названные.add(где);
   }

   void недостал(ItemEntity e) {
      if (this.недостал.size() > 64) {
         this.недостал.clear();
      }

      this.недостал.add(e.getUuid());
   }

   static boolean рудное(ItemStack s) {
      return !s.isOf(Items.COAL)
            && !s.isOf(Items.RAW_IRON)
            && !s.isOf(Items.RAW_GOLD)
            && !s.isOf(Items.REDSTONE)
            && !s.isOf(Items.LAPIS_LAZULI)
            && !s.isOf(Items.EMERALD)
            && !s.isOf(Items.DIAMOND)
         ? s.getItem() instanceof BlockItem блок && руда(блок.getBlock().getDefaultState()) != null
         : true;
   }

   void тыВыкопал(ServerWorld мир, BlockPos где, BlockState что) {
      if (руда(что) != null) {
         this.выкопал.add(new ПодЗемлёй.Выкопал(где.toImmutable(), мир.getTime()));

         while (this.выкопал.size() > 64) {
            this.выкопал.remove(0);
         }
      }
   }

   public ItemEntity обронил() {
      return this.обронил != null && this.обронил.isAlive() ? this.обронил : null;
   }

   private boolean изВыкопанного(ItemEntity e) {
      for (ПодЗемлёй.Выкопал в : this.выкопал) {
         double dx = e.getX() - (в.где().getX() + 0.5);
         double dz = e.getZ() - (в.где().getZ() + 0.5);
         double dy = e.getY() - в.где().getY();
         if (dx * dx + dz * dz <= 6.25 && dy >= -3.0 && dy <= 1.5) {
            return true;
         }
      }

      return false;
   }

   private void искатьОброненное(ServerWorld мир, BoryaEntity who) {
      long сейчас = мир.getTime();
      this.выкопал.removeIf(в -> сейчас - в.когда() > 6000L);
      this.обронил = null;
      if (!this.выкопал.isEmpty() && свободен(who) && Теснота.подЗемлёй(мир, who.getBlockPos())) {
         PlayerEntity ты = мир.getClosestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
         if (ты != null) {
            ItemEntity лучшая = null;

            for (ItemEntity e : мир.getEntitiesByClass(
               ItemEntity.class, who.getBoundingBox().expand(16.0), ex -> ex.isAlive() && ex.getOwner() == null && рудное(ex.getStack())
            )) {
               if (!(e.distanceTo(ты) < 10.0)
                  && !this.недостал.contains(e.getUuid())
                  && Pickup.лежит(e)
                  && this.изВыкопанного(e)
                  && видитВещь(мир, who, e)
                  && (лучшая == null || e.squaredDistanceTo(who) < лучшая.squaredDistanceTo(who))) {
                  лучшая = e;
               }
            }

            this.обронил = лучшая;
         }
      }
   }

   private static boolean видитВещь(World мир, BoryaEntity who, ItemEntity e) {
      Vec3d вещь = e.getPos().add(0.0, 0.2, 0.0);
      return мир.raycast(new RaycastContext(who.getEyePos(), вещь, ShapeType.COLLIDER, FluidHandling.NONE, who)).getType() == Type.MISS;
   }

   public void подобрал(BoryaEntity who, Drops.Taken взял) {
      if (взял.from() == null && рудное(взял.what()) && who.tasks().current() instanceof ПодбираетРуду) {
         this.твоя.merge(взял.what().getItem(), взял.what().getCount(), Integer::sum);
         McFriend.LOGGER.info("Боря: под землёй — подобрал твою руду: {} ×{}, отдам на выходе", взял.what().getName().getString(), взял.what().getCount());
      }
   }

   public int твоей(Item что) {
      return this.твоя.getOrDefault(что, 0);
   }

   public boolean естьТвоя() {
      return !this.твоя.isEmpty();
   }

   static PlayerEntity тыДляРуды(BoryaEntity who) {
      return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 64.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
   }

   private void следитьНаверху(ServerWorld мир, BoryaEntity who) {
      PlayerEntity ты = this.твоя.isEmpty() ? null : тыДляРуды(who);
      if (ты != null && !Теснота.подЗемлёй(мир, ты.getBlockPos()) && !Where.вШахте(мир, ты.getBlockPos())) {
         if (this.тыНаверхуС < 0L) {
            this.тыНаверхуС = мир.getTime();
         }
      } else {
         this.тыНаверхуС = -1L;
      }
   }

   public boolean пораОтдать(BoryaEntity who) {
      return !this.твоя.isEmpty() && this.тыНаверхуС >= 0L && who.getWorld().getTime() - this.тыНаверхуС >= 40L && тыДляРуды(who) != null;
   }

   int отдать(BoryaEntity who, PlayerEntity ты) {
      int бросил = 0;

      for (Entry<Item, Integer> е : this.твоя.entrySet()) {
         int осталось = е.getValue();

         while (осталось > 0) {
            ItemStack взял = Toss.take(who.bag(), new ItemStack((ItemConvertible)е.getKey()), Math.min(осталось, е.getKey().getMaxCount()));
            if (взял.isEmpty()) {
               break;
            }

            осталось -= взял.getCount();
            бросил += взял.getCount();
            Toss.toss(who, взял, ты.getPos());
         }
      }

      this.твоя.clear();
      this.тыНаверхуС = -1L;
      if (бросил > 0) {
         Remark.сказать(who, Lines.ШАХТА_ОТДАЮ, this);
         McFriend.LOGGER.info("Боря: вышли наверх — отдал тебе руду, что подобрал за тобой: {} шт.", бросил);
      }

      return бросил;
   }

   public void save(NbtCompound tag) {
      NbtList список = new NbtList();

      for (Entry<Item, Integer> е : this.твоя.entrySet()) {
         NbtCompound т = new NbtCompound();
         т.putString("id", Registries.ITEM.getId(е.getKey()).toString());
         т.putInt("n", е.getValue());
         список.add(т);
      }

      tag.put("ШахтаТвояРуда", список);
      NbtCompound вспомнить = new NbtCompound();

      for (Entry<Identifier, String> е : this.вспомнить.entrySet()) {
         вспомнить.putString(е.getKey().toString(), е.getValue());
      }

      tag.put("ШахтаВспомнить", вспомнить);
      NbtCompound темнота = new NbtCompound();

      for (Entry<String, Long> е : this.темнотаВид.entrySet()) {
         темнота.putLong(е.getKey(), е.getValue());
      }

      tag.put("ШахтаТемнота", темнота);
   }

   public void load(NbtCompound tag) {
      this.темнотаВид.clear();
      NbtCompound темнота = tag.getCompound("ШахтаТемнота");

      for (String вид : темнота.getKeys()) {
         this.темнотаВид.put(вид, темнота.getLong(вид));
      }

      this.вспомнить.clear();
      NbtCompound вспомнить = tag.getCompound("ШахтаВспомнить");

      for (String ключ : вспомнить.getKeys()) {
         Identifier вид = Identifier.tryParse(ключ);
         if (вид != null) {
            this.вспомнить.put(вид, вспомнить.getString(ключ));
         }
      }

      this.твоя.clear();

      for (NbtElement т : tag.getList("ШахтаТвояРуда", 10)) {
         NbtCompound к = (NbtCompound)т;
         Identifier id = Identifier.tryParse(к.getString("id"));
         if (id != null && Registries.ITEM.containsId(id) && к.getInt("n") > 0) {
            this.твоя.merge((Item)Registries.ITEM.get(id), к.getInt("n"), Integer::sum);
         }
      }
   }

   static PlayerEntity ты(BoryaEntity who) {
      return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
   }

   public static boolean слушаетСам(BoryaEntity who) {
      return Теснота.подЗемлёй(who.getWorld(), who.getBlockPos()) && ты(who) != null;
   }

   public MobEntity услышал(BoryaEntity who) {
      if (who.getWorld() instanceof ServerWorld мир && мир.getTime() - this.слушалВ >= 400L && свободен(who) && слушаетСам(who) && !who.bubble().говорит()) {
         long сейчас = мир.getTime();
         this.слушал.values().removeIf(когда -> сейчас - когда > 600L);
         this.темнотаПро.values().removeIf(когда -> сейчас - когда > 6000L);
         this.слышен = who.враги().слышуНевидного(who, м -> !this.слушал.containsKey(м.getUuid()) && !this.темнотаПро.containsKey(м.getUuid()));
         return this.слышен;
      } else {
         return null;
      }
   }

   MobEntity взятьУслышанного() {
      MobEntity м = this.слышен;
      this.слышен = null;
      return м != null && м.isAlive() ? м : null;
   }

   void слушает(BoryaEntity who, MobEntity м) {
      long сейчас = who.getWorld().getTime();
      this.слушал.put(м.getUuid(), сейчас);
      this.слушалВ = сейчас;
   }

   static boolean небоится(BoryaEntity who, MobEntity м) {
      boolean дерётся = (Fight.всегда || OpenSkills.бой()) && !who.getCommandTags().contains("mcfriend.без_драки");
      return дерётся && Уверенность.осилит(who, м);
   }

   static String ктоЭто(MobEntity м) {
      Set<String> про = Enemies.про(м);
      if (про.contains("утопленник")) {
         return "утопленник";
      }

      for (String к : List.of("зомби", "скелет", "паук")) {
         if (про.contains(к)) {
            return к;
         }
      }

      return null;
   }

   static boolean сказатьПроЗлого(BoryaEntity who, MobEntity м, Object чья, boolean вТемноте, boolean небоится) {
      if (м.getType() == EntityType.WARDEN) {
         return false;
      }

      Set<String> есть = new HashSet<>();
      Set<String> нужно = new HashSet<>();
      String кто = ктоЭто(м);
      есть.add("кто-то");
      if (вТемноте) {
         есть.add("в темноте");
         нужно.add("в темноте");
         if (who.подЗемлёй().тыИдёшьК(м)) {
            есть.add("туда");
         }
      } else {
         if (who.враги().слышноНевидных() >= 3) {
            есть.add("много");
            нужно.add("много");
         }

         if (м.distanceTo(who) <= 8.0) {
            есть.add("за стеной");
         }
      }

      Identifier вид = небоится ? Lines.ШАХТА_СЛЫШУ_НЕ_БОЮСЬ : Lines.ШАХТА_СЛЫШУ_БОЮСЬ;
      if (кто != null && who.getRandom().nextDouble() < 0.6666666666666666) {
         Set<String> сНим = new HashSet<>(нужно);
         сНим.add(кто);
         if (Lines.сМетками(вид, сНим)) {
            есть.add(кто);
            нужно = сНим;
         }
      }

      who.смотретьПокаГоворит(м.getEyePos(), чья);
      return Remark.сказать(who, вид, чья, есть, нужно);
   }

   static boolean вТемноте(BoryaEntity who, MobEntity м) {
      return м != null && слушаетСам(who) && темноВ(who.getWorld(), BlockPos.ofFloored(м.getEyePos()));
   }

   static boolean вТемнотеСказал(BoryaEntity who, MobEntity м, Object чья) {
      return вТемноте(who, м) && who.подЗемлёй().предупредить(who, м, чья);
   }

   public void сказалПро(MobEntity м) {
      this.темнотаПро.put(м.getUuid(), м.getWorld().getTime());
   }

   boolean предупредить(BoryaEntity who, MobEntity м, Object чья) {
      long сейчас = who.getWorld().getTime();
      this.темнотаПро.values().removeIf(когда -> сейчас - когда > 6000L);
      if (this.темнотаПро.containsKey(м.getUuid())) {
         return false;
      }

      double даль = доВас(who, м);
      String вид = видЗлого(м);
      if (даль > 16.0) {
         McFriend.LOGGER
            .info(
               "Боря: под землёй вижу злого в темноте — {} в {} бл, дальше {}: молчу, подойдёт — скажу",
               new Object[]{вид, String.format(Locale.ROOT, "%.1f", даль), 16}
            );
         return false;
      }

      Long было = this.темнотаВид.get(вид);
      if (было != null && сейчас - было < 1800L) {
         this.темнотаПро.put(м.getUuid(), сейчас);
         McFriend.LOGGER
            .info(
               "Боря: под землёй вижу злого в темноте — {} в {} бл: про {} говорил {} с назад, молчу",
               new Object[]{вид, String.format(Locale.ROOT, "%.1f", даль), вид, (сейчас - было) / 20L}
            );
         return false;
      }

      boolean небоится = небоится(who, м);
      if (!сказатьПроЗлого(who, м, чья, true, небоится)) {
         return false;
      }

      this.темнотаПро.put(м.getUuid(), сейчас);
      this.темнотаВид.put(вид, сейчас);
      McFriend.LOGGER
         .info(
            "Боря: под землёй вижу злого в темноте, тебе не видно — {} в {} бл, {}",
            new Object[]{вид, String.format(Locale.ROOT, "%.1f", даль), небоится ? "не боюсь" : "тревожно"}
         );
      return true;
   }

   long проВидРано(BoryaEntity who, MobEntity м) {
      Long было = this.темнотаВид.get(видЗлого(м));
      long сейчас = who.getWorld().getTime();
      return было != null && сейчас - было < 1800L ? (сейчас - было) / 20L : -1L;
   }

   void проВидСказал(BoryaEntity who, MobEntity м) {
      this.темнотаВид.put(видЗлого(м), who.getWorld().getTime());
   }

   private static double доВас(BoryaEntity who, MobEntity м) {
      PlayerEntity ты = ты(who);
      return Math.min(м.distanceTo(who), ты == null ? Double.MAX_VALUE : м.distanceTo(ты));
   }

   static String видЗлого(MobEntity м) {
      String кто = ктоЭто(м);
      if (кто != null) {
         return кто;
      }

      String группа = Enemies.группа(м);
      return группа != null ? группа : Registries.ENTITY_TYPE.getId(м.getType()).getPath();
   }

   private void темнотаБлиже(BoryaEntity who) {
      if (слушаетСам(who) && !who.bubble().говорит() && !who.isSleeping() && !who.вОбмороке() && !who.погиб()) {
         Enemies враги = who.враги();

         for (MobEntity м : враги.злые()) {
            if (м.isAlive()
               && враги.замечен(м)
               && враги.видит(м)
               && !this.темнотаПро.containsKey(м.getUuid())
               && доВас(who, м) <= 16.0
               && вТемноте(who, м)
               && this.предупредить(who, м, this)) {
               return;
            }
         }
      }
   }

   private void следитьЗаТобой(BoryaEntity who) {
      PlayerEntity ты = ты(who);
      if (ты == null) {
         this.тыГде = null;
         this.тыШёл = Vec3d.ZERO;
      } else {
         Vec3d где = ты.getPos();
         this.тыШёл = this.тыГде == null ? Vec3d.ZERO : new Vec3d(где.x - this.тыГде.x, 0.0, где.z - this.тыГде.z);
         this.тыГде = где;
      }
   }

   boolean тыИдёшьК(MobEntity м) {
      if (this.тыГде != null && !(this.тыШёл.length() < 0.4)) {
         Vec3d к = new Vec3d(м.getX() - this.тыГде.x, 0.0, м.getZ() - this.тыГде.z);
         return к.length() > 0.01 && this.тыШёл.dotProduct(к) / (this.тыШёл.length() * к.length()) >= 0.5;
      } else {
         return false;
      }
   }

   public static boolean первуюОставить(BoryaEntity who, Entity зверь) {
      return зверь != null && Теснота.подЗемлёй(who.getWorld(), who.getBlockPos()) && Lines.знаем(зверь) && who.met().встреч(Lines.имя(зверь)) == 0;
   }

   public ПодЗемлёй.Встреча встреча() {
      return this.встреча;
   }

   ПодЗемлёй.Встреча взятьВстречу() {
      ПодЗемлёй.Встреча в = this.встреча;
      this.встреча = null;
      return в;
   }

   void прервана(Identifier вид, String метка) {
      this.вспомнить.put(вид, метка);
      McFriend.LOGGER.info("Боря: под землёй — первую встречу ({}) перебили, вспомню, когда будет спокойно", вид.getPath());
   }

   void состоялась(Identifier вид) {
      this.вспомнить.remove(вид);
   }

   static String меткаВспомнить(Identifier вид) {
      return switch (вид.getPath()) {
         case "bat" -> "летучая мышь";
         case "glow_squid" -> "спрут";
         case "axolotl" -> "аксолотль";
         default -> "общее";
      };
   }

   static Identifier пещера(World мир, BlockPos где) {
      RegistryEntry<Biome> биом = мир.getBiome(где);
      if (биом.matchesKey(BiomeKeys.LUSH_CAVES)) {
         return Lines.ШАХТА_ПЫШНАЯ;
      } else {
         return биом.matchesKey(BiomeKeys.DRIPSTONE_CAVES) ? Lines.ШАХТА_КАРСТОВАЯ : null;
      }
   }

   static Entity виденЗверь(ServerWorld мир, BoryaEntity who) {
      Entity ближний = null;
      Entity ближнийНовый = null;
      double ближе = Double.MAX_VALUE;
      double ближеНовый = Double.MAX_VALUE;

      for (MobEntity м : мир.getEntitiesByClass(
         MobEntity.class, who.getBoundingBox().expand(12.0), мx -> мx.isAlive() && !(мx instanceof Monster) && Lines.знаем(мx)
      )) {
         double даль = м.squaredDistanceTo(who);
         if (!(даль > 144.0) && (!(даль >= ближе) || !(даль >= ближеНовый)) && видноЕго(мир, who, м)) {
            if (who.met().встреч(Lines.имя(м)) == 0 && даль < ближеНовый) {
               ближеНовый = даль;
               ближнийНовый = м;
            }

            if (даль < ближе) {
               ближе = даль;
               ближний = м;
            }
         }
      }

      return ближнийНовый != null ? ближнийНовый : ближний;
   }

   static boolean видноЕго(World мир, BoryaEntity who, Entity кто) {
      Vec3d глаза = who.getEyePos();
      Box коробка = кто.getBoundingBox();
      Vec3d середина = коробка.getCenter();

      for (Vec3d точка : List.of(середина, new Vec3d(середина.x, коробка.maxY - 0.05, середина.z), кто.getEyePos())) {
         if (мир.raycast(new RaycastContext(глаза, точка, ShapeType.COLLIDER, FluidHandling.NONE, who)).getType() == Type.MISS) {
            return true;
         }
      }

      return false;
   }

   private static boolean видноЕщё(ServerWorld мир, BoryaEntity who, Identifier вид) {
      if (!Lines.ШАХТА_ПЫШНАЯ.equals(вид) && !Lines.ШАХТА_КАРСТОВАЯ.equals(вид)) {
         for (MobEntity м : мир.getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(16.0), мx -> мx.isAlive() && вид.equals(Lines.имя(мx)))) {
            if (видноЕго(мир, who, м)) {
               return true;
            }
         }

         return false;
      } else {
         return вид.equals(пещера(мир, who.getBlockPos()));
      }
   }

   private void живое(ServerWorld мир, BoryaEntity who) {
      this.встреча = null;
      if (свободен(who) && Теснота.подЗемлёй(мир, who.getBlockPos()) && ты(who) != null) {
         MobEntity злой = who.враги().злойРядом(who, 16.0);
         if (злой != null) {
            if (мир.getTime() - this.злойЖдёмВ >= 100L) {
               this.злойЖдёмВ = мир.getTime();
               McFriend.LOGGER
                  .info(
                     "Боря: под землёй злой рядом — «впервые» подождёт ({} в {} бл)",
                     злой.getType().getName().getString(),
                     String.format(Locale.ROOT, "%.1f", злой.distanceTo(who))
                  );
            }
         } else {
            long сейчас = мир.getTime();
            Identifier пещера = пещера(мир, who.getBlockPos());
            if (пещера != null && who.met().встреч(пещера) == 0 && !Разглядывает.целиВПещере(who, пещера).isEmpty()) {
               this.встреча = new ПодЗемлёй.Встреча(ПодЗемлёй.Как.ПЕРВАЯ, пещера, Lines.ШАХТА_ПЫШНАЯ.equals(пещера) ? "пышная" : "карстовая", null);
            } else {
               ПодЗемлёй.Встреча место = who.постройки().встреча(мир, who);
               if (место != null) {
                  this.встреча = место;
               } else {
                  Entity зверь = виденЗверь(мир, who);
                  if (зверь != null) {
                     Identifier вид = Lines.имя(зверь);
                     if (who.met().встреч(вид) == 0) {
                        this.встреча = new ПодЗемлёй.Встреча(ПодЗемлёй.Как.ПЕРВАЯ, вид, меткаВспомнить(вид), зверь);
                        return;
                     }

                     if (who.said().можно(вид, сейчас) && !who.bubble().говорит()) {
                        if (Follow.наХоду(who)) {
                           this.сказатьНаХоду(who, зверь, вид);
                           return;
                        }

                        if (who.tasks().current() instanceof Follow) {
                           this.встреча = new ПодЗемлёй.Встреча(ПодЗемлёй.Как.СТОЯ, вид, меткаВспомнить(вид), зверь);
                           return;
                        }
                     }
                  }

                  if (!this.вспомнить.isEmpty() && who.враги().тихо() >= 100L && !who.bubble().говорит()) {
                     for (Entry<Identifier, String> е : this.вспомнить.entrySet()) {
                        if (!видноЕщё(мир, who, е.getKey())) {
                           this.встреча = new ПодЗемлёй.Встреча(ПодЗемлёй.Как.ВСПОМИНАЕТ, е.getKey(), е.getValue(), null);
                           return;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void сказатьНаХоду(BoryaEntity who, Entity зверь, Identifier вид) {
      Lines.Фраза фраза = Lines.про(зверь, who.met(), who.getRandom());
      if (!фраза.пусто()) {
         long сейчас = who.getWorld().getTime();
         who.said().сказал(вид, сейчас);
         who.met().встретил(вид);
         who.eyes().глянуть(зверь.getEyePos());
         who.bubble().сказатьСЛицом(фраза, who.tasks().current(), вид.getPath());
         McFriend.LOGGER.info("Боря: под землёй на ходу — {}: «{}»", вид.getPath(), фраза.текст());
      }
   }

   private void приметы(ServerWorld мир, BoryaEntity who) {
      if (свободен(who) && !who.bubble().говорит() && Теснота.подЗемлёй(мир, who.getBlockPos()) && ты(who) != null) {
         long сейчас = мир.getTime();
         this.капалоГде.removeIf(к -> к.getSquaredDistance(who.getBlockPos()) > 4096.0);

         for (boolean лава : new boolean[]{true, false}) {
            String метка = лава ? "лава сверху" : "вода сверху";
            if (сейчас - this.приметаВ.getOrDefault(метка, -2400L) >= 2400L && (!лава || !лаваТебеВидна(мир, who))) {
               BlockPos потолок = this.капли(мир, who, лава);
               if (потолок != null) {
                  this.капалоГде.add(потолок);
                  this.сказатьПримету(who, метка, new Vec3d(потолок.getX() + 0.5, потолок.getY() - 0.05, потолок.getZ() + 0.5));
                  return;
               }
            }
         }

         if (сейчас - this.приметаВ.getOrDefault("лава звук", -2400L) >= 2400L && лаваЗаСтеной(мир, who) && !лаваТебеВидна(мир, who)) {
            who.eyes().оглянуться(who.getEyePos().add(who.getRotationVector().multiply(-4.0)), 30);
            this.сказатьПримету(who, "лава звук", null);
         }
      }
   }

   private BlockPos капли(ServerWorld мир, BoryaEntity who, boolean лава) {
      BlockPos я = who.getBlockPos();
      Vec3d глаза = who.getEyePos();
      BlockPos лучший = null;
      double ближе = Double.MAX_VALUE;

      for (int dx = -8; dx <= 8; dx++) {
         for (int dz = -8; dz <= 8; dz++) {
            for (int dy = 1; dy <= 8; dy++) {
               BlockPos потолок = я.add(dx, dy, dz);
               if (!this.капалоГде.contains(потолок)) {
                  BlockState что = мир.getBlockState(потолок);
                  if (!что.isAir() && что.getFluidState().isEmpty() && !что.isIn(BlockTags.IMPERMEABLE) && что.isFullCube(мир, потолок)) {
                     FluidState жидкость = мир.getFluidState(потолок.up());
                     if (!жидкость.isEmpty() && (лава ? жидкость.isIn(FluidTags.LAVA) : жидкость.isIn(FluidTags.WATER))) {
                        BlockState под = мир.getBlockState(потолок.down());
                        if (под.getFluidState().isEmpty() && !под.isFullCube(мир, потолок.down())) {
                           Vec3d капля = new Vec3d(потолок.getX() + 0.5, потолок.getY() - 0.05, потолок.getZ() + 0.5);
                           double даль = капля.squaredDistanceTo(глаза);
                           if (!(даль >= ближе)
                              && мир.raycast(new RaycastContext(глаза, капля, ShapeType.COLLIDER, FluidHandling.NONE, who)).getType() == Type.MISS) {
                              ближе = даль;
                              лучший = потолок;
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return лучший;
   }

   private static boolean лаваЗаСтеной(ServerWorld мир, BoryaEntity who) {
      BlockPos я = who.getBlockPos();
      Vec3d глаза = who.getEyePos();

      for (BlockPos к : BlockPos.iterate(я.add(-8, -8, -8), я.add(8, 8, 8))) {
         if (мир.getFluidState(к).isIn(FluidTags.LAVA) && мир.getBlockState(к.up()).isAir() && !(Vec3d.ofCenter(к).distanceTo(глаза) > 8.0)) {
            Vec3d над = Vec3d.ofCenter(к.up());
            if (мир.raycast(new RaycastContext(глаза, над, ShapeType.COLLIDER, FluidHandling.NONE, who)).getType() != Type.MISS) {
               return true;
            }
         }
      }

      return false;
   }

   private static boolean лаваТебеВидна(ServerWorld мир, BoryaEntity who) {
      PlayerEntity ты = ты(who);
      if (ты != null && ты.getWorld() == мир) {
         BlockPos я = who.getBlockPos();
         Vec3d егоГлаза = who.getEyePos();
         Vec3d твоиГлаза = ты.getEyePos();

         for (BlockPos к : BlockPos.iterate(я.add(-8, -8, -8), я.add(8, 8, 8))) {
            if (мир.getFluidState(к).isIn(FluidTags.LAVA) && мир.getBlockState(к.up()).isAir() && !(Vec3d.ofCenter(к).distanceTo(егоГлаза) > 8.0)) {
               Vec3d верх = new Vec3d(к.getX() + 0.5, к.getY() + 0.95, к.getZ() + 0.5);
               if (мир.raycast(new RaycastContext(твоиГлаза, верх, ShapeType.COLLIDER, FluidHandling.NONE, ты)).getType() == Type.MISS) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   void гравийНад(BoryaEntity who, BlockPos гравий) {
      long сейчас = who.getWorld().getTime();
      if (сейчас - this.приметаВ.getOrDefault("гравий", -1200L) >= 1200L
         && свободен(who)
         && !who.bubble().говорит()
         && Теснота.подЗемлёй(who.getWorld(), who.getBlockPos())
         && ты(who) != null) {
         this.сказатьПримету(who, "гравий", Vec3d.ofCenter(гравий));
      }
   }

   private void сказатьПримету(BoryaEntity who, String метка, Vec3d куда) {
      if (куда != null) {
         who.смотретьПокаГоворит(куда, this);
      }

      if (Remark.сказать(who, Lines.ШАХТА_ПРИМЕТА, this, Set.of(метка), Set.of(метка))) {
         this.приметаВ.put(метка, who.getWorld().getTime());
         McFriend.LOGGER.info("Боря: под землёй примета — {}", метка);
      }
   }

   public static boolean камень(ItemStack s) {
      return s.isOf(Items.COBBLESTONE)
         || s.isOf(Items.STONE)
         || s.isOf(Items.DIORITE)
         || s.isOf(Items.ANDESITE)
         || s.isOf(Items.GRANITE)
         || s.isOf(Items.TUFF)
         || s.isOf(Items.COBBLED_DEEPSLATE)
         || s.isOf(Items.DEEPSLATE)
         || s.isOf(Items.GRAVEL)
         || s.isOf(Items.DIRT);
   }

   public static boolean судитьКамень(ItemEntity e) {
      return камень(e.getStack()) && Теснота.подЗемлёй(e.getWorld(), e.getBlockPos());
   }

   public static boolean лишнийКамень(BoryaEntity who, ItemEntity e) {
      return судитьКамень(e) && ЗапасБлоков.всего(who) >= 128;
   }

   static boolean свободен(BoryaEntity who) {
      if (!who.isSleeping() && !who.вОбмороке() && !who.ordered() && !who.неДоРазговоров()) {
         Task дело = who.tasks().current();
         return дело == null || дело instanceof NothingToDo || дело instanceof Follow || дело instanceof Блоки;
      } else {
         return false;
      }
   }

   static boolean видит(World мир, BoryaEntity who, BlockPos руда) {
      Vec3d глаза = who.getEyePos();

      for (Direction d : Direction.values()) {
         BlockPos перед = руда.offset(d);
         BlockState что = мир.getBlockState(перед);
         if (что.isAir() || что.getFluidState().isIn(FluidTags.WATER)) {
            Vec3d грань = Vec3d.ofCenter(руда).add(d.getOffsetX() * 0.5, d.getOffsetY() * 0.5, d.getOffsetZ() * 0.5);
            Vec3d кГлазам = глаза.subtract(грань);
            if (!(кГлазам.dotProduct(new Vec3d(d.getOffsetX(), d.getOffsetY(), d.getOffsetZ())) <= 0.0) && !(кГлазам.length() > 16.0)) {
               Vec3d чутьДо = грань.add(new Vec3d(d.getOffsetX(), d.getOffsetY(), d.getOffsetZ()).multiply(0.05));
               BlockHitResult удар = мир.raycast(new RaycastContext(глаза, чутьДо, ShapeType.COLLIDER, FluidHandling.NONE, who));
               if (удар.getType() == Type.MISS && !лаваНаЛуче(мир, глаза, чутьДо)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   static boolean лаваНаЛуче(World мир, Vec3d от, Vec3d до) {
      double длина = от.distanceTo(до);
      int шагов = Math.max(1, (int)Math.ceil(длина / 0.2));
      Mutable к = new Mutable();

      for (int i = 1; i <= шагов; i++) {
         Vec3d т = от.lerp(до, (double)i / шагов);
         к.set(MathHelper.floor(т.x), MathHelper.floor(т.y), MathHelper.floor(т.z));
         if (мир.getFluidState(к).isIn(FluidTags.LAVA)) {
            return true;
         }
      }

      return false;
   }

   static boolean темноВ(World мир, BlockPos где) {
      return Math.max(мир.getLightLevel(LightType.BLOCK, где), мир.getLightLevel(LightType.SKY, где)) <= 3;
   }

   static boolean темно(World мир, BlockPos руда) {
      int свет = 0;

      for (Direction d : Direction.values()) {
         BlockPos перед = руда.offset(d);
         if (мир.getBlockState(перед).isAir()) {
            свет = Math.max(свет, Math.max(мир.getLightLevel(LightType.BLOCK, перед), мир.getLightLevel(LightType.SKY, перед)));
         }
      }

      return свет <= 3;
   }

   static String где(BoryaEntity who, BlockPos руда) {
      double выше = руда.getY() + 0.5 - who.getY();
      double вбок = Math.hypot(руда.getX() + 0.5 - who.getX(), руда.getZ() + 0.5 - who.getZ());
      if (выше >= 3.0) {
         return "наверху";
      } else if (выше <= -2.0) {
         return "внизу";
      } else if (выше <= -0.5 && верхОткрыт(who.getWorld(), руда)) {
         return вбок <= 4.0 ? "под ногами" : "на полу";
      } else {
         return "на стене";
      }
   }

   static boolean верхОткрыт(World мир, BlockPos руда) {
      BlockPos над = руда.up();
      return мир.getBlockState(над).getCollisionShape(мир, над).isEmpty();
   }

   private static BlockPos ближняя(List<BlockPos> что, Vec3d к) {
      BlockPos лучшая = что.get(0);

      for (BlockPos р : что) {
         if (Vec3d.ofCenter(р).squaredDistanceTo(к) < Vec3d.ofCenter(лучшая).squaredDistanceTo(к)) {
            лучшая = р;
         }
      }

      return лучшая;
   }

   public record Встреча(ПодЗемлёй.Как как, Identifier вид, String метка, Entity моб, Set<String> есть, Set<String> нужно) {
      public Встреча(ПодЗемлёй.Как как, Identifier вид, String метка, Entity моб) {
         this(как, вид, метка, моб, Set.of(), Set.of());
      }
   }

   private record Выкопал(BlockPos где, long когда) {
   }

   public enum Как {
      ПЕРВАЯ,
      СТОЯ,
      ВСПОМИНАЕТ;
   }

   public record Показ(
      BlockPos где, Vec3d точка, Identifier вид, Set<String> нужно, Map<String, String> слова, long когда, String взгляд, String голос, Vec3d откуда
   ) {
   }

   public enum Руда {
      УГОЛЬ("уголь", 1, "уголь", "обычный", "спокойно"),
      ЖЕЛЕЗО("железо", 3, "железо", "радость", "радость"),
      КРАСНАЯ("красная пыль", 4, "красная руда", "обычный", "спокойно"),
      ЛАЗУРИТ("лазурит", 4, "лазурит", "обычный", "спокойно"),
      ЗОЛОТО("золото", 5, "золото", "радость", "радость"),
      ИЗУМРУД("изумруд", 8, "изумруд", "удивление", "радость"),
      АЛМАЗ("алмаз", 9, "алмазы", "удивление", "радость");

      public final String метка;
      final int цена;
      public final String название;
      public final String взгляд;
      public final String голос;

      Руда(String метка, int цена, String название, String взгляд, String голос) {
         this.метка = метка;
         this.цена = цена;
         this.название = название;
         this.взгляд = взгляд;
         this.голос = голос;
      }

      boolean всегда() {
         return this == АЛМАЗ || this == ИЗУМРУД;
      }
   }
}
