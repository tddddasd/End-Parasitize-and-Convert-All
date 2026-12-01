package org.tdddd.epca.impl.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.tdddd.epca.impl.ExperimentalConfig;
import org.tdddd.epca.impl.overworld.registry.entities.entity.misc.BoneArrow;
import org.tdddd.epca.impl.utils.entity.StuckArrowData;

public final class StuckArrowRenderHelper {

    private StuckArrowRenderHelper() {
    }

    public static void render(LivingEntity entity, PoseStack poseStack, MultiBufferSource buffer,
                              int packedLight, float partialTick, EntityRenderDispatcher dispatcher) {
        if (!(entity instanceof Player) && !ExperimentalConfig.SHOW_STUCK_ARROWS_ON_MOBS.get()) {
            return;
        }
        if (!StuckArrowData.canStick(entity)) {
            return;
        }

        int count = Math.min(StuckArrowData.get(entity), StuckArrowData.MAX_STUCK_ARROWS);
        if (count <= 0) {
            return;
        }

        RandomSource random = RandomSource.create(entity.getId() * 31L + 17L);
        float width = entity.getBbWidth();
        float height = entity.getBbHeight();
        double centerY = height * 0.55D;
        BoneArrow arrow = new BoneArrow(entity.level(), 0.0D, 0.0D, 0.0D);

        for (int i = 0; i < count; i++) {
            double xOffset = (random.nextFloat() * 2.0F - 1.0F) * width * 0.32D;
            double zOffset = (random.nextFloat() * 2.0F - 1.0F) * width * 0.32D;
            double yOffset = height * (0.5D + random.nextFloat() * 0.4D);

            Vec3 inward = new Vec3(-xOffset, centerY - yOffset, -zOffset);
            if (inward.lengthSqr() < 1.0E-6D) {
                inward = new Vec3(0.0D, -1.0D, 0.0D);
            } else {
                inward = inward.normalize();
            }

            float yaw = (float) (Mth.atan2(inward.x, inward.z) * (180.0D / Math.PI));
            float pitch = (float) (Mth.atan2(inward.y, Math.sqrt(inward.x * inward.x + inward.z * inward.z))
                    * (180.0D / Math.PI));

            poseStack.pushPose();
            poseStack.translate(xOffset, yOffset, zOffset);

            arrow.setYRot(yaw);
            arrow.setXRot(pitch);
            arrow.yRotO = yaw;
            arrow.xRotO = pitch;
            arrow.setDeltaMovement(inward);

            dispatcher.render(arrow, 0.0D, 0.0D, 0.0D, 0.0F, partialTick,
                    poseStack, buffer, packedLight);
            poseStack.popPose();
        }
    }
}
