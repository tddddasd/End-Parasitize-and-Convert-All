package org.tdddd.epca.impl.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.tdddd.epca.impl.client.rts.HiveRtsClientState;

/**
 * RTS 模式的相机覆盖：在 {@code Camera#setup} 的<b>末尾</b>把位置与朝向改写成 RTS 环绕相机。
 *
 * <p>为什么打在 TAIL 而不是 HEAD：{@code setup} 里会先按原版逻辑算好本体视角（含第三人称的
 * {@code getMaxZoom} 碰撞收缩、{@code eyeHeight} 插值等），TAIL 时这些字段已经写入完毕，
 * 我们只需要再覆盖一次位置/朝向；反过来做到 HEAD 就得自己重写全部字段，容易漏。
 * 退出 RTS 后本注入直接返回，原版相机逐字节恢复原状，不需要任何“还原”代码。</p>
 *
 * <p>{@link #setRotation}/{@link #setPosition} 是 {@code Camera} 的 protected 方法，
 * mixin 的 {@code @Shadow} 可以直接调用（类被合并进 Camera，访问权限天然合法），
 * 也省的为私有字段写 access transformer。{@code setRotation} 会顺带算好
 * {@code forwards/up/left} 与 {@code rotation} 四元数，所以渲染、雾、射线全部自动一致。</p>
 */
@Mixin(value = Camera.class, priority = 1100)
public abstract class HiveRtsCameraMixin {

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Inject(method = "setup", at = @At("TAIL"))
    private void epca$applyRtsCamera(BlockGetter level, Entity entity, boolean detached,
                                     boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        if (!HiveRtsClientState.isActive()) {
            return;
        }
        Vec3 position = HiveRtsClientState.cameraPosition();
        this.setRotation(HiveRtsClientState.yaw(), HiveRtsClientState.pitch());
        this.setPosition(position);
    }
}
