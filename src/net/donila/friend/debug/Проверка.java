package net.donila.friend.debug;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.Появление;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.task.Замурован;
import net.donila.friend.task.Уход;
import net.donila.friend.wood.Chops;
import net.donila.friend.wood.Trees;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.GameStateChangeS2CPacket;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.GameMode;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.TreeConfiguredFeatures;

public final class Проверка {
   public static final long ЗЕРНО = 20261031L;
   public static final String МИР = "Проверка";
   public static final String МИР_УХОДА = "borya-uhod-proverka";
   public static final String МИР_УХОДА_ИМЯ = "Боря: проверка ухода";
   private static final BlockPos ОДНО = new BlockPos(4590, 66, -3095);
   static final BlockPos РЯДОМ = new BlockPos(4678, 67, -3021);
   static final BlockPos РЯДОМ_СОСЕД = new BlockPos(4665, 64, -3019);
   private static final BlockPos ВДАЛИ = new BlockPos(4655, 66, -3060);
   public static final List<Проверка.Пункт> ДЕРЕВО = List.of(
      new Проверка.Пункт(
         "Одно дерево на всю округу",
         "Руби это дерево руками, не торопись.",
         "Боря один раз говорит, что деревьев нет, и стоит рядом. Брёвен не обещает. Дорубишь: молчит.",
         с -> с.дерево(ОДНО).встать(ОДНО)
      ),
      new Проверка.Пункт(
         "Рядом есть другое дерево",
         "Руби это дерево руками. Потом 30 секунд не руби.",
         "Боря говорит одну фразу и рубит соседнее. Перестанешь рубить: отдаст брёвна.",
         с -> с.дерево(РЯДОМ).дерево(РЯДОМ_СОСЕД).встать(РЯДОМ)
      ),
      new Проверка.Пункт(
         "Другое дерево вдали",
         "Руби это дерево руками. Потом 30 секунд не руби.",
         "Боря говорит «вон там деревья», уходит туда, рубит и приносит брёвна.",
         с -> с.дерево(ВДАЛИ).дерево(РЯДОМ_СОСЕД).встать(ВДАЛИ)
      ),
      new Проверка.Пункт(
         "Ты убежал",
         "Сруби одно бревно. Когда Боря скажет про деревья, беги прочь дальше 100 блоков и не оглядывайся.",
         "Он всё равно срубит дерево. Потом незаметно окажется поближе, скажет, что ты убежал, и отдаст брёвна.",
         с -> с.дерево(ВДАЛИ).дерево(РЯДОМ_СОСЕД).встать(ВДАЛИ)
      ),
      new Проверка.Пункт(
         "Кнопка нажата, ты рубишь",
         "«Иди за мной» уже нажата. Руби это дерево руками. Потом 30 секунд не руби.",
         "Боря помогает и рубит соседнее. Перестанешь рубить: отдаст брёвна и снова пойдёт за тобой.",
         с -> с.дерево(РЯДОМ).дерево(РЯДОМ_СОСЕД).встать(РЯДОМ).заТобой()
      ),
      new Проверка.Пункт(
         "Кнопка нажата, ты ушёл, он успел",
         "«Иди за мной» уже нажата. Руби это дерево. Когда Боря срубит пару брёвен, уйди дальше 40 блоков.",
         "Он сразу бросает рубить, догоняет, отдаёт, что успел, со своей фразой и идёт за тобой.",
         с -> с.дерево(РЯДОМ).дерево(РЯДОМ_СОСЕД).встать(РЯДОМ).заТобой()
      ),
      new Проверка.Пункт(
         "Кнопка нажата, ты ушёл, он не успел",
         "«Иди за мной» уже нажата. Сруби одно бревно. Когда Боря скажет про деревья, сразу уйди дальше 40 блоков.",
         "Он разворачивается, догоняет, говорит, что ничего не успел, и идёт за тобой.",
         с -> с.дерево(ВДАЛИ).дерево(РЯДОМ_СОСЕД).встать(ВДАЛИ).заТобой()
      )
   );
   private static final BlockPos ПОЛЕ = new BlockPos(4605, 65, -3095);
   private static final BlockPos ЯМА = new BlockPos(4597, 66, -3104);
   private static final BlockPos ПЕЩЕРА = new BlockPos(4373, 58, -3113);
   public static final List<Проверка.Пункт> ЗАМУРОВАН = List.of(
      new Проверка.Пункт(
         "Ты замуровал Борю",
         "Боря в земляной коробке и ждёт. Кликни правой кнопкой: земля встанет в дырку. Потом обойди коробку и встань с другой стороны.",
         "Он возмущается и 10 секунд смотрит на тебя, хоть сквозь стену. За эти 10 секунд открой колесо: просьбы серые, «Боря замурован». Не откроешь: скажет обидное, повернётся к блоку, сломает его, выйдет и отойдёт на 5 блоков. Минуту злится.",
         с -> с.коробка(ПОЛЕ)
      ),
      new Проверка.Пункт(
         "Замуровал и открыл",
         "Кликни правой кнопкой: земля встанет в дырку. Через пару секунд сломай этот блок.",
         "Он возмущается. Ты открыл: ломать не стал, вышел и отошёл на 5 блоков. Не злится.",
         с -> с.коробка(ПОЛЕ)
      ),
      new Проверка.Пункт(
         "Закрыл яму сверху",
         "Боря на дне ямы и ждёт. Кликни правой кнопкой: земля закроет яму сверху. Стой рядом.",
         "Он возмущается и 10 секунд смотрит на тебя, сквозь землю. Просьбы серые. Не откроешь: скажет обидное, сломает крышу, выкопается лопатой и отойдёт на 5 блоков. Минуту злится.",
         с -> с.яма(ЯМА)
      ),
      new Проверка.Пункт(
         "Закрыл яму и снял крышу",
         "Кликни правой кнопкой: земля закроет яму сверху. Через пару секунд сломай этот блок.",
         "Он возмущается. Ты снял крышу: обидного не говорит, сам выкапывается лопатой и отходит на 5 блоков. Не злится.",
         с -> с.яма(ЯМА)
      )
   );
   private static final BlockPos ДОМИК = new BlockPos(4625, 0, -3095);
   private static final BlockPos ПОЛЕ_ЗОМБИ = new BlockPos(4650, 0, -3100);
   public static final List<Проверка.Пункт> ТОПОР_И_СОН = List.of(
      new Проверка.Пункт(
         "Просишь дерево, топора нет",
         "У Бори топора нет, у тебя в руке есть. Попроси в колесе дерево. Когда попросит топор, брось ему (Q).",
         "«Уже бегу» не говорит, сразу просит топор. Бросил: «Поймал! Иду рубить.» и пошёл.",
         с -> с.дерево(РЯДОМ).дерево(РЯДОМ_СОСЕД).встать(РЯДОМ).вРуку(Items.STONE_AXE)
      ),
      new Проверка.Пункт(
         "Ты лёг первым",
         "Ночь, домик, две кровати. Боря ждёт. Кликни правой кнопкой: ляжешь в кровать перед тобой.",
         "Он ложится и говорит одну фразу, «Пойду спать» не говорит. Ночь пролетит. Встал: через 5–10 секунд одна утренняя фраза.",
         с -> с.домик(ДОМИК).кровати().ночью().подождиМеня()
      ),
      new Проверка.Пункт(
         "Он лёг первым",
         "Ночь, домик, две кровати. Подожди, пока Боря ляжет. Потом кликни правой кнопкой: ляжешь в кровать перед тобой.",
         "Он говорит «Пойду спать» и ложится. Ты лёг: больше ничего не говорит. Встал: через 5–10 секунд одна утренняя фраза.",
         с -> с.домик(ДОМИК).кровати().ночью()
      ),
      new Проверка.Пункт(
         "Брёвна, а ты в шахте",
         "Дома нет, дерево рядом, пещера перед тобой, на запад. Попроси в колесе дерево. Когда он пойдёт рубить, спустись в пещеру шагов на 32, до высоты 43 или ниже, и подожди внизу, пока не срубит: минуту или две. Потом вернись наверх.",
         "В чат: «Брёвна отдаст, когда вылезешь». Он рубит, а с брёвнами вниз не идёт. Вернулся наверх: подходит, одна фраза про брёвна, отдаёт. Про шахту молчит.",
         с -> с.деревоНаЗемле(4382, -3106).наМесте(ПЕЩЕРА, 90.0F)
      ),
      new Проверка.Пункт(
         "Бьёшь кадавра у Бори за спиной",
         "В руке меч. Перед тобой кадавр, он стоит и молчит. Дальше Боря, стоит к вам спиной. Ударь кадавра.",
         "Пока не ударишь, Боря стоит спиной. Ударил: сразу оборачивается на крик.",
         с -> с.зомбиЗаСпиной(ПОЛЕ_ЗОМБИ.getX(), ПОЛЕ_ЗОМБИ.getZ())
      ),
      new Проверка.Пункт(
         "Строишь рядом с Борей",
         "В руке земля, Боря стоит перед тобой. Поставь блок рядом с ним, потом ещё и ещё. Потом прицелься в клетку, где он стоит, и кликни правой.",
         "Блок рядом с ним: глядит на него и молча пятится лицом к нему, в присяде. Пятился 3–5 раз: уходит на 8 блоков. Целишься в него: блок не встаёт, он пятится от тебя, и можно ставить. Старых блоков не боится.",
         с -> с.строишьРядом(ПОЛЕ_ЗОМБИ.getX(), ПОЛЕ_ЗОМБИ.getZ())
      ),
      new Проверка.Пункт(
         "Бегай и строй рядом с Борей",
         "В руке земля, Боря стоит в 5 блоках. Побегай вокруг него, ближе 10 блоков, потом постой. Потом поставь 3 блока подряд, не вплотную к нему, и подожди.",
         "Бегаешь: смотрит на тебя, 8–15 секунд, потом надоедает. Встал: через 2 секунды отводит глаза. Блок: глядит на него. 3 блока: садится в присяд и смотрит. 4 секунды без блоков: встаёт.",
         с -> с.бегаешьРядом(ПОЛЕ_ЗОМБИ.getX(), ПОЛЕ_ЗОМБИ.getZ())
      )
   );
   private static final BlockPos ОСТРОВ = new BlockPos(4700, 0, -3150);
   private static final BlockPos ЗАБОР = new BlockPos(4630, 0, -3070);
   private static final BlockPos ХОДИШЬ = new BlockPos(4620, 0, -3080);
   private static final BlockPos НАВЕС = new BlockPos(4640, 0, -3090);
   private static final BlockPos ОЗЕРО = new BlockPos(4600, 0, -3150);
   public static final List<Проверка.Пункт> ВОДА_И_БРЁВНА = List.of(
      new Проверка.Пункт(
         "Ты плывёшь, он за тобой",
         "Ты и Боря на берегу большой воды, «Иди за мной» уже нажата. Плыви на середину и плавай на месте минуту. Потом нырни на дно и всплыви. Потом вылези на другом берегу.",
         "Помнётся у края, скажет про воду и поплывёт к тебе. Подплыл: стоит на воде рядом и глядит на тебя. Кнопка выключится сама через 30 секунд, а он тебя не бросит. Не тонет. Нырнул: он наверху, не ныряет. Вылез: вылезает и подходит.",
         с -> с.уОзера(ОЗЕРО.getX(), ОЗЕРО.getZ()).заТобой()
      ),
      new Проверка.Пункт(
         "Брёвна: ты на острове за водой",
         "Ты на острове, вокруг вода. Боря на том берегу, дерево за ним. Попроси в колесе дерево. Жди на острове. Когда он вылезет и встанет договорить про воду, шагни от него на 1–2 блока.",
         "Несёт брёвна вплавь. Вылез, договорил, подошёл к тебе и отдал с обычной фразой. Про высоту и «не подойти» ни слова.",
         с -> с.наОстрове(ОСТРОВ.getX(), ОСТРОВ.getZ()).сТопором()
      ),
      new Проверка.Пункт(
         "Брёвна: ты за забором",
         "Вокруг тебя забор, Боря снаружи. Попроси в колесе дерево и стой.",
         "Приносит, встаёт у забора и через секунду бросает. Фраза без слов про высоту: «Держи, бросаю отсюда!», «Кидаю! Не урони.», «Отсюда докину. Держи!» или «Ловишь? Бросаю!». Посмотри, долетают ли брёвна: бросок низкий, на стенде упирался в забор.",
         с -> с.заЗабором(ЗАБОР.getX(), ЗАБОР.getZ()).сТопором()
      ),
      new Проверка.Пункт(
         "Брёвна: ты ходишь",
         "Попроси в колесе дерево. Когда он понесёт брёвна и будет в 5 блоках от тебя, иди от него шагом 3 секунды и встань.",
         "Идёт за тобой и не бросает издали. Встал: подходит и отдаёт с обычной фразой. Про высоту и «не подойти» ни слова.",
         с -> с.роща(ХОДИШЬ.getX() - 14, ХОДИШЬ.getZ()).бегаешьРядом(ХОДИШЬ.getX(), ХОДИШЬ.getZ()).сТопором()
      ),
      new Проверка.Пункт(
         "Строишь над ним",
         "Идёт дождь, Боря под навесом, в руке земля. 1. Подойди и поставь блоки в пустые клетки навеса вокруг него, над его головой. 2. Потом поставь блок рядом с ним на землю, на уровне его ног.",
         "На 1: стоит под навесом, не пятится и под дождь не выходит. На 2: глядит на блок и пятится.",
         с -> с.подНавесом(НАВЕС.getX(), НАВЕС.getZ())
      )
   );
   public static final List<Проверка.Пункт> ДРАКА = ПроверкаДрака.ПУНКТЫ;
   static final List<Проверка.Пункт> СВОИ = ДРАКА;
   private static final List<Проверка.ВКруге> СЕЙЧАС_ПЕРВЫЙ = Stream.of(
         вКруге("ИД", ПроверкаДомИд.ПУНКТЫ, Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26)),
         вКруге("ДВ", ПроверкаДерево.ПУНКТЫ, Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14)),
         вКруге("КВ", ПроверкаКамень.ПУНКТЫ, Set.of(3, 6)),
         вКруге("МВ", ПроверкаМысли.ПУНКТЫ, Set.of()),
         вКруге("ЛЖ", ПроверкаЛёжа.ПУНКТЫ, Set.of()),
         вКруге("ЖВ", ПроверкаЖелезо.ПУНКТЫ, Set.of())
      )
      .flatMap(Collection::stream)
      .toList();
   private static final List<Проверка.ВКруге> СЕЙЧАС_УХОД = вКруге("7", ПроверкаБета.УХОД, Set.of(1, 2, 3, 4, 5, 6, 7));
   private static final List<Проверка.ВКруге> СЕЙЧАС = Stream.of(
         вставить(ПроверкаВторой.СЕЙЧАС, СЕЙЧАС_ПЕРВЫЙ, "П9").stream(),
         вКруге("РЩ", ПроверкаРоща.ПУНКТЫ, Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20)).stream(),
         Stream.of(вКруге("ЗМ", ПроверкаБета21.ЗМ, Set.of()), вКруге("МЧ", ПроверкаБета21.МЧ, Set.of()), вКруге("НЕ", ПроверкаБета21.НЕ, Set.of()))
            .flatMap(Collection::stream)
      )
      .flatMap(s -> (Stream<? extends Проверка.ВКруге>)s)
      .toList();
   private static final List<Проверка.Ждёт> ЖДЁТ = new ArrayList<>();
   private static BoryaEntity боряСцены;
   private static boolean ждётПодключено;
   public static final List<Проверка.Пункт> ПУНКТЫ = Stream.of(
         СВОИ,
         ПроверкаХодьба.ПУНКТЫ,
         ПроверкаГолод.ПУНКТЫ,
         ПроверкаСтройка.ПУНКТЫ,
         ПроверкаДрака.ПОСЛЕ,
         ПроверкаДрака.РЕПЛИКИ,
         ПроверкаГолод.ПОСЛЕ,
         ПроверкаГолод.РЕПЛИКИ,
         ПроверкаСписок.ПУНКТЫ,
         ПроверкаДрака.ЗА_СПИНУ,
         ПроверкаДрака.ПОМОЩЬ,
         ПроверкаВторой.ПУНКТЫ,
         ПроверкаГолод.ПУНКТ_49_50,
         ПроверкаДеревня.ПУНКТЫ,
         ПроверкаГолод.ПУНКТ_52,
         ПроверкаГолод.ПУНКТ_22,
         ПроверкаГолод.ПУНКТ_23,
         ПроверкаДрака.ОГОНЬ,
         ПроверкаДрака.СИЛА,
         ПроверкаДрака.ТОЛПА,
         ПроверкаПодарки.ПУНКТЫ,
         ПроверкаЕда.ПУНКТЫ,
         ПроверкаПодарокМусор.ПУНКТЫ,
         ПроверкаДрака.БЕТА_16,
         ПроверкаБета.ПУНКТЫ,
         ПроверкаИнвентарь.ПУНКТЫ,
         ПроверкаДрака.БЕТА_2,
         ПроверкаДрака.БЕТА_2_БЕДЫ,
         ПроверкаДомИд.ПУНКТЫ,
         ПроверкаДерево.ПУНКТЫ,
         ПроверкаРоща.ПУНКТЫ,
         ПроверкаКамень.ПУНКТЫ,
         ПроверкаМысли.ПУНКТЫ,
         ПроверкаЛёжа.ПУНКТЫ,
         ПроверкаБета21.ЗМ,
         ПроверкаБета21.МЧ,
         ПроверкаБета21.НЕ,
         ПроверкаЖелезо.ПУНКТЫ
      )
      .flatMap(Collection::stream)
      .toList();
   static final Set<String> СПРОСЬБОЙ = Set.of("Драка: просит меч", "Драка: меч", "Не просит через стену", "Шахта: тоннель, просит меч");
   private static final List<String> КРУГ_ДО = старыйКруг();

   private Проверка() {
   }

   private static List<Проверка.ВКруге> вКруге(String пункт, List<Проверка.Пункт> сцены, Set<Integer> проверено) {
      List<Проверка.ВКруге> все = new ArrayList<>();

      for (int i = 0; i < сцены.size(); i++) {
         if (!проверено.contains(i + 1)) {
            все.add(new Проверка.ВКруге(пункт + "." + (i + 1), сцены.get(i).имя()));
         }
      }

      return List.copyOf(все);
   }

   public static List<Проверка.ВКруге> круг() {
      return СЕЙЧАС.stream().filter(в -> ПУНКТЫ.stream().anyMatch(х -> х.имя().equals(в.сцена()))).toList();
   }

   private static List<Проверка.ВКруге> вставить(List<Проверка.ВКруге> второй, List<Проверка.ВКруге> первый, String после) {
      for (int i = 0; i < второй.size(); i++) {
         if (второй.get(i).пункт().equals(после)) {
            List<Проверка.ВКруге> все = new ArrayList<>(второй.subList(0, i + 1));
            все.addAll(первый);
            все.addAll(второй.subList(i + 1, второй.size()));
            return List.copyOf(все);
         }
      }

      return Stream.concat(первый.stream(), второй.stream()).toList();
   }

   static void ждать(Predicate<BoryaEntity> когда, Consumer<BoryaEntity> что) {
      ЖДЁТ.add(new Проверка.Ждёт(когда, что));
   }

   static void через(int тиков, Consumer<BoryaEntity> что) {
      long[] в = new long[]{-1L};
      ждать(кто -> {
         long сейчас = кто.getWorld().getTime();
         if (в[0] < 0L) {
            в[0] = сейчас + тиков;
         }

         return сейчас >= в[0];
      }, что);
   }

   private static void тикЖдёт(MinecraftServer сервер) {
      if (!ЖДЁТ.isEmpty() && боряСцены != null && !боряСцены.isRemoved()) {
         for (Проверка.Ждёт ждёт : List.copyOf(ЖДЁТ)) {
            if (ждёт.когда().test(боряСцены)) {
               ЖДЁТ.remove(ждёт);
               ждёт.что().accept(боряСцены);
            }
         }
      }
   }

   public static BoryaEntity поставить(ServerWorld мир, ServerPlayerEntity ты, Проверка.Пункт пункт) {
      Проверка.Сцена сцена = new Проверка.Сцена(мир, ты);
      MinecraftServer сервер = мир.getServer();
      ЖДЁТ.clear();
      боряСцены = null;
      ПроверкаСписок.вернуть();
      if (!ждётПодключено) {
         ждётПодключено = true;
         ServerTickEvents.END_SERVER_TICK.register(Проверка::тикЖдёт);
         ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)вышел -> ПроверкаСписок.вернуть());
      }

      сервер.getOverworld().setTimeOfDay(97000L);
      BoryaProgress.часыСдвинули(сервер.getOverworld());
      сервер.getOverworld().setWeather(24000, 0, false, false);
      сервер.getOverworld().setRainGradient(0.0F);
      сервер.getOverworld().setThunderGradient(0.0F);
      мир.setRainGradient(0.0F);
      мир.setThunderGradient(0.0F);
      погодаТебе(сервер, false);
      ты.changeGameMode(GameMode.SURVIVAL);
      ты.getInventory().clear();
      ты.setHealth(ты.getMaxHealth());
      ты.getHungerManager().setFoodLevel(20);
      Chops.забыть(ты.getUuid());
      ПроверкаГолод.безПрудов(мир);
      ПроверкаДомИд.безСледов(мир);
      ПроверкаДерево.безСледов(мир);
      ПроверкаРоща.безСледов(мир);
      ПроверкаКамень.безСледов(мир);
      ПроверкаЖелезо.безСледов(мир);
      пункт.ставит().accept(сцена);
      Box вокруг = ты.getBoundingBox().expand(128.0);

      for (HostileEntity злой : мир.getNonSpectatingEntities(HostileEntity.class, вокруг)) {
         злой.discard();
      }

      for (ItemEntity вещь : мир.getNonSpectatingEntities(ItemEntity.class, вокруг)) {
         вещь.discard();
      }

      BoryaEntity боря = сцена.новыйБоря();
      боряСцены = боря;
      if (боря != null && !СПРОСЬБОЙ.contains(пункт.имя())) {
         боря.снаряжение().ужеПросил();
      }

      if (боря != null) {
         боря.шахта().сам().жребий(боря, false);
         боря.шахта().сам().жребийНочи(боря, false);
      }

      McFriend.LOGGER
         .info(
            "ПРОВЕРКА | поставил «{}», ты {}, Боря {}",
            new Object[]{пункт.имя(), ты.getBlockPos().toShortString(), боря == null ? "не появился" : боря.getBlockPos().toShortString()}
         );
      return боря;
   }

   public static void погодаТебе(MinecraftServer сервер, boolean дождь) {
      PlayerManager все = сервер.getPlayerManager();
      все.sendToAll(new GameStateChangeS2CPacket(дождь ? GameStateChangeS2CPacket.RAIN_STARTED : GameStateChangeS2CPacket.RAIN_STOPPED, 0.0F));
      все.sendToAll(new GameStateChangeS2CPacket(GameStateChangeS2CPacket.RAIN_GRADIENT_CHANGED, дождь ? 1.0F : 0.0F));
      все.sendToAll(new GameStateChangeS2CPacket(GameStateChangeS2CPacket.THUNDER_GRADIENT_CHANGED, 0.0F));
   }

   public static void клавиша(MinecraftServer сервер, boolean дальше) {
      ServerPlayerEntity ты = (ServerPlayerEntity)сервер.getPlayerManager().getPlayerList().stream().findFirst().orElse(null);
      if (ты != null) {
         ServerWorld мир = сервер.getOverworld();
         if (мир.getSeed() != 20261031L) {
            ты.sendMessage(Text.literal("Это не мир проверки. Выйди в главное меню и нажми клавишу там.").formatted(Formatting.YELLOW), false);
         } else {
            boolean мусорный = мусорный(сервер);
            if (мусорный) {
            }

            if (!мусорный && Уход.ушёл(мир)) {
               ты.sendMessage(Text.literal("Боря ушёл из этого мира навсегда: сцены его тут больше не ставят.").formatted(Formatting.YELLOW), false);
            } else {
               List<Проверка.Пункт> сцены = мусорный ? ПроверкаБета.УХОД : ПУНКТЫ;
               List<Проверка.ВКруге> круг = (мусорный ? СЕЙЧАС_УХОД : СЕЙЧАС)
                  .stream()
                  .filter(вx -> сцены.stream().anyMatch(х -> х.имя().equals(вx.сцена())))
                  .toList();
               if (круг.isEmpty()) {
                  ты.sendMessage(Text.literal("Проверять клавишей пока нечего: в тест-листе нет сцен для неё.").formatted(Formatting.YELLOW), false);
               } else {
                  Path файл = сервер.getSavePath(WorldSavePath.ROOT).resolve("проверка.txt");
                  int номер = место(круг, прочитать(файл));
                  if (дальше) {
                     номер = (номер + 1) % круг.size();
                  }

                  записать(файл, круг, номер);
                  Проверка.ВКруге в = круг.get(номер);
                  Проверка.Пункт пункт = сцены.stream().filter(х -> х.имя().equals(в.сцена())).findFirst().orElseThrow();
                  if (мусорный) {
                     Уход.забытьДляПроверки(мир);
                  }

                  поставить(мир, ты, пункт);
                  ты.sendMessage(
                     Text.literal("Пункт " + в.пункт() + ": " + пункт.имя() + " (" + (номер + 1) + " из " + круг.size() + ")").formatted(Formatting.GOLD),
                     false
                  );
                  ты.sendMessage(Text.literal("Сделай: " + пункт.сделать()), false);
                  ты.sendMessage(Text.literal("Должно быть: " + пункт.должно()), false);
                  ты.sendMessage(Text.literal("Клавиша: ещё раз. Shift и клавиша: следующая.").formatted(Formatting.GRAY), false);
               }
            }
         }
      }
   }

   public static boolean мусорный(MinecraftServer сервер) {
      Path папка = сервер.getSavePath(WorldSavePath.ROOT).toAbsolutePath().normalize().getFileName();
      return папка != null && "borya-uhod-proverka".equals(папка.toString());
   }

   private static List<String> старыйКруг() {
      List<String> к = new ArrayList<>();

      for (int i = 35; i <= 39; i++) {
         к.add("Ш" + i);
      }

      for (int i = 1; i <= 9; i++) {
         к.add("П" + i);
      }

      for (String п : "3.1 3.2 4.1 5.1 5.2 6.1 8.1 8.2 8.3 8.4 8.5 9.1 9.2 9.3 9.4 10.1 10.2 10.3 10.4 11.1 11.2 11.3 11.4 14.1 16.1".split(" ")) {
         к.add(п);
      }

      for (int i = 1; i <= 34; i++) {
         к.add("Ш" + i);
      }

      return List.copyOf(к);
   }

   public static int место(List<Проверка.ВКруге> круг, List<String> файл) {
      String сцена = null;
      String пункт = null;
      List<String> порядок = List.of();
      if (файл.size() == 1 && файл.get(0).trim().matches("\\d+")) {
         int n = Integer.parseInt(файл.get(0).trim());
         String было = n >= 0 && n < КРУГ_ДО.size() ? КРУГ_ДО.get(n) : "?";

         for (int i = 0; !СЕЙЧАС_ПЕРВЫЙ.isEmpty() && i < круг.size(); i++) {
            if (круг.get(i).сцена().equals(СЕЙЧАС_ПЕРВЫЙ.get(0).сцена())) {
               McFriend.LOGGER.info("ПРОВЕРКА | старое место {} (было {}) — с первой сцены первого чата: {}", new Object[]{n, было, круг.get(i).пункт()});
               return i;
            }
         }

         return 0;
      } else {
         for (String с : файл) {
            if (с.startsWith("сцена: ")) {
               сцена = с.substring(7).trim();
            } else if (с.startsWith("пункт: ")) {
               пункт = с.substring(7).trim();
            } else if (с.startsWith("круг: ")) {
               порядок = List.of(с.substring(6).trim().split(";"));
            }
         }

         for (int i = 0; сцена != null && i < круг.size(); i++) {
            if (круг.get(i).сцена().equals(сцена)) {
               return i;
            }
         }

         int откуда = пункт == null ? -1 : порядок.indexOf(пункт);

         for (int шаг = 0; откуда >= 0 && шаг < порядок.size(); шаг++) {
            String п = порядок.get((откуда + шаг) % порядок.size());

            for (int i = 0; i < круг.size(); i++) {
               if (круг.get(i).пункт().equals(п)) {
                  return i;
               }
            }
         }

         return 0;
      }
   }

   private static List<String> прочитать(Path файл) {
      try {
         return Files.exists(файл) ? Files.readAllLines(файл, StandardCharsets.UTF_8) : List.of();
      } catch (IOException беда) {
         return List.of();
      }
   }

   private static void записать(Path файл, List<Проверка.ВКруге> круг, int номер) {
      StringBuilder порядок = new StringBuilder();

      for (Проверка.ВКруге в : круг) {
         порядок.append(порядок.length() == 0 ? "" : ";").append(в.пункт());
      }

      try {
         Files.writeString(
            файл, "сцена: " + круг.get(номер).сцена() + "\nпункт: " + круг.get(номер).пункт() + "\nкруг: " + порядок + "\n", StandardCharsets.UTF_8
         );
      } catch (IOException беда) {
         McFriend.LOGGER.warn("ПРОВЕРКА | не записал место в круге: {}", беда.toString());
      }
   }

   public record ВКруге(String пункт, String сцена) {
   }

   private record Ждёт(Predicate<BoryaEntity> когда, Consumer<BoryaEntity> что) {
   }

   public record Пункт(String имя, String сделать, String должно, Consumer<Проверка.Сцена> ставит) {
   }

   public static final class Сцена {
      public final ServerWorld мир;
      public final ServerPlayerEntity ты;
      private BoryaEntity боря;
      private boolean заТобой;
      private BlockPos боряВ;
      private boolean держать;
      private BlockPos кроватьБори;
      private BlockPos домикВ;
      private HomeMemory.Дом домБори;
      private Consumer<BoryaEntity> потом;
      private boolean сТопором;

      Сцена(ServerWorld мир, ServerPlayerEntity ты) {
         this.мир = мир;
         this.ты = ты;
      }

      public Проверка.Сцена дерево(BlockPos низ) {
         this.куски(низ, 1);
         if (!this.целое(низ)) {
            for (BlockPos p : BlockPos.iterate(низ.add(-5, 0, -5), низ.add(5, 14, 5))) {
               BlockState блок = this.мир.getBlockState(p);
               if (Trees.бревно(блок) || блок.isIn(BlockTags.LEAVES) || блок.isIn(BlockTags.SAPLINGS)) {
                  this.мир.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
               }
            }

            ((ConfiguredFeature)this.мир.getRegistryManager().get(RegistryKeys.CONFIGURED_FEATURE).getOrThrow(TreeConfiguredFeatures.OAK))
               .generate(this.мир, this.мир.getChunkManager().getChunkGenerator(), Random.create(низ.asLong()), низ);
            McFriend.LOGGER.info("ПРОВЕРКА | дерево {} выросло заново", низ.toShortString());
         }

         return this;
      }

      public Проверка.Сцена деревоНаЗемле(int x, int z) {
         this.куски(new BlockPos(x, 0, z), 1);
         int y = this.мир.getChunkManager().getChunkGenerator().getHeight(x, z, Type.OCEAN_FLOOR_WG, this.мир, this.мир.getChunkManager().getNoiseConfig());
         return this.дерево(new BlockPos(x, y, z));
      }

      public Проверка.Сцена встать(BlockPos низ) {
         this.куски(низ, 2);
         int x = низ.getX() + 3;
         int z = низ.getZ();
         double y = this.мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z);
         this.ты.teleport(this.мир, x + 0.5, y, z + 0.5, 90.0F, 10.0F);
         this.ты.setVelocity(Vec3d.ZERO);
         this.ты.onLanding();
         return this;
      }

      public Проверка.Сцена коробка(BlockPos центр) {
         this.куски(центр, 2);
         this.безЗверей(центр);
         int x = центр.getX();
         int z = центр.getZ();
         int y = центр.getY();
         Placed отметки = Placed.of(this.мир);

         for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
               for (int h = y - 1; h <= y + 3; h++) {
                  boolean стена = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                  boolean дырка = dx == 2 && dz == 0 && (h == y || h == y + 1);
                  boolean пусто = дырка || !стена && h >= y && h < y + 3;
                  BlockPos где = new BlockPos(x + dx, h, z + dz);
                  this.мир.setBlockState(где, пусто ? Blocks.AIR.getDefaultState() : Blocks.DIRT.getDefaultState(), 3);
                  if (!пусто) {
                     отметки.отметить(где);
                  }
               }
            }
         }

         for (int dx = 3; dx <= 4; dx++) {
            this.мир.setBlockState(new BlockPos(x + dx, y - 1, z), Blocks.DIRT.getDefaultState(), 3);

            for (int h = y; h <= y + 1; h++) {
               this.мир.setBlockState(new BlockPos(x + dx, h, z), Blocks.AIR.getDefaultState(), 3);
            }
         }

         this.ты.teleport(this.мир, x + 4.5, y, z + 0.5, 90.0F, 39.0F);
         this.ты.setVelocity(Vec3d.ZERO);
         this.ты.onLanding();
         this.ты.getInventory().setStack(this.ты.getInventory().selectedSlot, new ItemStack(Items.DIRT, 16));
         this.боряВ = new BlockPos(x, y, z);
         this.держать = true;
         return this;
      }

      public Проверка.Сцена яма(BlockPos центр) {
         this.куски(центр, 2);
         this.безЗверей(центр);
         int x = центр.getX();
         int z = центр.getZ();
         int y = центр.getY();

         for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
               for (int h = y - 4; h <= y + 4; h++) {
                  boolean яма = dx == 0 && dz == 0 && (h == y - 1 || h == y - 2);
                  Block что = h < y && !яма ? (h == y - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT) : Blocks.AIR;
                  this.мир.setBlockState(new BlockPos(x + dx, h, z + dz), что.getDefaultState(), 3);
               }
            }
         }

         BlockPos край = new BlockPos(x - 1, y, z);
         this.мир.setBlockState(край, Blocks.DIRT.getDefaultState(), 3);
         Placed.of(this.мир).отметить(край);
         this.ты.teleport(this.мир, x + 2.5, y, z + 0.5, 90.0F, 24.0F);
         this.ты.setVelocity(Vec3d.ZERO);
         this.ты.onLanding();
         this.ты.getInventory().setStack(this.ты.getInventory().selectedSlot, new ItemStack(Items.DIRT, 16));
         this.боряВ = new BlockPos(x, y - 2, z);
         this.держать = true;
         return this;
      }

      public Проверка.Сцена вРуку(Item что) {
         this.ты.getInventory().setStack(this.ты.getInventory().selectedSlot, new ItemStack(что));
         return this;
      }

      public Проверка.Сцена ночью() {
         this.мир.getServer().getOverworld().setTimeOfDay(110000L);
         BoryaProgress.часыСдвинули(this.мир.getServer().getOverworld());
         return this;
      }

      public Проверка.Сцена подождиМеня() {
         this.держать = true;
         return this;
      }

      public Проверка.Сцена кровати() {
         int x = this.домикВ.getX();
         int y = this.домикВ.getY();
         int z = this.домикВ.getZ();
         this.поставитьКровать(x - 1, y, z);
         this.поставитьКровать(x + 1, y, z);
         this.кроватьБори = new BlockPos(x + 1, y, z - 1);
         this.боряВ = new BlockPos(x, y, z);
         this.ты.teleport(this.мир, x + 0.5, y, z + 1.5, 135.0F, 43.0F);
         this.ты.setVelocity(Vec3d.ZERO);
         this.ты.onLanding();
         return this;
      }

      private void поставитьКровать(int x, int y, int z) {
         BlockState кровать = (BlockState)Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH);
         this.мир.setBlockState(new BlockPos(x, y, z), (BlockState)кровать.with(BedBlock.PART, BedPart.FOOT), 2);
         this.мир.setBlockState(new BlockPos(x, y, z - 1), (BlockState)кровать.with(BedBlock.PART, BedPart.HEAD), 2);
      }

      public Проверка.Сцена заТобой() {
         this.заТобой = true;
         return this;
      }

      private void безЗверей(BlockPos центр) {
         for (AnimalEntity зверь : this.мир.getNonSpectatingEntities(AnimalEntity.class, new Box(центр).expand(10.0))) {
            зверь.discard();
         }
      }

      private void куски(BlockPos где, int радиус) {
         for (int dx = -радиус; dx <= радиус; dx++) {
            for (int dz = -радиус; dz <= радиус; dz++) {
               this.мир.getChunk((где.getX() >> 4) + dx, (где.getZ() >> 4) + dz);
            }
         }
      }

      private boolean целое(BlockPos низ) {
         for (int y = 0; y < 4; y++) {
            if (!Trees.бревно(this.мир.getBlockState(низ.up(y)))) {
               return false;
            }
         }

         int листьев = 0;

         for (BlockPos p : BlockPos.iterate(низ.add(-3, 2, -3), низ.add(3, 9, 3))) {
            if (Trees.живаяЛиства(this.мир.getBlockState(p))) {
               листьев++;
            }
         }

         return листьев >= 10;
      }

      public Проверка.Сцена наМесте(BlockPos где, float поворот) {
         this.куски(где, 3);
         this.ты.teleport(this.мир, где.getX() + 0.5, где.getY(), где.getZ() + 0.5, поворот, 10.0F);
         this.ты.setVelocity(Vec3d.ZERO);
         this.ты.onLanding();
         return this;
      }

      public Проверка.Сцена зомбиЗаСпиной(int x, int z) {
         this.куски(new BlockPos(x, 0, z), 3);
         int y = this.мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z);
         this.безЗверей(new BlockPos(x - 6, y, z));
         this.наМесте(new BlockPos(x, y, z), 90.0F);
         this.вРуку(Items.IRON_SWORD);
         this.держать = true;
         return this.потом(боря -> {
            боря.requestTeleport(x - 12 + 0.5, this.мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x - 12, z), z + 0.5);
            боря.setYaw(90.0F);
            боря.setBodyYaw(90.0F);
            боря.setHeadYaw(90.0F);
            HuskEntity кадавр = (HuskEntity)EntityType.HUSK.create(this.мир);
            кадавр.refreshPositionAndAngles(x - 2 + 0.5, this.мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x - 2, z), z + 0.5, -90.0F, 0.0F);
            кадавр.setAiDisabled(true);
            кадавр.setPersistent();
            кадавр.ambientSoundChance = -2400;
            боря.addCommandTag("mcfriend.без_драки");
            this.мир.spawnEntity(кадавр);
         });
      }

      public Проверка.Сцена бегаешьРядом(int x, int z) {
         this.куски(new BlockPos(x, 0, z), 3);
         int y = this.мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z);
         this.безЗверей(new BlockPos(x - 5, y, z));
         this.наМесте(new BlockPos(x, y, z), 90.0F);
         this.ты.getInventory().setStack(this.ты.getInventory().selectedSlot, new ItemStack(Items.DIRT, 64));
         return this.потом(боря -> боря.requestTeleport(x - 5 + 0.5, this.мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x - 5, z), z + 0.5));
      }

      public Проверка.Сцена наОстрове(int x, int z) {
         this.куски(new BlockPos(x, 0, z), 3);
         int y = this.рельеф(x, z);

         for (int dx = -11; dx <= 11; dx++) {
            for (int dz = -11; dz <= 11; dz++) {
               int даль = Math.max(Math.abs(dx), Math.abs(dz));

               for (int h = y - 3; h <= y + 10; h++) {
                  boolean вода = h >= y - 2 && h < y && даль >= 4 && даль <= 8;
                  this.мир
                     .setBlockState(
                        new BlockPos(x + dx, h, z + dz),
                        вода ? Blocks.WATER.getDefaultState() : (h < y ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState()),
                        2
                     );
               }
            }
         }

         this.деревоНаЗемле(x, z - 15);
         this.деревоНаЗемле(x - 7, z - 15);
         this.деревоНаЗемле(x + 7, z - 15);
         this.деревоНаЗемле(x, z - 21);
         this.безЗверей(new BlockPos(x, y, z));
         this.наМесте(new BlockPos(x, y, z), 180.0F);
         return this.потом(боря -> боря.requestTeleport(x + 0.5, y, z - 10 + 0.5));
      }

      public Проверка.Сцена уОзера(int x, int z) {
         this.куски(new BlockPos(x, 0, z), 3);
         int y = this.рельеф(x, z);

         for (int dx = -22; dx <= 22; dx++) {
            for (int dz = -22; dz <= 22; dz++) {
               boolean озеро = Math.max(Math.abs(dx), Math.abs(dz)) <= 18;

               for (int h = y - 6; h <= y + 10; h++) {
                  boolean вода = озеро && h >= y - 5 && h < y;
                  this.мир
                     .setBlockState(
                        new BlockPos(x + dx, h, z + dz),
                        вода ? Blocks.WATER.getDefaultState() : (h < y ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState()),
                        2
                     );
               }
            }
         }

         this.безЗверей(new BlockPos(x, y, z));
         this.наМесте(new BlockPos(x, y, z - 20), 0.0F);
         return this.потом(боря -> боря.requestTeleport(x + 3 + 0.5, y, z - 20 + 0.5));
      }

      public Проверка.Сцена когда(Predicate<BoryaEntity> когда, Consumer<BoryaEntity> что) {
         Проверка.ждать(когда, что);
         return this;
      }

      public Проверка.Сцена через(int тиков, Consumer<BoryaEntity> что) {
         Проверка.через(тиков, что);
         return this;
      }

      public Проверка.Сцена поле(int x, int z, int даль) {
         this.куски(new BlockPos(x, 0, z), 3);
         int y = this.мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z);
         this.безЗверей(new BlockPos(x - даль, y, z));
         this.наМесте(new BlockPos(x, y, z), 90.0F);
         return this.потом(боря -> боря.requestTeleport(x - даль + 0.5, this.мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x - даль, z), z + 0.5));
      }

      public Проверка.Сцена подНавесом(int x, int z) {
         this.куски(new BlockPos(x, 0, z), 3);
         int y = this.рельеф(x, z);

         for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
               this.мир.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.STONE.getDefaultState(), 2);

               for (int h = y; h <= y + 6; h++) {
                  this.мир.setBlockState(new BlockPos(x + dx, h, z + dz), Blocks.AIR.getDefaultState(), 2);
               }
            }
         }

         for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
               int даль = Math.max(Math.abs(dx), Math.abs(dz));
               if (даль <= 1 || даль == 3) {
                  this.мир.setBlockState(new BlockPos(x + dx, y + 2, z + dz), Blocks.OAK_PLANKS.getDefaultState(), 2);
               }

               if (Math.abs(dx) == 3 && Math.abs(dz) == 3) {
                  this.мир.setBlockState(new BlockPos(x + dx, y, z + dz), Blocks.OAK_LOG.getDefaultState(), 2);
                  this.мир.setBlockState(new BlockPos(x + dx, y + 1, z + dz), Blocks.OAK_LOG.getDefaultState(), 2);
               }
            }
         }

         this.безЗверей(new BlockPos(x, y, z));
         this.наМесте(new BlockPos(x + 5, y, z), 90.0F);
         this.ты.getInventory().setStack(this.ты.getInventory().selectedSlot, new ItemStack(Items.DIRT, 64));
         this.мир.getServer().getOverworld().setWeather(0, 24000, true, false);
         return this.потом(боря -> боря.requestTeleport(x + 0.5, y, z + 0.5));
      }

      public Проверка.Сцена заЗабором(int x, int z) {
         this.куски(new BlockPos(x, 0, z), 3);
         int y = this.рельеф(x, z);

         for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
               this.мир.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.STONE.getDefaultState(), 2);

               for (int h = y; h <= y + 6; h++) {
                  this.мир.setBlockState(new BlockPos(x + dx, h, z + dz), Blocks.AIR.getDefaultState(), 2);
               }
            }
         }

         for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) == 3) {
                  this.мир.setBlockState(new BlockPos(x + dx, y, z + dz), Blocks.OAK_FENCE.getDefaultState(), 3);
               }
            }
         }

         this.роща(x - 14, z);
         this.безЗверей(new BlockPos(x, y, z));
         this.наМесте(new BlockPos(x, y, z), 90.0F);
         return this.потом(боря -> боря.requestTeleport(x - 6 + 0.5, y, z + 0.5));
      }

      public Проверка.Сцена роща(int x, int z) {
         this.деревоНаЗемле(x, z);
         this.деревоНаЗемле(x, z + 7);
         this.деревоНаЗемле(x, z - 7);
         return this.деревоНаЗемле(x - 6, z);
      }

      private int рельеф(int x, int z) {
         return this.мир.getChunkManager().getChunkGenerator().getHeight(x, z, Type.OCEAN_FLOOR_WG, this.мир, this.мир.getChunkManager().getNoiseConfig());
      }

      public Проверка.Сцена строишьРядом(int x, int z) {
         this.куски(new BlockPos(x, 0, z), 3);
         int y = this.мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z);
         this.безЗверей(new BlockPos(x - 3, y, z));
         this.наМесте(new BlockPos(x, y, z), 90.0F);
         this.ты.getInventory().setStack(this.ты.getInventory().selectedSlot, new ItemStack(Items.DIRT, 64));
         return this.потом(боря -> боря.requestTeleport(x - 3 + 0.5, this.мир.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x - 3, z), z + 0.5));
      }

      public Проверка.Сцена домик(BlockPos где) {
         return this.домик(где, 2, false);
      }

      public Проверка.Сцена домик(BlockPos где, int r, boolean окна) {
         this.куски(где, 3);
         int x = где.getX();
         int z = где.getZ();
         int y = this.мир.getChunkManager().getChunkGenerator().getHeight(x, z, Type.OCEAN_FLOOR_WG, this.мир, this.мир.getChunkManager().getNoiseConfig());
         BlockState доска = Blocks.OAK_PLANKS.getDefaultState();

         for (int dx = -r - 1; dx <= r + 1; dx++) {
            for (int dz = -r - 1; dz <= r + 2; dz++) {
               for (int h = 0; h <= 10; h++) {
                  this.мир.setBlockState(new BlockPos(x + dx, y + h, z + dz), Blocks.AIR.getDefaultState(), 2);
               }

               this.мир.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.COBBLESTONE.getDefaultState(), 2);
            }
         }

         for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               this.мир.setBlockState(new BlockPos(x + dx, y + 4, z + dz), доска, 2);

               for (int h = 0; h < 4 && (Math.abs(dx) == r || Math.abs(dz) == r); h++) {
                  boolean стекло = окна && (h == 1 || h == 2) && (Math.abs(dx) != r || Math.abs(dz) != r);
                  this.мир.setBlockState(new BlockPos(x + dx, y + h, z + dz), стекло ? Blocks.GLASS.getDefaultState() : доска, 2);
               }
            }
         }

         BlockState дверь = (BlockState)Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.SOUTH);
         this.мир.setBlockState(new BlockPos(x, y, z + r), (BlockState)дверь.with(DoorBlock.HALF, DoubleBlockHalf.LOWER), 2);
         this.мир.setBlockState(new BlockPos(x, y + 1, z + r), (BlockState)дверь.with(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
         this.домБори = new HomeMemory.Дом(
            x + 0.5,
            z + 0.5,
            y,
            y + 4,
            new float[]{x - r, x + r + 1, x + r + 1, x - r},
            new float[]{z - r, z - r, z + r + 1, z + r + 1},
            HomeGuess.Ступень.ДОМ,
            0.9,
            false,
            0L,
            this.ты.getUuid()
         );
         this.домикВ = new BlockPos(x, y, z);
         return this;
      }

      public Проверка.Сцена потом(Consumer<BoryaEntity> что) {
         this.потом = что;
         return this;
      }

      public Проверка.Сцена сТопором() {
         this.сТопором = true;
         return this;
      }

      private BoryaEntity новыйБоря() {
         for (ServerWorld уровень : this.мир.getServer().getWorlds()) {
            for (BoryaEntity старый : уровень.getEntitiesByType(ModEntities.BORYA, кто -> true)) {
               старый.discard();
            }
         }

         this.боря = Появление.появиться(this.ты);
         if (this.боря != null && this.домБори != null) {
            this.боря.дом().поставить(this.домБори);
         }

         if (this.боря != null && this.потом != null) {
            this.потом.accept(this.боря);
         }

         if (this.боря != null && this.сТопором) {
            this.боря.bag().setStack(0, new ItemStack(Items.WOODEN_AXE));
         }

         if (this.боря != null && this.кроватьБори != null) {
            this.боря.кровать().назначить(this.боря, this.кроватьБори);
         }

         if (this.боря != null && this.заТобой) {
            this.боря.flip("ходить за мной", true);
         }

         if (this.боря != null && this.боряВ != null) {
            this.боря.requestTeleport(this.боряВ.getX() + 0.5, this.боряВ.getY(), this.боряВ.getZ() + 0.5);
         }

         if (this.боря != null && this.держать) {
            Замурован.держать(this.боря);
         }

         return this.боря;
      }
   }
}
