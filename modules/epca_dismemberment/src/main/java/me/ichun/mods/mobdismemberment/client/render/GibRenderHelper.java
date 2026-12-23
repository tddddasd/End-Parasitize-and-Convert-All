package me.ichun.mods.mobdismemberment.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

public final class GibRenderHelper {
   public static final GeoRenderer GEO_RENDERER = new GibRenderHelper.Dummy();
   private static final Map<ResourceLocation, RenderType> RENDER_TYPES = new HashMap<>();

   public static RenderType renderTypeFor(ResourceLocation texture) {
      RenderType type = RENDER_TYPES.get(texture);
      if (type == null) {
         type = RenderType.entityTranslucent(texture);
         RENDER_TYPES.put(texture, type);
      }

      return type;
   }

   private GibRenderHelper() {
   }

   private static final class Dummy implements GeoRenderer {
      public GeoModel getGeoModel() {
         return null;
      }

      public GeoAnimatable getAnimatable() {
         return null;
      }

      public void fireCompileRenderLayersEvent() {
      }

      public boolean firePreRenderEvent(PoseStack poseStack, BakedGeoModel model, MultiBufferSource bufferSource, float partialTick, int packedLight) {
         return true;
      }

      public void firePostRenderEvent(PoseStack poseStack, BakedGeoModel model, MultiBufferSource bufferSource, float partialTick, int packedLight) {
      }

      public void updateAnimatedTextureFrame(GeoAnimatable animatable) {
      }
   }
}
