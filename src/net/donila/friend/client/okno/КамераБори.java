package net.donila.friend.client.okno;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.okno.ОкноБориСостояние;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.gl.VertexBuffer.Usage;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.FogShape;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.render.block.BlockModelRenderer;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LightType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.Biome.Precipitation;
import net.minecraft.world.chunk.ChunkSection;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public final class КамераБори {
   static ShaderProgram шейдер;
   static final float ВПОЛОБОРОТА = 40.0F;
   static final float НАКЛОН = 15.0F;
   static final float НАКЛОН_МИН = -10.0F;
   static final float НАКЛОН_МАКС = 80.0F;
   static final float ДАЛЬ = 4.2F;
   static final float ОБЗОР = 50.0F;
   static final float ТУМАН_ОТ = 22.0F;
   static final float ТУМАН_ДО = 30.0F;
   static final float ВЫРЕЗ = 1.25F;
   static final float ВЫРЕЗ_НЕ_ДОХОДЯ = 0.45F;
   static final float ВЫРЕЗ_ВЫШЕ_НОГ = 1.05F;
   static final float[] ЗЕМЛЯ = new float[]{0.07F, 0.06F, 0.055F};
   static final float ПОДСВЕТКА = 0.25F;
   static final int СВЕТ_БОРИ = 11;
   static final int СВЕТ_ВЕЩЕЙ = 9;
   static final int СВЕТ_СУЩЕСТВ = 9;
   private static final Identifier ДОЖДЬ = Identifier.ofVanilla("textures/environment/rain.png");
   private static final Identifier СНЕГ = Identifier.ofVanilla("textures/environment/snow.png");
   static final int ОСАДКИ_ВОКРУГ = 10;
   private static final float[] СТРУЙКА_X = new float[1024];
   private static final float[] СТРУЙКА_Z = new float[1024];
   static final long СТРОИТЬ_НС = 5000000L;
   static final float МЫШЬ_ВБОК = 240.0F;
   static final float МЫШЬ_ВВЕРХ = 120.0F;
   private static final float ГРАД = (float) (Math.PI / 180.0);
   private static final Long2ObjectOpenHashMap<КамераБори.Сетка> СЕТКИ;
   private static BufferAllocator[] буферы;
   private static SimpleFramebuffer картинка;
   private static SimpleFramebuffer маска;
   private static float база;
   private static float тянутоВбок;
   private static float тянутоВверх;
   private static boolean тянут;
   private static long было;
   private static float небо;
   private static float водаТиков;
   private static float водаОт;
   private static float водаДо;
   static final float ВОДА_ОТ = -8.0F;
   static final float ВОДА_ДО = 96.0F;
   private static final КамераБори.КамераЧастиц КАМЕРА_ЧАСТИЦ;

   private КамераБори() {
   }

   static boolean можно() {
      return шейдер != null;
   }

   static void взять() {
      тянут = true;
   }

   static void тянуть(double поШирине, double поВысоте) {
      тянутоВбок += (float)(поШирине * 240.0);
      тянутоВверх = MathHelper.clamp(тянутоВверх + (float)(поВысоте * 120.0), -25.0F, 65.0F);
   }

   static void отпустить() {
      тянут = false;
   }

   static void закрыть() {
      ObjectIterator var0 = СЕТКИ.values().iterator();

      while (var0.hasNext()) {
         КамераБори.Сетка с = (КамераБори.Сетка)var0.next();
         освободить(с);
      }

      СЕТКИ.clear();
      МирКопия.ОН.убранные.clear();
      if (буферы != null) {
         for (BufferAllocator б : буферы) {
            б.close();
         }

         буферы = null;
      }

      if (картинка != null) {
         картинка.delete();
         картинка = null;
      }

      if (маска != null) {
         маска.delete();
         маска = null;
      }

      база = Float.NaN;
      небо = Float.NaN;
      водаТиков = 0.0F;
      водаДо = 0.0F;
      водаОт = 0.0F;
      тянутоВбок = 0.0F;
      тянутоВверх = 0.0F;
      тянут = false;
      было = 0L;
   }

   private static void освободить(КамераБори.Сетка с) {
      for (VertexBuffer vb : с.слои()) {
         if (vb != null) {
            vb.close();
         }
      }
   }

   static void рисовать(DrawContext g, LivingEntity кого, int x1, int y1, int x2, int y2, float доля) {
      MinecraftClient игра = MinecraftClient.getInstance();
      int w = x2 - x1;
      int h = y2 - y1;
      if (w > 0 && h > 0 && шейдер != null) {
         g.draw();
         long сейчас = Util.getMeasuringTimeMs();
         float dt = было == 0L ? 0.0F : Math.min(0.1F, (float)(сейчас - было) / 1000.0F);
         было = сейчас;
         Vec3d он = кого.getLerpedPos(доля);
         float цель = MathHelper.lerpAngleDegrees(доля, кого.prevBodyYaw, кого.bodyYaw) + 180.0F - 40.0F;
         база = Float.isNaN(база) ? цель : база + MathHelper.wrapDegrees(цель - база) * (1.0F - (float)Math.exp(-dt / 0.5F));
         if (!тянут) {
            float тает = (float)Math.exp(-dt / 0.25F);
            тянутоВбок *= тает;
            тянутоВверх *= тает;
         }

         float поворот = база + тянутоВбок;
         float наклон = MathHelper.clamp(15.0F + тянутоВверх, -10.0F, 80.0F);
         Vec3d середина = он.add(0.0, кого.getHeight() * 0.55F, 0.0);
         Vec3d камера = середина.subtract(Vec3d.fromPolar(наклон, поворот).multiply(4.2F));
         строить(камера);
         ОкноБориСостояние с = ОкноБориScreen.состояние;
         float солнце = с == null ? 0.0F : с.солнце();
         float дождь = с == null ? 0.0F : с.дождь();
         float гроза = с == null ? 0.0F : с.гроза();
         МирКопия мир = МирКопия.ОН;
         int надГоловой = мир.getLightLevel(LightType.SKY, BlockPos.ofFloored(он.x, он.y + кого.getStandingEyeHeight(), он.z));
         небо = Float.isNaN(небо) ? надГоловой : небо + (надГоловой - небо) * (1.0F - (float)Math.exp(-dt / 0.6F));
         float[] вода = вода(мир, камера, dt);
         float[] фон = вода != null ? вода : фон(мир, он, солнце, дождь, гроза, небо / 15.0F);
         if (картинка == null) {
            картинка = new SimpleFramebuffer(w, h, true, MinecraftClient.IS_SYSTEM_MAC);
            маска = new SimpleFramebuffer(w, h, false, MinecraftClient.IS_SYSTEM_MAC);
         } else if (картинка.textureWidth != w || картинка.textureHeight != h) {
            картинка.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
            маска.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
         }

         картинка.setClearColor(фон[0], фон[1], фон[2], 1.0F);
         картинка.clear(MinecraftClient.IS_SYSTEM_MAC);
         картинка.beginWrite(true);
         Matrix4f проекция = new Matrix4f().perspective(0.87266463F, (float)w / h, 0.05F, 128.0F);
         Matrix4f вид = new Matrix4f().rotateX(наклон * (float) (Math.PI / 180.0)).rotateY((поворот + 180.0F) * (float) (Math.PI / 180.0));
         мир(игра, проекция, вид, камера, середина, он, фон, солнце, дождь, гроза, w, h);
         вещиИБоря(игра, кого, проекция, вид, камера, середина, он, доля, поворот, наклон, фон);
         прозрачное(игра, проекция, вид, камера);
         частицы(игра, проекция, вид, камера, поворот, наклон, доля, фон);
         игра.getFramebuffer().beginWrite(true);
         вставить(g, игра, x1, y1, x2, y2);
      }
   }

   private static float[] фон(МирКопия мир, Vec3d он, float солнце, float дождь, float гроза, float открыто) {
      Biome место = мир.место(MathHelper.floor(он.x), MathHelper.floor(он.y), MathHelper.floor(он.z));
      int цвет = место != null ? место.getSkyColor() : 7907327;
      float яр = 0.18F + 0.82F * MathHelper.clamp(MathHelper.cos(солнце * (float) (Math.PI * 2)) * 2.0F + 0.5F, 0.0F, 1.0F);
      float r = (цвет >> 16 & 0xFF) / 255.0F * яр;
      float g = (цвет >> 8 & 0xFF) / 255.0F * яр;
      float b = (цвет & 0xFF) / 255.0F * яр;
      if (дождь > 0.0F) {
         float серый = (r * 0.3F + g * 0.59F + b * 0.11F) * 0.6F;
         float k = 1.0F - дождь * 0.75F;
         r = r * k + серый * (1.0F - k);
         g = g * k + серый * (1.0F - k);
         b = b * k + серый * (1.0F - k);
      }

      if (гроза > 0.0F) {
         float серый = (r * 0.3F + g * 0.59F + b * 0.11F) * 0.2F;
         float k = 1.0F - гроза * 0.75F;
         r = r * k + серый * (1.0F - k);
         g = g * k + серый * (1.0F - k);
         b = b * k + серый * (1.0F - k);
      }

      float пещера = 0.035F;
      return new float[]{MathHelper.lerp(открыто, пещера, r), MathHelper.lerp(открыто, пещера, g), MathHelper.lerp(открыто, пещера * 1.25F, b)};
   }

   private static float[] вода(МирКопия мир, Vec3d камера, float dt) {
      BlockPos где = BlockPos.ofFloored(камера);
      FluidState в = мир.getFluidState(где);
      boolean вВоде = в.isIn(FluidTags.WATER) && камера.y < где.getY() + в.getHeight(мир, где);
      float тиков = dt * 20.0F;
      водаТиков = вВоде ? Math.min(600.0F, водаТиков + тиков) : Math.max(0.0F, водаТиков - 10.0F * тиков);
      if (!вВоде) {
         водаДо = 0.0F;
         водаОт = 0.0F;
         return null;
      }

      float зрение = водаТиков >= 600.0F
         ? 1.0F
         : MathHelper.clamp(водаТиков / 100.0F, 0.0F, 1.0F) * 0.6F
            + (водаТиков < 100.0F ? 0.0F : MathHelper.clamp((водаТиков - 100.0F) / 500.0F, 0.0F, 1.0F)) * 0.39999998F;
      водаОт = -8.0F;
      водаДо = 96.0F * Math.max(0.25F, зрение);
      Biome место = мир.место(где.getX(), где.getY(), где.getZ());
      int цвет = место != null ? место.getWaterFogColor() : 329011;
      float r = (цвет >> 16 & 0xFF) / 255.0F;
      float g = (цвет >> 8 & 0xFF) / 255.0F;
      float b = (цвет & 0xFF) / 255.0F;
      if (r > 0.0F && g > 0.0F && b > 0.0F) {
         float w = Math.min(1.0F / r, Math.min(1.0F / g, 1.0F / b));
         r = r * (1.0F - зрение) + r * w * зрение;
         g = g * (1.0F - зрение) + g * w * зрение;
         b = b * (1.0F - зрение) + b * w * зрение;
      }

      return new float[]{r, g, b};
   }

   private static float водаДоля(double отКамеры) {
      return водаДо > водаОт ? (float)зажать((отКамеры - водаОт) / (водаДо - водаОт), 0.0, 1.0) : 0.0F;
   }

   private static void строить(Vec3d камера) {
      МирКопия мир = МирКопия.ОН;

      for (long где : мир.убранные.toLongArray()) {
         КамераБори.Сетка с = (КамераБори.Сетка)СЕТКИ.remove(где);
         if (с != null) {
            освободить(с);
         }
      }

      мир.убранные.clear();
      long начало = System.nanoTime();

      while (!мир.грязные.isEmpty() && System.nanoTime() - начало < 5000000L) {
         long где = ближний(мир.грязные, камера);
         мир.грязные.remove(где);
         КамераБори.Сетка старая = (КамераБори.Сетка)СЕТКИ.remove(где);
         if (старая != null) {
            освободить(старая);
         }

         КамераБори.Сетка новая = построить(мир, где, камера);
         if (новая != null) {
            СЕТКИ.put(где, новая);
         }
      }
   }

   private static long ближний(LongOpenHashSet какие, Vec3d камера) {
      long лучший = 0L;
      double ближе = Double.MAX_VALUE;
      LongIterator it = какие.iterator();

      while (it.hasNext()) {
         long где = it.nextLong();
         double dx = ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackX(где)) + 8 - камера.x;
         double dy = ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackY(где)) + 8 - камера.y;
         double dz = ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackZ(где)) + 8 - камера.z;
         double d = dx * dx + dy * dy + dz * dz;
         if (d < ближе) {
            ближе = d;
            лучший = где;
         }
      }

      return лучший;
   }

   private static КамераБори.Сетка построить(МирКопия мир, long где, Vec3d камера) {
      ChunkSection секция = мир.секция(где);
      if (секция != null && !секция.isEmpty()) {
         MinecraftClient игра = MinecraftClient.getInstance();
         BlockRenderManager блоки = игра.getBlockRenderManager();
         List<RenderLayer> слои = RenderLayer.getBlockLayers();
         if (буферы == null) {
            буферы = new BufferAllocator[слои.size()];

            for (int i = 0; i < слои.size(); i++) {
               буферы[i] = new BufferAllocator(слои.get(i).getExpectedBufferSize());
            }
         }

         BufferBuilder[] строят = new BufferBuilder[слои.size()];
         MatrixStack поза = new MatrixStack();
         Random случай = Random.create();
         int ox = ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackX(где));
         int oy = ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackY(где));
         int oz = ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackZ(где));
         Mutable p = new Mutable();
         List<BlockEntity> вещи = new ArrayList<>();
         BlockModelRenderer.enableBrightnessCache();

         try {
            for (int y = 0; y < 16; y++) {
               for (int z = 0; z < 16; z++) {
                  for (int x = 0; x < 16; x++) {
                     BlockState блок = секция.getBlockState(x, y, z);
                     if (!блок.isAir()) {
                        p.set(ox + x, oy + y, oz + z);
                        FluidState вода = блок.getFluidState();
                        if (!вода.isEmpty()) {
                           int i = слой(слои, RenderLayers.getFluidLayer(вода));
                           блоки.renderFluid(p, мир, строитель(строят, i), блок, вода);
                        }

                        BlockRenderType форма = блок.getRenderType();
                        if (форма == BlockRenderType.MODEL) {
                           int i = слой(слои, RenderLayers.getBlockLayer(блок));
                           поза.push();
                           поза.translate(x, y, z);
                           блоки.renderBlock(блок, p, мир, поза, строитель(строят, i), true, случай);
                           поза.pop();
                        } else if (форма == BlockRenderType.ENTITYBLOCK_ANIMATED && блок.getBlock() instanceof BlockEntityProvider сущ) {
                           BlockEntity вещь = сущ.createBlockEntity(p.toImmutable(), блок);
                           if (вещь != null) {
                              вещь.setWorld(игра.world);
                              вещи.add(вещь);
                           }
                        }
                     }
                  }
               }
            }
         } finally {
            BlockModelRenderer.disableBrightnessCache();
         }

         VertexBuffer[] var28 = new VertexBuffer[слои.size()];

         for (int var29 = 0; var29 < слои.size(); var29++) {
            BuiltBuffer сетка = строят[var29] == null ? null : строят[var29].endNullable();
            if (сетка != null) {
               if (слои.get(var29) == RenderLayer.getTranslucent()) {
                  сетка.sortQuads(буферы[var29], VertexSorter.byDistance((float)(камера.x - ox), (float)(камера.y - oy), (float)(камера.z - oz)));
               }

               VertexBuffer vb = new VertexBuffer(Usage.STATIC);
               vb.bind();
               vb.upload(сетка);
               var28[var29] = vb;
            }
         }

         VertexBuffer.unbind();

         for (BufferAllocator б : буферы) {
            б.clear();
         }

         return new КамераБори.Сетка(var28, вещи);
      } else {
         return null;
      }
   }

   private static BufferBuilder строитель(BufferBuilder[] строят, int i) {
      if (строят[i] == null) {
         строят[i] = new BufferBuilder(буферы[i], DrawMode.QUADS, VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL);
      }

      return строят[i];
   }

   private static int слой(List<RenderLayer> слои, RenderLayer какой) {
      int i = слои.indexOf(какой);
      return i < 0 ? 0 : i;
   }

   private static void мир(
      MinecraftClient игра,
      Matrix4f проекция,
      Matrix4f вид,
      Vec3d камера,
      Vec3d середина,
      Vec3d он,
      float[] фон,
      float солнце,
      float дождь,
      float гроза,
      int w,
      int h
   ) {
      ShaderProgram sh = шейдер;
      List<RenderLayer> слои = RenderLayer.getBlockLayers();
      float д = 1.0F - MathHelper.clamp(1.0F - (MathHelper.cos(солнце * (float) (Math.PI * 2)) * 2.0F + 0.2F), 0.0F, 1.0F);
      д *= 1.0F - дождь * 5.0F / 16.0F;
      д *= 1.0F - гроза * 5.0F / 16.0F;
      float темнота = д * 0.8F + 0.2F;
      float оттенок = MathHelper.lerp(0.35F, темнота, 1.0F);
      Vec3d к = середина.subtract(камера);
      sh.getUniformOrDefault("SkyFactor").set(темнота * 0.95F + 0.05F);
      sh.getUniformOrDefault("SkyTint").set(оттенок, оттенок, 1.0F);
      sh.getUniformOrDefault("Gamma").set(1.0F);
      sh.getUniformOrDefault("Lift").set(0.25F);
      sh.getUniformOrDefault("CutTo").set((float)к.x, (float)к.y, (float)к.z);
      sh.getUniformOrDefault("CutRadius").set(1.25F);
      sh.getUniformOrDefault("CutEnd").set(1.0F - 0.45F / (float)к.length());
      sh.getUniformOrDefault("CutFeet").set((float)(он.y - камера.y) + 1.05F);
      sh.getUniformOrDefault("CapTint").setAndFlip(ЗЕМЛЯ[0], ЗЕМЛЯ[1], ЗЕМЛЯ[2], 1.0F);
      sh.getUniformOrDefault("MaskSize").set(w, h);
      sh.getUniformOrDefault("FogCenter").set((float)(он.x - камера.x), (float)(середина.y - камера.y), (float)(он.z - камера.z));
      sh.getUniformOrDefault("FogFrom").set(22.0F);
      sh.getUniformOrDefault("FogTo").set(30.0F);
      sh.getUniformOrDefault("FogTint").setAndFlip(фон[0], фон[1], фон[2], 1.0F);
      sh.getUniformOrDefault("WaterFrom").set(водаОт);
      sh.getUniformOrDefault("WaterTo").set(водаДо);
      RenderSystem.setShaderTexture(0, SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
      int атлас = игра.getTextureManager().getTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).getGlId();
      RenderSystem.enableCull();
      RenderSystem.disableBlend();
      маска.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      маска.clear(MinecraftClient.IS_SYSTEM_MAC);
      маска.beginWrite(true);
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);

      for (int i = 0; i < слои.size(); i++) {
         if (!сквозь(слои.get(i))) {
            нарисовать(игра, sh, слои, i, 1.0F, атлас, проекция, вид, камера);
         }
      }

      картинка.beginWrite(true);
      RenderSystem.enableDepthTest();
      RenderSystem.depthFunc(515);
      RenderSystem.depthMask(true);
      GL11.glCullFace(1028);
      нарисовать(игра, sh, слои, слои.indexOf(RenderLayer.getSolid()), 2.0F, маска.getColorAttachment(), проекция, вид, камера);
      GL11.glCullFace(1029);
      RenderSystem.disableBlend();

      for (int i = 0; i < слои.size(); i++) {
         if (!сквозь(слои.get(i))) {
            нарисовать(игра, sh, слои, i, 0.0F, атлас, проекция, вид, камера);
         }
      }

      VertexBuffer.unbind();
      RenderSystem.disableBlend();
      RenderSystem.defaultBlendFunc();
   }

   private static void частицы(MinecraftClient игра, Matrix4f проекция, Matrix4f вид, Vec3d камера, float поворот, float наклон, float доля, float[] фон) {
      if (игра.world != null) {
         картинка.beginWrite(true);
         Matrix4f былаПроекция = new Matrix4f(RenderSystem.getProjectionMatrix());
         VertexSorter былаСортировка = RenderSystem.getVertexSorting();
         float туманОт = RenderSystem.getShaderFogStart();
         float туманДо = RenderSystem.getShaderFogEnd();
         float[] туманЦвет = (float[])RenderSystem.getShaderFogColor().clone();
         FogShape туманФорма = RenderSystem.getShaderFogShape();
         Matrix4fStack стек = RenderSystem.getModelViewStack();
         RenderSystem.setProjectionMatrix(проекция, VertexSorter.BY_DISTANCE);
         стек.pushMatrix();
         стек.identity();
         стек.mul(вид);
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setShaderFogStart(водаДо > водаОт ? водаОт : 26.2F);
         RenderSystem.setShaderFogEnd(водаДо > водаОт ? Math.min(водаДо, 34.2F) : 34.2F);
         RenderSystem.setShaderFogColor(фон[0], фон[1], фон[2], 1.0F);
         RenderSystem.setShaderFogShape(FogShape.SPHERE);
         RenderSystem.enableDepthTest();
         КАМЕРА_ЧАСТИЦ.поставить(камера, поворот, наклон);

         try {
            игра.particleManager.renderParticles(игра.gameRenderer.getLightmapTextureManager(), КАМЕРА_ЧАСТИЦ, доля);
         } finally {
            стек.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(былаПроекция, былаСортировка);
            RenderSystem.setShaderFogStart(туманОт);
            RenderSystem.setShaderFogEnd(туманДо);
            RenderSystem.setShaderFogColor(туманЦвет[0], туманЦвет[1], туманЦвет[2], туманЦвет[3]);
            RenderSystem.setShaderFogShape(туманФорма);
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
         }
      }
   }

   private static void прозрачное(MinecraftClient игра, Matrix4f проекция, Matrix4f вид, Vec3d камера) {
      ShaderProgram sh = шейдер;
      List<RenderLayer> слои = RenderLayer.getBlockLayers();
      картинка.beginWrite(true);
      RenderSystem.setShaderTexture(0, SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
      int атлас = игра.getTextureManager().getTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).getGlId();
      RenderSystem.enableDepthTest();
      RenderSystem.depthFunc(515);
      RenderSystem.depthMask(true);
      RenderSystem.enableCull();
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(770, 771, 1, 771);
      sh.getUniformOrDefault("CutRadius").set(0.0F);

      for (int i = 0; i < слои.size(); i++) {
         if (сквозь(слои.get(i))) {
            нарисовать(игра, sh, слои, i, 0.0F, атлас, проекция, вид, камера);
         }
      }

      sh.getUniformOrDefault("CutRadius").set(1.25F);
      VertexBuffer.unbind();
      RenderSystem.disableBlend();
      RenderSystem.defaultBlendFunc();
   }

   private static boolean сквозь(RenderLayer слой) {
      return слой == RenderLayer.getTranslucent() || слой == RenderLayer.getTripwire();
   }

   private static void нарисовать(
      MinecraftClient игра, ShaderProgram sh, List<RenderLayer> слои, int i, float режим, int вМаске, Matrix4f проекция, Matrix4f вид, Vec3d камера
   ) {
      if (i >= 0) {
         RenderLayer слой = слои.get(i);
         игра.getTextureManager().getTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).setFilter(false, слой != RenderLayer.getCutout());
         sh.initializeUniforms(DrawMode.QUADS, вид, проекция, игра.getWindow());
         sh.getUniformOrDefault("ColorModulator").setAndFlip(1.0F, 1.0F, 1.0F, 1.0F);
         sh.getUniformOrDefault("AlphaCut")
            .set(слой == RenderLayer.getCutoutMipped() ? 0.5F : (слой != RenderLayer.getCutout() && слой != RenderLayer.getTripwire() ? 0.0F : 0.1F));
         sh.getUniformOrDefault("Mode").set(режим);
         sh.addSampler("MaskSampler", вМаске);
         sh.bind();
         GlUniform сдвиг = sh.chunkOffset;
         ObjectIterator var11 = СЕТКИ.long2ObjectEntrySet().iterator();

         while (var11.hasNext()) {
            Entry<КамераБори.Сетка> е = (Entry<КамераБори.Сетка>)var11.next();
            VertexBuffer vb = ((КамераБори.Сетка)е.getValue()).слои()[i];
            if (vb != null) {
               long где = е.getLongKey();
               if (сдвиг != null) {
                  сдвиг.set(
                     (float)(ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackX(где)) - камера.x),
                     (float)(ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackY(где)) - камера.y),
                     (float)(ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackZ(где)) - камера.z)
                  );
                  сдвиг.upload();
               }

               vb.bind();
               vb.draw();
            }
         }

         if (сдвиг != null) {
            сдвиг.set(0.0F, 0.0F, 0.0F);
         }

         sh.unbind();
      }
   }

   private static float дымка(Vec3d т, Vec3d камера, Vec3d он, Vec3d середина) {
      double dx = т.x - (он.x - камера.x);
      double dy = т.y - (середина.y - камера.y);
      double dz = т.z - (он.z - камера.z);
      double d = Math.max(Math.sqrt(dx * dx + dz * dz), Math.abs(dy));
      double q = зажать((d - 22.0) / 8.0, 0.0, 1.0);
      return Math.max((float)(q * q * (3.0 - 2.0 * q)), водаДоля(т.length()));
   }

   private static double зажать(double x, double a, double b) {
      return Math.max(a, Math.min(b, x));
   }

   private static void вДымке(Immediate буфер, float доля, float[] фон, Runnable что) {
      if (доля <= 0.001F) {
         что.run();
         буфер.draw();
      } else {
         float былоОт = RenderSystem.getShaderFogStart();
         float былоДо = RenderSystem.getShaderFogEnd();
         float[] былЦвет = (float[])RenderSystem.getShaderFogColor().clone();
         RenderSystem.setShaderFogStart(-1.0F);
         RenderSystem.setShaderFogEnd(0.0F);
         RenderSystem.setShaderFogColor(фон[0], фон[1], фон[2], доля);
         что.run();
         буфер.draw();
         RenderSystem.setShaderFogStart(былоОт);
         RenderSystem.setShaderFogEnd(былоДо);
         RenderSystem.setShaderFogColor(былЦвет[0], былЦвет[1], былЦвет[2], былЦвет[3]);
      }
   }

   private static void вещиИБоря(
      MinecraftClient игра,
      LivingEntity кого,
      Matrix4f проекция,
      Matrix4f вид,
      Vec3d камера,
      Vec3d середина,
      Vec3d он,
      float доля,
      float поворот,
      float наклон,
      float[] фон
   ) {
      Matrix4f былаПроекция = new Matrix4f(RenderSystem.getProjectionMatrix());
      VertexSorter былаСортировка = RenderSystem.getVertexSorting();
      RenderSystem.setProjectionMatrix(проекция, VertexSorter.BY_DISTANCE);
      Matrix4fStack стопка = RenderSystem.getModelViewStack();
      стопка.pushMatrix();
      стопка.set(вид);
      RenderSystem.applyModelViewMatrix();
      DiffuseLighting.disableForLevel();
      Immediate буфер = игра.getBufferBuilders().getEntityVertexConsumers();
      MatrixStack поза = new MatrixStack();
      МирКопия мир = МирКопия.ОН;
      Vec3d к = середина.subtract(камера);
      float ноги = (float)(он.y - камера.y);
      BlockEntityRenderDispatcher рисуетВещи = игра.getBlockEntityRenderDispatcher();
      ObjectIterator рисуетСуществ = СЕТКИ.values().iterator();

      while (рисуетСуществ.hasNext()) {
         КамераБори.Сетка с = (КамераБори.Сетка)рисуетСуществ.next();

         for (BlockEntity вещь : с.вещи()) {
            BlockEntityRenderer<BlockEntity> р = рисуетВещи.get(вещь);
            BlockPos p = вещь.getPos();
            float туман = дымка(p.toCenterPos().subtract(камера), камера, он, середина);
            if (р != null && !(туман >= 0.999F) && !вырезано(p.toCenterPos().subtract(камера), к, ноги)) {
               поза.push();
               поза.translate(p.getX() - камера.x, p.getY() - камера.y, p.getZ() - камера.z);
               вДымке(буфер, туман, фон, () -> {
                  try {
                     р.render(вещь, доля, поза, буфер, свет(мир, p, 9), OverlayTexture.DEFAULT_UV);
                  } catch (RuntimeException var8) {
                  }
               });
               поза.pop();
            }
         }
      }

      EntityRenderDispatcher рисуетСуществx = игра.getEntityRenderDispatcher();
      рисуетСуществx.setRotation(
         new Quaternionf().rotationYXZ((float) Math.PI - поворот * (float) (Math.PI / 180.0), -наклон * (float) (Math.PI / 180.0), 0.0F)
      );
      рисуетСуществx.setRenderShadows(false);

      for (Entity кто : СуществаВОкне.кого()) {
         Vec3d где = кто.getLerpedPos(доля);
         Vec3d серединаКто = где.add(0.0, кто.getHeight() * 0.5, 0.0).subtract(камера);
         float туман = дымка(серединаКто, камера, он, середина);
         BlockPos ногиКто = BlockPos.ofFloored(где.x, где.y + 0.1, где.z);
         if (!(туман >= 0.999F) && !вырезано(серединаКто, к, ноги) && (!мир.есть(ногиКто) || !мир.getBlockState(ногиКто).isOpaqueFullCube(мир, ногиКто))) {
            int светКто = свет(мир, BlockPos.ofFloored(где.x, где.y + кто.getStandingEyeHeight(), где.z), 9);
            вДымке(
               буфер,
               туман,
               фон,
               () -> {
                  try {
                     RenderSystem.runAsFancy(
                        () -> рисуетСуществ.render(
                           кто,
                           где.x - камера.x,
                           где.y - камера.y,
                           где.z - камера.z,
                           MathHelper.lerp(доля, кто.prevYaw, кто.getYaw()),
                           доля,
                           поза,
                           буфер,
                           светКто
                        )
                     );
                  } catch (RuntimeException var9) {
                  }
               }
            );
         }
      }

      int свет = свет(мир, BlockPos.ofFloored(он.x, он.y + кого.getStandingEyeHeight(), он.z), 11);
      RenderSystem.runAsFancy(
         () -> рисуетСуществ.render(
            кого, он.x - камера.x, он.y - камера.y, он.z - камера.z, MathHelper.lerp(доля, кого.prevYaw, кого.getYaw()), доля, поза, буфер, свет
         )
      );
      буфер.draw();
      рисуетСуществx.setRenderShadows(true);
      осадки(игра, мир, камера, доля);
      DiffuseLighting.enableGuiDepthLighting();
      стопка.popMatrix();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.setProjectionMatrix(былаПроекция, былаСортировка);
   }

   private static void осадки(MinecraftClient игра, МирКопия мир, Vec3d камера, float доля) {
      ОкноБориСостояние с = ОкноБориScreen.состояние;
      float сила = с == null ? 0.0F : с.дождь();
      if (!(сила <= 0.0F)) {
         игра.gameRenderer.getLightmapTextureManager().enable();
         int i = MathHelper.floor(камера.x);
         int j = MathHelper.floor(камера.y);
         int k = MathHelper.floor(камера.z);
         int l = 10;
         int m = -1;
         long тики = Util.getMeasuringTimeMs() / 50L;
         float g = (float)тики + доля;
         Tessellator т = Tessellator.getInstance();
         BufferBuilder б = null;
         RenderSystem.disableCull();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.setShader(GameRenderer::getParticleProgram);
         Mutable p = new Mutable();

         for (int n = k - l; n <= k + l; n++) {
            for (int o = i - l; o <= i + l; o++) {
               Biome место = мир.место(o, j, n);
               int q = мир.верх(o, n);
               if (место != null && место.hasPrecipitation() && q != Integer.MIN_VALUE) {
                  int по = (n - k + 16) * 32 + o - i + 16;
                  double d = СТРУЙКА_X[по] * 0.5;
                  double e = СТРУЙКА_Z[по] * 0.5;
                  int r = Math.max(j - l, q);
                  int s = Math.max(j + l, q);
                  int t = Math.max(q, j);
                  if (r != s) {
                     Random случай = Random.create(o * o * 3121 + o * 45238971 ^ n * n * 418711 + n * 13761);
                     p.set(o, r, n);
                     Precipitation что = место.getPrecipitation(p);
                     float x1 = (float)(o - камера.x - d + 0.5);
                     float z1 = (float)(n - камера.z - e + 0.5);
                     float x2 = (float)(o - камера.x + d + 0.5);
                     float z2 = (float)(n - камера.z + e + 0.5);
                     float верх = (float)(s - камера.y);
                     float низ = (float)(r - камера.y);
                     double dx = o + 0.5 - камера.x;
                     double dz = n + 0.5 - камера.z;
                     float даль = (float)Math.sqrt(dx * dx + dz * dz) / l;
                     p.set(o, t, n);
                     int свет = WorldRenderer.getLightmapCoordinates(мир, p);
                     if (что == Precipitation.RAIN) {
                        if (m != 0) {
                           if (m >= 0) {
                              BufferRenderer.drawWithGlobalProgram(б.end());
                           }

                           m = 0;
                           RenderSystem.setShaderTexture(0, ДОЖДЬ);
                           б = т.begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR_LIGHT);
                        }

                        int u = (int)(тики & 131071L);
                        int v = o * o * 3121 + o * 45238971 + n * n * 418711 + n * 13761 & 0xFF;
                        float h = 3.0F + случай.nextFloat();
                        float сдвиг = -(u + v + доля) / 32.0F * h % 32.0F;
                        float а = ((1.0F - даль * даль) * 0.5F + 0.5F) * сила;
                        б.vertex(x1, верх, z1).texture(0.0F, r * 0.25F + сдвиг).color(1.0F, 1.0F, 1.0F, а).light(свет);
                        б.vertex(x2, верх, z2).texture(1.0F, r * 0.25F + сдвиг).color(1.0F, 1.0F, 1.0F, а).light(свет);
                        б.vertex(x2, низ, z2).texture(1.0F, s * 0.25F + сдвиг).color(1.0F, 1.0F, 1.0F, а).light(свет);
                        б.vertex(x1, низ, z1).texture(0.0F, s * 0.25F + сдвиг).color(1.0F, 1.0F, 1.0F, а).light(свет);
                     } else if (что == Precipitation.SNOW) {
                        if (m != 1) {
                           if (m >= 0) {
                              BufferRenderer.drawWithGlobalProgram(б.end());
                           }

                           m = 1;
                           RenderSystem.setShaderTexture(0, СНЕГ);
                           б = т.begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR_LIGHT);
                        }

                        float падает = -((float)(тики & 511L) + доля) / 512.0F;
                        float вбок = (float)(случай.nextDouble() + g * 0.01 * (float)случай.nextGaussian());
                        float вниз = (float)(случай.nextDouble() + g * (float)случай.nextGaussian() * 0.001);
                        float а = ((1.0F - даль * даль) * 0.3F + 0.5F) * сила;
                        int небо = ((свет >> 16 & 65535) * 3 + 240) / 4;
                        int факел = ((свет & 65535) * 3 + 240) / 4;
                        б.vertex(x1, верх, z1).texture(0.0F + вбок, r * 0.25F + падает + вниз).color(1.0F, 1.0F, 1.0F, а).light(факел, небо);
                        б.vertex(x2, верх, z2).texture(1.0F + вбок, r * 0.25F + падает + вниз).color(1.0F, 1.0F, 1.0F, а).light(факел, небо);
                        б.vertex(x2, низ, z2).texture(1.0F + вбок, s * 0.25F + падает + вниз).color(1.0F, 1.0F, 1.0F, а).light(факел, небо);
                        б.vertex(x1, низ, z1).texture(0.0F + вбок, s * 0.25F + падает + вниз).color(1.0F, 1.0F, 1.0F, а).light(факел, небо);
                     }
                  }
               }
            }
         }

         if (m >= 0) {
            BufferRenderer.drawWithGlobalProgram(б.end());
         }

         RenderSystem.enableCull();
         RenderSystem.disableBlend();
         RenderSystem.depthMask(true);
         игра.gameRenderer.getLightmapTextureManager().disable();
      }
   }

   private static int свет(МирКопия мир, BlockPos p, int неТемнее) {
      return LightmapTextureManager.pack(Math.max(мир.getLightLevel(LightType.BLOCK, p), неТемнее), мир.getLightLevel(LightType.SKY, p));
   }

   private static boolean вырезано(Vec3d т, Vec3d к, float ноги) {
      double l2 = к.lengthSquared();
      if (!(l2 < 1.0E-4) && !(т.y <= ноги + 1.05F)) {
         double t = т.dotProduct(к) / l2;
         return t > 0.0 && t < 1.0 - 0.45F / Math.sqrt(l2) && т.distanceTo(к.multiply(t)) < 1.25;
      } else {
         return false;
      }
   }

   private static void вставить(DrawContext g, MinecraftClient игра, int x1, int y1, int x2, int y2) {
      float gs = (float)игра.getWindow().getScaleFactor();
      float ax = x1 / gs;
      float ay = y1 / gs;
      float bx = x2 / gs;
      float by = y2 / gs;
      Matrix4f m = g.getMatrices().peek().getPositionMatrix();
      RenderSystem.disableDepthTest();
      RenderSystem.disableBlend();
      RenderSystem.setShader(GameRenderer::getPositionTexProgram);
      RenderSystem.setShaderTexture(0, картинка.getColorAttachment());
      BufferBuilder б = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
      б.vertex(m, ax, ay, 0.0F).texture(0.0F, 1.0F);
      б.vertex(m, ax, by, 0.0F).texture(0.0F, 0.0F);
      б.vertex(m, bx, by, 0.0F).texture(1.0F, 0.0F);
      б.vertex(m, bx, ay, 0.0F).texture(1.0F, 1.0F);
      BufferRenderer.drawWithGlobalProgram(б.end());
      RenderSystem.enableDepthTest();
   }

   static {
      for (int i = 0; i < 32; i++) {
         for (int j = 0; j < 32; j++) {
            float f = j - 16;
            float g = i - 16;
            float h = MathHelper.sqrt(f * f + g * g);
            СТРУЙКА_X[i << 5 | j] = -g / h;
            СТРУЙКА_Z[i << 5 | j] = f / h;
         }
      }

      СЕТКИ = new Long2ObjectOpenHashMap();
      база = Float.NaN;
      небо = Float.NaN;
      КАМЕРА_ЧАСТИЦ = new КамераБори.КамераЧастиц();
   }

   @Environment(EnvType.CLIENT)
   private static final class КамераЧастиц extends Camera {
      void поставить(Vec3d где, float поворот, float наклон) {
         this.setPos(где);
         this.setRotation(поворот, наклон);
      }
   }

   @Environment(EnvType.CLIENT)
   private record Сетка(VertexBuffer[] слои, List<BlockEntity> вещи) {
   }
}
