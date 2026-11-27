package org.tdddd.epca.impl.utils.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.tdddd.epca.impl.MobStatsConfig;
import org.tdddd.epca.impl.overworld.registry.effects.debuff.ParaCurseEffect;

import java.util.List;

public final class InfestedUtils {

    private InfestedUtils() { }

    public static int getBreakCooldown() {
        return 25;
    }

    public static boolean isContactBreakableBlock(BlockState state) {
        return LightSourceUtils.isContactBreakableBlock(state);
    }

    public static int tryBreakLightSources(Mob mob, int currentCooldown) {
        if (!MobStatsConfig.canGrief(mob)) {
            return currentCooldown;
        }
        if (currentCooldown > 0) {
            return currentCooldown - 1;
        }

        BlockPos target = LightSourceUtils.findContactBreakable(mob);
        if (target != null) {
            LightSourceUtils.breakBlock(mob, target);
            return getBreakCooldown();
        }

        return 0;
    }

    public static int tryApplyParaCurseEffect(Mob mob, int currentCooldown) {
        if (currentCooldown > 0) {
            return currentCooldown - 1;
        }

        Vec3 mobPos = mob.position();
        AABB effectArea = new AABB(
                mobPos.x - 3, mobPos.y - 3, mobPos.z - 3,
                mobPos.x + 3, mobPos.y + 3, mobPos.z + 3
        );

        List<LivingEntity> nearbyEntities = mob.level().getEntitiesOfClass(
                LivingEntity.class,
                effectArea,
                entity -> entity != mob
        );

        for (LivingEntity entity : nearbyEntities) {
            ParaCurseEffect.applyParaCurseEffect(entity, 3600, 0);
        }

        return 100;
    }
}
