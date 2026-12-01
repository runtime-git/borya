package net.donila.friend.talk;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.util.Identifier;

public final class Met {
   private final Map<Identifier, Integer> сколько = new LinkedHashMap<>();
   private final Set<String> сказаноРаз = new HashSet<>();
   private final Map<Identifier, Set<String>> колода = new LinkedHashMap<>();
   private final Map<Identifier, String> прошлая = new LinkedHashMap<>();
   private boolean молчит;

   public Set<String> колода(Identifier вид) {
      return this.колода.computeIfAbsent(вид, любой -> new HashSet<>());
   }

   public String прошлая(Identifier вид) {
      return this.прошлая.get(вид);
   }

   public void молчит(boolean да) {
      this.молчит = да;
   }

   public void прошлая(Identifier вид, String текст) {
      if (!this.молчит) {
         this.прошлая.put(вид, текст);
      }
   }

   public int встреч(Identifier вид) {
      return this.сколько.getOrDefault(вид, 0);
   }

   public void встретил(Identifier вид) {
      if (!this.молчит) {
         this.сколько.merge(вид, 1, Integer::sum);
      }
   }

   public boolean сказанаРаз(Identifier вид, String текст) {
      return this.сказаноРаз.contains(ключ(вид, текст));
   }

   public void сказалРаз(Identifier вид, String текст) {
      if (!this.молчит) {
         this.сказаноРаз.add(ключ(вид, текст));
      }
   }

   public void забыть(Identifier вид) {
      this.сколько.remove(вид);
      this.сказаноРаз.removeIf(к -> к.startsWith(вид + "|"));
      this.колода.remove(вид);
      this.прошлая.remove(вид);
   }

   public Map<Identifier, Integer> снимок() {
      return new LinkedHashMap<>(this.сколько);
   }

   private static String ключ(Identifier вид, String текст) {
      return вид + "|" + текст;
   }

   public void save(NbtCompound tag) {
      NbtCompound встречи = new NbtCompound();

      for (Entry<Identifier, Integer> одна : this.сколько.entrySet()) {
         встречи.putInt(одна.getKey().toString(), одна.getValue());
      }

      NbtList раз = new NbtList();

      for (String к : this.сказаноРаз) {
         раз.add(NbtString.of(к));
      }

      NbtCompound колоды = new NbtCompound();

      for (Entry<Identifier, Set<String>> одна : this.колода.entrySet()) {
         NbtList сказано = new NbtList();

         for (String текст : одна.getValue()) {
            сказано.add(NbtString.of(текст));
         }

         колоды.put(одна.getKey().toString(), сказано);
      }

      NbtCompound последние = new NbtCompound();

      for (Entry<Identifier, String> одна : this.прошлая.entrySet()) {
         последние.putString(одна.getKey().toString(), одна.getValue());
      }

      NbtCompound всё = new NbtCompound();
      всё.put("сколько", встречи);
      всё.put("один раз", раз);
      всё.put("колода", колоды);
      всё.put("прошлая", последние);
      tag.put("Встречи", всё);
   }

   public void load(NbtCompound tag) {
      this.сколько.clear();
      this.сказаноРаз.clear();
      this.колода.clear();
      this.прошлая.clear();
      if (tag.contains("Встречи")) {
         NbtCompound всё = tag.getCompound("Встречи");
         NbtCompound встречи = всё.getCompound("сколько");

         for (String вид : встречи.getKeys()) {
            Identifier кто = Identifier.tryParse(вид);
            if (кто != null) {
               this.сколько.put(кто, встречи.getInt(вид));
            }
         }

         NbtList раз = всё.getList("один раз", 8);

         for (int i = 0; i < раз.size(); i++) {
            this.сказаноРаз.add(раз.getString(i));
         }

         NbtCompound колоды = всё.getCompound("колода");

         for (String вид : колоды.getKeys()) {
            Identifier кто = Identifier.tryParse(вид);
            if (кто != null) {
               NbtList сказано = колоды.getList(вид, 8);

               for (int i = 0; i < сказано.size(); i++) {
                  this.колода(кто).add(сказано.getString(i));
               }
            }
         }

         NbtCompound последние = всё.getCompound("прошлая");

         for (String вид : последние.getKeys()) {
            Identifier кто = Identifier.tryParse(вид);
            if (кто != null) {
               this.прошлая.put(кто, последние.getString(вид));
            }
         }
      }
   }
}
