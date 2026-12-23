package me.ichun.mods.mobdismemberment.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import me.ichun.mods.mobdismemberment.common.entity.EntityGib;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

public class RenderGib extends EntityRenderer<EntityGib> {
   private static final ResourceLocation FALLBACK_TEXTURE = ResourceLocation.parse("textures/entity/zombie/zombie.png");
   private static final GeoRenderer GIB_GEO_RENDERER = new RenderGib.GibGeoRenderer();

   public RenderGib(Context context) {
      super(context);
   }

   public ResourceLocation getTextureLocation(EntityGib gib) {
      return gib.texture != null ? gib.texture : FALLBACK_TEXTURE;
   }

   public void render(EntityGib gib, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      float alpha = Mth.clamp(gib.renderAlpha, 0.0F, 1.0F);
      if (!(alpha <= 0.0F)) {
         poseStack.pushPose();
         poseStack.translate(-gib.centerX / 16.0F, -gib.centerY / 16.0F, -gib.centerZ / 16.0F);
         float yaw = gib.getInterpolatedYaw(partialTicks);
         float pitch = gib.getInterpolatedPitch(partialTicks);
         if (gib.geoCubes == null || gib.geoCubes.isEmpty()) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
         }

         poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
         poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
         VertexConsumer consumer = buffer.getBuffer(GibRenderHelper.renderTypeFor(this.getTextureLocation(gib)));
         if (gib.geoCubes != null && !gib.geoCubes.isEmpty()) {
            for (Object cube : gib.geoCubes) {
               if (cube instanceof GeoCube geoCube) {
                  GIB_GEO_RENDERER.renderCube(poseStack, geoCube, consumer, packedLight, OverlayTexture.NO_OVERLAY, net.minecraft.util.FastColor.ARGB32.color((int)(alpha * 255), 255, 255, 255));
               }
            }
         } else if (gib.modelPart instanceof ModelPart part) {
            float ox = part.x;
            float oy = part.y;
            float oz = part.z;
            float xr = part.xRot;
            float yr = part.yRot;
            float zr = part.zRot;
            part.x = 0.0F;
            part.y = 0.0F;
            part.z = 0.0F;
            part.xRot = 0.0F;
            part.yRot = 0.0F;
            part.zRot = 0.0F;
            part.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, net.minecraft.util.FastColor.ARGB32.color((int)(alpha * 255), 255, 255, 255));
            part.x = ox;
            part.y = oy;
            part.z = oz;
            part.xRot = xr;
            part.yRot = yr;
            part.zRot = zr;
         }

         poseStack.popPose();
         super.render(gib, entityYaw, partialTicks, poseStack, buffer, packedLight);
      }
   }

   private static final class GibGeoRenderer implements GeoRenderer {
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
