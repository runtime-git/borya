package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents.Load;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper.WrapperLookup;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import net.minecraft.world.PersistentState.Type;

public final class WorldSkills extends PersistentState {
   private static final String ИМЯ = "mcfriend_skills";
   private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
   private static final List<String> ИНСТРУМЕНТЫ_НА_СТЕНДЕ = List.of("borya.и1", "borya.и2", "borya.и3", "borya.и4", "borya.и5");
   private static final Type<WorldSkills> FACTORY = new Type(WorldSkills::новая, WorldSkills::load, null);
   private static volatile WorldSkills сейчас = new WorldSkills();
   volatile List<String> открытые = List.of();
   volatile int очкиБоя;
   volatile int уровеньБоя;
   volatile int опытБоя;
   volatile List<Integer> стенкиПоказаны;
   volatile List<String> узлыПоказаны;
   volatile Integer ступеньБояПоказана;
   volatile boolean замокБояСломан;
   volatile long прожито = -1L;
   volatile long часыБыли = -1L;
   volatile int очкиБориВзято;
   volatile int очкиБориПоказано;
   volatile Integer ступеньБориПоказана;
   volatile int очкиШахты;
   volatile int уровеньШахты;
   volatile int опытШахты;
   volatile List<Integer> стенкиШахтыПоказаны;
   volatile List<String> узлыШахтыПоказаны;
   volatile Integer ступеньШахтыПоказана;
   volatile boolean киркаШахтыПоказана;
   volatile long вместеВШахте;
   volatile List<String> рудыУчёбы = List.of();
   volatile boolean первыйУголь;
   volatile boolean первоеЖелезо;
   volatile boolean первыйЛазурит;
   volatile List<String> первыеРуды = List.of();
   volatile boolean первоеКопаниеЖдёт;
   volatile long окноШахтыОткрылосьМс;
   volatile boolean вернулсяВИгру;
   volatile long первоеКопаниеЖдётСМс;

   private WorldSkills() {
   }

   private static WorldSkills новая() {
      WorldSkills п = new WorldSkills();
      if (СТЕНД) {
         п.открытые = ИНСТРУМЕНТЫ_НА_СТЕНДЕ;
      }

      return п;
   }

   public static WorldSkills get() {
      return сейчас;
   }

   public static void register() {
      ServerWorldEvents.LOAD.register((Load)(сервер, мир) -> {
         if (мир.getRegistryKey() == World.OVERWORLD) {
            открыт(мир);
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)сервер -> сейчас = new WorldSkills());
      ServerTickEvents.END_SERVER_TICK.register((EndTick)сервер -> BoryaProgress.тик(сервер.getOverworld()));
   }

   private static void открыт(ServerWorld мир) {
      сейчас = (WorldSkills)мир.getPersistentStateManager().getOrCreate(FACTORY, "mcfriend_skills");
   }

   void изменено() {
      this.markDirty();
   }

   private static WorldSkills load(NbtCompound тег, WrapperLookup реестры) {
      WorldSkills п = new WorldSkills();
      п.открытые = строки(тег, "открытые");
      п.очкиБоя = тег.getInt("очкиБоя");
      п.уровеньБоя = тег.getInt("уровеньБоя");
      п.опытБоя = тег.getInt("опытБоя");
      п.стенкиПоказаны = тег.contains("стенкиПоказаны") ? числа(тег, "стенкиПоказаны") : null;
      п.узлыПоказаны = тег.contains("узлыПоказаны") ? строки(тег, "узлыПоказаны") : null;
      п.ступеньБояПоказана = тег.contains("ступеньБояПоказана") ? тег.getInt("ступеньБояПоказана") : null;
      п.замокБояСломан = тег.getBoolean("замокБояСломан");
      п.прожито = тег.contains("прожито") ? тег.getLong("прожито") : -1L;
      п.часыБыли = тег.contains("часыБыли") ? тег.getLong("часыБыли") : -1L;
      п.очкиБориВзято = тег.getInt("очкиБориВзято");
      п.очкиБориПоказано = тег.getInt("очкиБориПоказано");
      п.ступеньБориПоказана = тег.contains("ступеньБориПоказана") ? тег.getInt("ступеньБориПоказана") : null;
      п.очкиШахты = тег.getInt("очкиШахты");
      п.уровеньШахты = тег.getInt("уровеньШахты");
      п.опытШахты = тег.getInt("опытШахты");
      п.стенкиШахтыПоказаны = тег.contains("стенкиШахтыПоказаны") ? числа(тег, "стенкиШахтыПоказаны") : null;
      п.узлыШахтыПоказаны = тег.contains("узлыШахтыПоказаны") ? строки(тег, "узлыШахтыПоказаны") : null;
      п.ступеньШахтыПоказана = тег.contains("ступеньШахтыПоказана") ? тег.getInt("ступеньШахтыПоказана") : null;
      п.киркаШахтыПоказана = тег.getBoolean("киркаШахтыПоказана");
      п.вместеВШахте = тег.getLong("вместеВШахте");
      п.рудыУчёбы = тег.contains("рудыУчёбы") ? строки(тег, "рудыУчёбы") : List.of();
      п.первыйУголь = тег.getBoolean("первыйУголь");
      п.первоеЖелезо = тег.getBoolean("первоеЖелезо");
      п.первыйЛазурит = тег.getBoolean("первыйЛазурит");
      п.первыеРуды = тег.contains("первыеРуды") ? строки(тег, "первыеРуды") : List.of();
      п.первоеКопаниеЖдёт = тег.getBoolean("первоеКопаниеЖдёт");
      return п;
   }

   public NbtCompound writeNbt(NbtCompound nbt, WrapperLookup registryLookup) {
      NbtList открытые = new NbtList();
      this.открытые.forEach(s -> открытые.add(NbtString.of(s)));
      nbt.put("открытые", открытые);
      nbt.putInt("очкиБоя", this.очкиБоя);
      nbt.putInt("уровеньБоя", this.уровеньБоя);
      nbt.putInt("опытБоя", this.опытБоя);
      if (this.стенкиПоказаны != null) {
         NbtList стенки = new NbtList();
         this.стенкиПоказаны.forEach(i -> стенки.add(NbtInt.of(i)));
         nbt.put("стенкиПоказаны", стенки);
      }

      if (this.узлыПоказаны != null) {
         NbtList узлы = new NbtList();
         this.узлыПоказаны.forEach(s -> узлы.add(NbtString.of(s)));
         nbt.put("узлыПоказаны", узлы);
      }

      if (this.ступеньБояПоказана != null) {
         nbt.putInt("ступеньБояПоказана", this.ступеньБояПоказана);
      }

      nbt.putBoolean("замокБояСломан", this.замокБояСломан);
      nbt.putLong("прожито", this.прожито);
      nbt.putLong("часыБыли", this.часыБыли);
      nbt.putInt("очкиБориВзято", this.очкиБориВзято);
      nbt.putInt("очкиБориПоказано", this.очкиБориПоказано);
      if (this.ступеньБориПоказана != null) {
         nbt.putInt("ступеньБориПоказана", this.ступеньБориПоказана);
      }

      nbt.putInt("очкиШахты", this.очкиШахты);
      nbt.putInt("уровеньШахты", this.уровеньШахты);
      nbt.putInt("опытШахты", this.опытШахты);
      if (this.стенкиШахтыПоказаны != null) {
         NbtList стенки = new NbtList();
         this.стенкиШахтыПоказаны.forEach(i -> стенки.add(NbtInt.of(i)));
         nbt.put("стенкиШахтыПоказаны", стенки);
      }

      if (this.узлыШахтыПоказаны != null) {
         NbtList узлы = new NbtList();
         this.узлыШахтыПоказаны.forEach(s -> узлы.add(NbtString.of(s)));
         nbt.put("узлыШахтыПоказаны", узлы);
      }

      if (this.ступеньШахтыПоказана != null) {
         nbt.putInt("ступеньШахтыПоказана", this.ступеньШахтыПоказана);
      }

      nbt.putBoolean("киркаШахтыПоказана", this.киркаШахтыПоказана);
      nbt.putLong("вместеВШахте", this.вместеВШахте);
      NbtList руды = new NbtList();
      this.рудыУчёбы.forEach(s -> руды.add(NbtString.of(s)));
      nbt.put("рудыУчёбы", руды);
      nbt.putBoolean("первыйУголь", this.первыйУголь);
      nbt.putBoolean("первоеЖелезо", this.первоеЖелезо);
      nbt.putBoolean("первыйЛазурит", this.первыйЛазурит);
      NbtList первые = new NbtList();
      this.первыеРуды.forEach(s -> первые.add(NbtString.of(s)));
      nbt.put("первыеРуды", первые);
      nbt.putBoolean("первоеКопаниеЖдёт", this.первоеКопаниеЖдёт);
      return nbt;
   }

   private static List<String> строки(NbtCompound тег, String ключ) {
      List<String> с = new ArrayList<>();
      NbtList список = тег.getList(ключ, 8);

      for (int i = 0; i < список.size(); i++) {
         с.add(список.getString(i));
      }

      return List.copyOf(с);
   }

   private static List<Integer> числа(NbtCompound тег, String ключ) {
      List<Integer> с = new ArrayList<>();
      NbtList список = тег.getList(ключ, 3);

      for (int i = 0; i < список.size(); i++) {
         с.add(список.getInt(i));
      }

      return List.copyOf(с);
   }
}
