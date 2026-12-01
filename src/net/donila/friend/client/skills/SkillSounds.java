package net.donila.friend.client.skills;

import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.random.Random;

@Environment(EnvType.CLIENT)
final class SkillSounds {
   static final Random СЛУЧАЙ = Random.create();
   static final SoundEvent МУРЧАНИЕ = SoundEvent.of(McFriend.id("skills.purr"));
   static final SoundEvent АМЕТИСТ = SoundEvent.of(McFriend.id("skills.amethyst"));
   static final SoundEvent РАЙЗЕР = SoundEvent.of(McFriend.id("skills.riser"));
   static final SoundEvent СТУК = SoundEvent.of(McFriend.id("skills.stone_hit"));
   static SkillSounds.Слух слух;

   private SkillSounds() {
   }

   static float случ(double a, double b) {
      return (float)(a + СЛУЧАЙ.nextDouble() * (b - a));
   }

   static float разброс() {
      return СЛУЧАЙ.nextFloat() - СЛУЧАЙ.nextFloat();
   }

   static void звук(SoundEvent з, double громкость, double высота) {
      if (слух != null) {
         слух.звук(з.getId().toString(), громкость, высота);
      } else {
         MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(з, (float)высота, (float)громкость));
      }
   }

   @Environment(EnvType.CLIENT)
   interface Слух {
      void звук(String var1, double var2, double var4);
   }
}
