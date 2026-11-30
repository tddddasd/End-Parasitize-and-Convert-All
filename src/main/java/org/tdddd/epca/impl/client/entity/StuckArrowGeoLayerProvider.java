package org.tdddd.epca.impl.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public class StuckArrowGeoLayerProvider implements IGeoLayerProvider {

    private final EntityRenderDispatcher dispatcher;

    public StuckArrowGeoLayerProvider(EntityRenderDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public void renderAdditionalLayer(EpcaGeoRenderer renderer, LivingEntity entity,
                                      BakedGeoModel bakedModel, RenderType renderType,
                                      MultiBufferSource bufferSource, VertexConsumer buffer,
                                      PoseStack poseStack, float partialTick,
                                      int packedLight, int packedOverlay) {
        StuckArrowRenderHelper.render(entity, poseStack, bufferSource, packedLight, partialTick, dispatcher);
    }
}
