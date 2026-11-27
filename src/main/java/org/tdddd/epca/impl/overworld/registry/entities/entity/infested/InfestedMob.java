package org.tdddd.epca.impl.overworld.registry.entities.entity.infested;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.tdddd.epca.impl.events.ParasiteEvents;
import org.tdddd.epca.impl.overworld.registry.ModBlocks;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import org.tdddd.epca.impl.utils.entity.EntityMovementUtils;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class InfestedMob extends PathfinderMob implements GeoEntity, Enemy {
    private final AnimatableInstanceCache factory = GeckoLibUtil.createInstanceCache(this);
    private final EntityMovementUtils.FloatingState floatingState = new EntityMovementUtils.FloatingState();

    protected InfestedMob(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return factory;
    }

    public boolean isFakingDeath() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isFakingDeath() && super.isPickable();
    }

    @Override
    public boolean isAttackable() {
        return !isFakingDeath() && super.isAttackable();
    }

    @Override
    public boolean isPushable() {
        return !isFakingDeath();
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (usesSimpleWaterTravel() && this.isEffectiveAi() && this.isInWater()) {
            applyWaterTravel(travelVector);
        } else {
            super.travel(travelVector);
        }
    }

    protected boolean usesSimpleWaterTravel() {
        return true;
    }

    public void epcaJumpFromGround() {
        super.jumpFromGround();
    }

    protected final double getGroundHeightAt(BlockPos pos) {
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos(pos.getX(), pos.getY(), pos.getZ());
        int startY = Math.min((int) this.getY() + 5, level().getMaxBuildHeight());
        mutable.setY(startY);
        while (mutable.getY() > level().getMinBuildHeight()) {
            BlockState state = level().getBlockState(mutable);
            if (state.isSolid()) {
                return mutable.getY() + 1;
            }
            mutable.setY(mutable.getY() - 1);
        }
        return level().getMinBuildHeight();
    }

    protected final void triggerDismemberment() {
        try {
            Class.forName("me.ichun.mods.mobdismemberment.common.MobDismemberment")
                    .getMethod("trigger", LivingEntity.class)
                    .invoke(null, this);
        } catch (Throwable ignored) {
        }
    }

    protected static void spawnRemainsBlocksAt(ServerLevel level, BlockPos deathPos, RandomSource rand) {
        if (level.isClientSide || deathPos == null) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        placeRemainsBlock(level, deathPos, pos, rand, ModBlocks.INFESTED_REMAINS_LARGE.get().defaultBlockState(), 1);

        int mediumCount = rand.nextInt(3) + 2;
        placeRemainsBlock(level, deathPos, pos, rand, ModBlocks.INFESTED_REMAINS_MEDIUM.get().defaultBlockState(), mediumCount);

        int smallCount = rand.nextInt(3) + 2;
        placeRemainsBlock(level, deathPos, pos, rand, ModBlocks.INFESTED_REMAINS_SMALL.get().defaultBlockState(), smallCount);
    }

    protected static void placeRemainsBlock(Level level, BlockPos deathPos, BlockPos.MutableBlockPos pos,
                                            RandomSource rand, BlockState state, int count) {
        for (int i = 0; i < count; i++) {
            double offsetX = (rand.nextDouble() - 0.5) * 5;
            double offsetZ = (rand.nextDouble() - 0.5) * 5;
            int offsetY = -rand.nextInt(3);

            pos.set(deathPos.getX() + offsetX, deathPos.getY() + 1 + offsetY, deathPos.getZ() + offsetZ);
            if (level.isEmptyBlock(pos)) {
                BlockPos below = pos.below();
                BlockState belowState = level.getBlockState(below);
                if (belowState.isFaceSturdy(level, below, Direction.UP)) {
                    level.setBlock(pos, state, 3);
                }
            }
        }
    }

    protected static void spawnBuglins(ServerLevel level, BlockPos pos, RandomSource random) {
        spawnBuglins(level, pos, random, ModEntities.CURBUG.get());
    }

    protected static void spawnBuglins(ServerLevel level, BlockPos pos, RandomSource random, EntityType<?> type) {
        for (int i = 0; i < 3; i++) {
            Entity buglin = type.create(level);
            if (buglin == null) continue;

            double offsetX = random.nextDouble() - 0.5;
            double offsetY = random.nextDouble() * 0.5;
            double offsetZ = random.nextDouble() - 0.5;

            buglin.setPos(pos.getX() + 0.5 + offsetX, pos.getY() + offsetY, pos.getZ() + 0.5 + offsetZ);
            if (buglin instanceof LivingEntity living) {
                living.setDeltaMovement(
                        (random.nextDouble() - 0.5) * 0.1,
                        random.nextDouble() * 0.1,
                        (random.nextDouble() - 0.5) * 0.1
                );
            }
            level.addFreshEntity(buglin);
        }
    }

    protected final boolean isCommonHurtCancelled(DamageSource source) {
        if (source.getEntity() instanceof LivingEntity attacker && shouldIgnoreDamageFrom(attacker)) {
            return true;
        }
        return isFakingDeath() || isInvulnerable();
    }

    protected final void notifyAttackedBy(DamageSource source) {
        if (!this.level().isClientSide && source.getEntity() instanceof LivingEntity attacker) {
            notifyAttacked(attacker);
        }
    }

    protected final boolean shouldCancelCommonHurt(DamageSource source) {
        if (isCommonHurtCancelled(source)) {
            return true;
        }
        notifyAttackedBy(source);
        return false;
    }

    protected final void registerParasiteKill(LivingEntity killedEntity) {
        if (!this.level().isClientSide) {
            ParasiteEvents.onKillEntity(this, killedEntity);
        }
    }

    protected final void applyKillRegeneration() {
        if (!this.level().isClientSide) {
            this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false, true));
        }
    }

    protected final void applyCommonKillReward(LivingEntity killedEntity) {
        registerParasiteKill(killedEntity);
        applyKillRegeneration();
    }

    @Override
    public final boolean startRiding(Entity vehicle, boolean force) {
        if (vehicle instanceof Boat || vehicle instanceof Minecart) {
            return false;
        }
        return super.startRiding(vehicle, force);
    }

    @Override
    protected final boolean canRide(Entity entity) {
        if (entity instanceof Boat || entity instanceof Minecart) {
            return false;
        }
        return super.canRide(entity);
    }

    protected final GroundPathNavigation createGroundNavigation(Level level) {
        return new GroundPathNavigation(this, level);
    }

    protected final boolean shouldIgnoreDamageFrom(LivingEntity attacker) {
        return ParasiteEvents.shouldIgnoreDamageFrom(this, attacker);
    }

    protected final void notifyAttacked(LivingEntity attacker) {
        ParasiteEvents.onAttacked(this, attacker);
    }

    protected final void updateSharedWaterFloating() {
        EntityMovementUtils.updateWaterFloating(this, floatingState);
    }

    protected final void applyWaterTravel(Vec3 travelVector) {
        EntityMovementUtils.applyWaterTravel(this, travelVector);
    }
}
