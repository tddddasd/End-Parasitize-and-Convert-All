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
    private void epca$updateSkyRupture(net.minecraft.client.DeltaTracker delta, boolean renderLevel,
                                       CallbackInfo ci) {
        SkyRuptureEffect.update(delta.getGameTimeDeltaPartialTick(false));
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void epca$beginWorld(net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        WorldShaderPass.begin();
    }

    @Inject(method = "renderLevel",
            at = @At(value = "FIELD",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;renderHand:Z",
                    ordinal = 0))
    private void epca$replayItemLayersBeforeHand(net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {

        SkyRuptureRenderer.renderDeferred();

        WorldShaderPass.finish();
        ItemLayerLateRenderQueue.renderNonFirstPerson();
    }

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void epca$replayItemLayersAfterLevel(net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        ItemLayerLateRenderQueue.renderAll();
    }
}
