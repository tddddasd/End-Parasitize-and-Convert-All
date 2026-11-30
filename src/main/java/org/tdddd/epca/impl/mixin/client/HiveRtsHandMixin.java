package org.tdddd.epca.impl.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.tdddd.epca.impl.client.rts.HiveRtsClientState;

/**
 * RTS 模式下不画第一人称手/物品。
 *
 * <p>相机已经脱离本体飞到高空，但原版仍然会把“手”贴在相机前面渲染，
 * 结果画面正中间永远飘着一只手臂。这里在 {@code renderHandsWithItems} 的 HEAD 直接取消。
 * 退出 RTS 后恢复原样（只是少了一次渲染调用，没有状态残留）。</p>
 */
@Mixin(value = ItemInHandRenderer.class, priority = 1100)
public abstract class HiveRtsHandMixin {

    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void epca$skipHandsInRts(float partialTick, PoseStack poseStack, MultiBufferSource.BufferSource buffers,
                                     LocalPlayer player, int packedLight, CallbackInfo ci) {
        if (HiveRtsClientState.isActive()) {
            ci.cancel();
        }
    }
}
