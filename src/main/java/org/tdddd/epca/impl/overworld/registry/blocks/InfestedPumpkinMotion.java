package org.tdddd.epca.impl.overworld.registry.blocks;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.tdddd.epca.impl.compat.vs.InfestedPumpkinShip;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.events.ParasiteEvents;
import org.tdddd.epca.impl.overworld.registry.ModEffects;
import org.tdddd.epca.physics.EpcaPhysicsLib;
import org.tdddd.epca.physics.RollingBlocks;

public final class InfestedPumpkinMotion {
    public static final int LIFETIME_TICKS = 600;
    public static final double CONTACT_RANGE = 1.0;
    public static final double ROLL_SPEED = 2.4;
    public static final double ROLL_SPIN = 7.0;
    private static final double CHASE_RANGE = 16.0;
    private static final ResourceLocation BEHAVIOR_ID = epca.asResource("infested_pumpkin");

    private static final Map<ServerLevel, Map<BlockPos, BlockState>> PENDING = new WeakHashMap<>();
    private static final Set<ServerLevel> PROCESSING_SHIPS = new HashSet<>();

    private InfestedPumpkinMotion() {}

    public static void register() {
        RollingBlocks.registerBehavior(BEHAVIOR_ID, new RollingBlocks.Behavior(
                ROLL_SPEED, ROLL_SPIN, LIFETIME_TICKS, CONTACT_RANGE,
                InfestedPumpkinMotion::findTarget, InfestedPumpkinMotion::attack));
    }

    public static void queue(ServerLevel level, BlockPos pos, BlockState state) {
        if (!PROCESSING_SHIPS.contains(level)) {
            PENDING.computeIfAbsent(level, ignored -> new LinkedHashMap<>()).putIfAbsent(pos.immutable(), state);
        }
    }

    public static void ignoreBreak(ServerLevel level, BlockPos pos) {
        // playerWillDestroy runs before onRemove, so the first entry also carries the player veto.
        queue(level, pos, Blocks.AIR.defaultBlockState());
    }

    public static void tick(ServerLevel level) {
        Map<BlockPos, BlockState> queued = PENDING.remove(level);
        if (EpcaPhysicsLib.isEnabled()) {
            if (queued != null) {
                queued.forEach((pos, state) -> RollingBlocks.spawn(level, pos, state, BEHAVIOR_ID));
            }
        } else {
            // Ship assembly and deletion remove blocks without starting a new rolling pumpkin.
            PROCESSING_SHIPS.add(level);
            try {
                InfestedPumpkinShip.tick(level, queued == null ? Set.of() : queued.entrySet());
            } finally {
                PROCESSING_SHIPS.remove(level);
            }
        }
    }

    public static void unload(ServerLevel level) {
        PENDING.remove(level);
        if (!EpcaPhysicsLib.isEnabled()) InfestedPumpkinShip.unload(level);
    }

    public static LivingEntity findTarget(ServerLevel level, Vec3 center) {
        LivingEntity nearest = null;
        double best = CHASE_RANGE * CHASE_RANGE;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(CHASE_RANGE))) {
            if (!entity.isAlive() || entity.isSpectator() || entity instanceof Player player && player.isCreative()
                    || ParasiteEvents.isParasiteByTagOrInterface(entity)) continue;
            double distance = entity.distanceToSqr(center);
            if (distance < best) {
                nearest = entity;
                best = distance;
            }
        }
        return nearest;
    }

    public static void attack(LivingEntity target) {
        target.hurt(target.damageSources().magic(), 4.0F);
        target.addEffect(new MobEffectInstance(ModEffects.PARA_CURSE.get(), 600, 0, false, false, true));
        target.addEffect(new MobEffectInstance(ModEffects.FEAR.get(), 300, 0, false, false, true));
    }
}
