package org.tdddd.epca.physics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.EntityRenderersEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.tdddd.epca.physics.EpcaPhysicsLib;
import org.tdddd.epca.physics.RollingBlockEntity;

@Mod.EventBusSubscriber(modid = EpcaPhysicsLib.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RollingBlockRenderer extends EntityRenderer<RollingBlockEntity> {
    private final BlockRenderDispatcher blocks;

    private RollingBlockRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
        shadowRadius = 0.45F;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EpcaPhysicsLib.ROLLING_BLOCK.get(), RollingBlockRenderer::new);
    }

    @Override
    public void render(RollingBlockEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        if (!EpcaPhysicsLib.isEnabled() || entity.getBlockState().isAir()) return;

        Quaternionf rotation = entity.getRenderRotation(partialTick);
        Matrix3f axes = new Matrix3f().rotation(rotation);
        float height = entity.onGround()
                ? (Math.abs(axes.m01()) + Math.abs(axes.m11()) + Math.abs(axes.m21())) * 0.5F
                : 0.5F;
        pose.pushPose();
        pose.translate(0.0F, height, 0.0F);
        pose.mulPose(rotation);
        pose.translate(-0.5F, -0.5F, -0.5F);
        blocks.renderSingleBlock(entity.getBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(RollingBlockEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
