package org.tdddd.epca.impl.mixin.client;

import org.tdddd.epca.impl.client.render.compat.WorldShaderPass;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.tdddd.epca.impl.client.render.compat.ItemLayerLateRenderQueue;
import org.tdddd.epca.impl.client.render.sky.SkyRuptureRenderer;
import org.tdddd.epca.impl.client.render.sky.SkyRuptureEffect;

@Mixin(value = GameRenderer.class, priority = 500)
public abstract class GameRendererShaderLayerMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void epca$updateSkyRupture(float partialTick, long nanoTime, boolean renderLevel,
                                       CallbackInfo ci) {
        SkyRuptureEffect.update(partialTick);
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void epca$beginWorld(float partialTick, long finishTimeNano,
                                                 PoseStack poseStack, CallbackInfo ci) {
        WorldShaderPass.begin();
    }

    @Inject(method = "renderLevel",
            at = @At(value = "FIELD",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;renderHand:Z",
                    ordinal = 0))
    private void epca$replayItemLayersBeforeHand(float partialTick, long finishTimeNano,
                                                 PoseStack poseStack, CallbackInfo ci) {

        SkyRuptureRenderer.renderDeferred();

        WorldShaderPass.finish();
        ItemLayerLateRenderQueue.renderNonFirstPerson();
    }

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void epca$replayItemLayersAfterLevel(float partialTick, long finishTimeNano,
                                                 PoseStack poseStack, CallbackInfo ci) {
        ItemLayerLateRenderQueue.renderAll();
    }
}
