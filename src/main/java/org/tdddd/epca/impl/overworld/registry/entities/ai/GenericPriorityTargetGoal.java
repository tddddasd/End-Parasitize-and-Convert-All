package org.tdddd.epca.impl.overworld.registry.entities.ai;

import net.minecraft.server.level.ServerLevel;
import org.tdddd.epca.impl.MobStatsConfig;
import org.tdddd.epca.impl.events.ParasiteEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

public class GenericPriorityTargetGoal extends Goal {
    private final Mob mob;
    private final double targetSearchRange;
    private final TargetingConditions targetConditions;
    @Nullable
    private LivingEntity target;

    public GenericPriorityTargetGoal(Mob mob, double range) {
        double configuredRange = MobStatsConfig.getAttributeValue(mob, "follow_range", range);
        this.mob = mob;
        this.targetSearchRange = configuredRange;
        this.targetConditions = TargetingConditions.forCombat().range(configuredRange);
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        LivingEntity forcedTarget = getForcedTarget();
        if (forcedTarget != null && forcedTarget.isAlive() && canTarget(forcedTarget)) {
            this.target = forcedTarget;
            return true;
        }
        this.target = getNearestValidTarget();
        return this.target != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.target == null || !this.target.isAlive()) return false;
        if (getForcedTarget() != null && getForcedTarget() == this.target) {
            return mob.distanceToSqr(this.target) <= (targetSearchRange * targetSearchRange) + 4;
        }
        return mob.distanceToSqr(this.target) <= (targetSearchRange * targetSearchRange)
                && canTarget(this.target);
    }

    @Override
    public void start() {
        mob.setTarget(this.target);
    }

    @Override
    public void stop() {
        this.target = null;
    }

    @Nullable
    private LivingEntity getForcedTarget() {
        if (!(mob.level() instanceof ServerLevel serverLevel)) return null;
        String uuidStr = mob.getPersistentData().getString("forcedTargetUuid");
        if (uuidStr.isEmpty()) return null;
        try {
            UUID uuid = UUID.fromString(uuidStr);
            var entity = serverLevel.getEntity(uuid);
            if (entity instanceof LivingEntity le && le.isAlive() && !isFriendly(le)) {
                return le;
            }
        } catch (IllegalArgumentException ignored) {}
        mob.getPersistentData().remove("forcedTargetUuid");
        return null;
    }

    private boolean canTarget(LivingEntity target) {
        return target != null
                && !isFriendly(target)
                && !(target instanceof Creeper)
                && target.isAlive()
                && mob.hasLineOfSight(target)
                && !(target instanceof Player && (((Player) target).isCreative() || ((Player) target).isSpectator()))
                && !(target instanceof ArmorStand);
    }

    private boolean isFriendly(LivingEntity entity) {
        return ParasiteEvents.isParasiteByTagOrInterface(entity);
    }

    @Nullable
    private LivingEntity getNearestValidTarget() {
        AABB searchBox = mob.getBoundingBox().inflate(targetSearchRange);
        List<LivingEntity> candidates = mob.level().getEntitiesOfClass(
                LivingEntity.class, searchBox,
                e -> e != mob && !isFriendly(e) && e.isAlive()
        );
        LivingEntity nearest = null;
        double nearestDistSq = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            if (!canTarget(candidate)) continue;
            double distSq = mob.distanceToSqr(candidate);
            if (distSq < nearestDistSq) {
                nearestDistSq = distSq;
                nearest = candidate;
            }
        }
        return nearest;
    }
}
