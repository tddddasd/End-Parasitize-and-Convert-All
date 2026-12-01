package org.tdddd.epca.impl.utils.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.tdddd.epca.impl.MobStatsConfig;

public final class LightSourceUtils {

    private LightSourceUtils() {}

    public static final int SIGHT_RANGE = 16;
    private static final double CONTACT_PADDING = 0.35D;
    private static final double SIGHT_STEP = 0.5D;
    private static final float[] YAW_OFFSETS = {0.0F, 20.0F, -20.0F, 40.0F, -40.0F};
    private static final float[] PITCH_OFFSETS = {0.0F, 15.0F, -15.0F};

    public static boolean isBrightLightSource(Level level, BlockPos pos) {
        return isBrightLightSource(level, pos, level.getBlockState(pos));
    }

    public static boolean isBrightLightSource(Level level, BlockPos pos, BlockState state) {
        if (level.getBrightness(LightLayer.BLOCK, pos) <= 7) {
            return false;
        }

        Block block = state.getBlock();
        return MobStatsConfig.isBreakableBlock(state)
                && (block instanceof TorchBlock || block == Blocks.LANTERN || block == Blocks.SOUL_LANTERN
                || block == Blocks.SEA_LANTERN || block == Blocks.GLOWSTONE
                || block == Blocks.SHROOMLIGHT || block == Blocks.JACK_O_LANTERN);
    }

    public static boolean isContactBreakableBlock(BlockState state) {
        return MobStatsConfig.isBreakableBlock(state);
    }

    public static BlockPos findContactLightSource(LivingEntity entity) {
        return findContact(entity, false);
    }

    public static BlockPos findContactBreakable(LivingEntity entity) {
        return findContact(entity, true);
    }

    private static BlockPos findContact(LivingEntity entity, boolean includeContactBreakableBlocks) {
        Level level = entity.level();
        AABB box = entity.getBoundingBox().inflate(CONTACT_PADDING);

        return BlockPos.betweenClosedStream(box)
                .filter(level::isLoaded)
                .filter(pos -> {
                    BlockState state = level.getBlockState(pos);
                    return isBrightLightSource(level, pos, state)
                            || (includeContactBreakableBlocks && isContactBreakableBlock(state));
                })
                .map(BlockPos::immutable)
                .findFirst()
                .orElse(null);
    }

    public static BlockPos findVisibleLightSource(LivingEntity entity) {
        Level level = entity.level();
        Vec3 start = entity.getEyePosition();
        Vec3 look = entity.getViewVector(1.0F).normalize();
        int steps = (int) Math.ceil(SIGHT_RANGE / SIGHT_STEP);

        for (float yaw : YAW_OFFSETS) {
            for (float pitch : PITCH_OFFSETS) {
                Vec3 direction = look.yRot(yaw).xRot(pitch).normalize();

                for (int step = 1; step <= steps; step++) {
                    BlockPos pos = BlockPos.containing(start.add(direction.scale(step * SIGHT_STEP)));
                    BlockState state = level.getBlockState(pos);

                    if (isBrightLightSource(level, pos, state)) {
                        return pos.immutable();
                    }
                    if (state.isSuffocating(level, pos)) {
                        break;
                    }
                }
            }
        }

        return null;
    }

    public static BlockPos findStandPosition(LivingEntity entity, BlockPos lightPos) {
        BlockPos best = findBestStandPosition(entity, lightPos, true);
        return best != null ? best : findBestStandPosition(entity, lightPos, false);
    }

    private static BlockPos findBestStandPosition(LivingEntity entity, BlockPos lightPos, boolean requireGround) {
        Level level = entity.level();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;

        for (BlockPos candidate : candidates(lightPos)) {
            double distance = candidate.distToCenterSqr(entity.getX(), entity.getY(), entity.getZ());
            if (distance < bestDistance && canStand(level, candidate, requireGround)) {
                best = candidate;
                bestDistance = distance;
            }
        }

        return best;
    }

    private static BlockPos[] candidates(BlockPos lightPos) {
        BlockPos[] result = new BlockPos[6];
        int index = 0;

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            result[index++] = lightPos.relative(direction);
        }
        result[index++] = lightPos.below();
        result[index] = lightPos.above();
        return result;
    }

    private static boolean canStand(Level level, BlockPos pos, boolean requireGround) {
        if (!level.getBlockState(pos).isAir()) {
            return false;
        }
        return !requireGround || EntityBreakUtils.hasSolidGround(level, pos, 2);
    }

    public static void breakBlock(LivingEntity entity, BlockPos pos) {
        entity.level().destroyBlock(pos, true, entity);
    }
}
