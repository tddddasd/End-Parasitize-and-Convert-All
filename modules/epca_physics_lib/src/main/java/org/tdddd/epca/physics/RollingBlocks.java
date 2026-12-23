package org.tdddd.epca.physics;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RollingBlocks {
    private static final Map<ResourceLocation, Behavior> BEHAVIORS = new ConcurrentHashMap<>();
    private static final double DUPLICATE_RADIUS = 3.0;

    private RollingBlocks() {}

    public static void registerBehavior(ResourceLocation id, Behavior behavior) {
        if (BEHAVIORS.putIfAbsent(id, behavior) != null) {
            throw new IllegalStateException("Rolling block behavior already registered: " + id);
        }
    }

    public static void spawn(ServerLevel level, BlockPos origin, BlockState state, ResourceLocation behaviorId) {
        if (!EpcaPhysicsLib.isEnabled() || state.isAir() || !level.isLoaded(origin)
                || !level.getBlockState(origin).isAir()) return;

        Behavior behavior = BEHAVIORS.get(behaviorId);
        if (behavior == null) throw new IllegalArgumentException("Unknown rolling block behavior: " + behaviorId);

        Vec3 center = Vec3.atCenterOf(origin);
        AABB nearby = new AABB(center, center).inflate(DUPLICATE_RADIUS);
        if (!level.getEntitiesOfClass(RollingBlockEntity.class, nearby, body -> body.usesBehavior(behaviorId)
                && body.getBoundingBox().getCenter().distanceToSqr(center) < DUPLICATE_RADIUS * DUPLICATE_RADIUS).isEmpty()) {
            return;
        }

        RollingBlockEntity body = new RollingBlockEntity(EpcaPhysicsLib.ROLLING_BLOCK.get(), level);
        body.setPos(center.x, origin.getY() + 0.01, center.z);
        body.initialize(state, behaviorId, level.getGameTime() + behavior.lifetimeTicks());
        level.addFreshEntity(body);
    }

    static Behavior getBehavior(ResourceLocation id) {
        return id == null ? null : BEHAVIORS.get(id);
    }

    /** Linear speed is measured in blocks per second and angular speed in radians per second. */
    public record Behavior(double speed, double spinRate, int lifetimeTicks, double contactRange,
                           BiFunction<ServerLevel, Vec3, LivingEntity> findTarget,
                           Consumer<LivingEntity> onContact) {
        public Behavior {
            if (!Double.isFinite(speed) || speed <= 0 || !Double.isFinite(spinRate) || spinRate <= 0
                    || lifetimeTicks <= 0 || !Double.isFinite(contactRange) || contactRange < 0) {
                throw new IllegalArgumentException("Invalid rolling block behavior settings");
            }
            Objects.requireNonNull(findTarget);
            Objects.requireNonNull(onContact);
        }
    }
}
