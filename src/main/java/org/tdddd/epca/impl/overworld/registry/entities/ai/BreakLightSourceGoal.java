package org.tdddd.epca.impl.overworld.registry.entities.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import org.tdddd.epca.impl.MobStatsConfig;
import org.tdddd.epca.impl.utils.entity.LightSourceUtils;

import java.util.EnumSet;

public class BreakLightSourceGoal extends Goal {
    private static final int RESCAN_DELAY_TICKS = 60;
    private static final double SPEED = 1.0D;
    private final Mob mob;
    private BlockPos lightPos;
    private BlockPos standPos;
    private int rescanCooldown;

    public BreakLightSourceGoal(Mob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!MobStatsConfig.canGrief(mob)) {
            return false;
        }
        if (rescanCooldown > 0) {
            rescanCooldown--;
            return false;
        }

        if (mob.getTarget() != null || !mob.isAlive() || mob.isRemoved()) {
            return false;
        }
        if (LightSourceUtils.findContactLightSource(mob) != null) {
            return false;
        }

        lightPos = LightSourceUtils.findVisibleLightSource(mob);
        if (lightPos == null) {
            rescanCooldown = RESCAN_DELAY_TICKS;
            return false;
        }

        standPos = LightSourceUtils.findStandPosition(mob, lightPos);
        if (standPos == null) {
            lightPos = null;
            rescanCooldown = RESCAN_DELAY_TICKS;
            return false;
        }

        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!MobStatsConfig.canGrief(mob)) {
            return false;
        }
        if (mob.getTarget() != null || !mob.isAlive() || mob.isRemoved()) {
            return false;
        }
        if (lightPos == null || standPos == null) {
            return false;
        }
        if (LightSourceUtils.findContactLightSource(mob) != null) {
            return false;
        }
        return LightSourceUtils.isBrightLightSource(mob.level(), lightPos);
    }

    @Override
    public void start() {
        moveToStandPosition();
    }

    @Override
    public void tick() {
        if (standPos == null) {
            return;
        }

        double x = standPos.getX() + 0.5D;
        double y = standPos.getY() + 0.5D;
        double z = standPos.getZ() + 0.5D;
        Path path = mob.getNavigation().getPath();

        if (path == null || path.isDone()) {
            if (mob.distanceToSqr(x, y, z) > 1.0D) {
                mob.getNavigation().moveTo(x, y, z, SPEED);
            }
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        lightPos = null;
        standPos = null;
        rescanCooldown = RESCAN_DELAY_TICKS;
    }

    private void moveToStandPosition() {
        if (standPos == null) {
            return;
        }
        mob.getNavigation().moveTo(
                standPos.getX() + 0.5D,
                standPos.getY() + 0.5D,
                standPos.getZ() + 0.5D,
                SPEED
        );
    }
}
