package org.tdddd.epca.impl.utils.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.tdddd.epca.impl.MobStatsConfig;

public final class EntityBreakUtils {

    private EntityBreakUtils() {}

    private static final int LIGHT_BREAK_COOLDOWN = 60;

    public static int tryBreakLightSources(LivingEntity entity, int currentCooldown) {
        if (!MobStatsConfig.canGrief(entity)) {
            return currentCooldown;
        }
        if (currentCooldown > 0) return currentCooldown - 1;

        BlockPos target = LightSourceUtils.findContactLightSource(entity);
        if (target != null) {
            LightSourceUtils.breakBlock(entity, target);
            return LIGHT_BREAK_COOLDOWN;
        }
        return 0;
    }

    public static double getGroundHeightAt(Level level, BlockPos pos, int maxSearchUp) {
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos(pos.getX(), pos.getY(), pos.getZ());
        int startY = Math.min(pos.getY() + maxSearchUp, level.getMaxBuildHeight());
        mutable.setY(startY);
        while (mutable.getY() > level.getMinBuildHeight()) {
            BlockState state = level.getBlockState(mutable);
            if (state.isSolid()) {
                return mutable.getY() + 1;
            }
            mutable.setY(mutable.getY() - 1);
        }
        return level.getMinBuildHeight();
    }

    public static boolean hasSolidGround(Level level, BlockPos pos, int maxDown) {
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos(pos.getX(), pos.getY(), pos.getZ());
        for (int i = 0; i <= maxDown; i++) {
            mutable.setY(pos.getY() - i);
            if (level.getBlockState(mutable).isFaceSturdy(level, mutable, Direction.UP)) {
                return true;
            }
        }
        return false;
    }
}
