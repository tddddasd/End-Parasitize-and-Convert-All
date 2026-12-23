package org.tdddd.epca.impl.overworld.registry.entities.entity.poverty;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.tdddd.epca.impl.client.entity.EpcaGeoAnimations;
import org.tdddd.epca.impl.events.ParasiteEvents;
import org.tdddd.epca.impl.overworld.registry.ModEffects;
import org.tdddd.epca.impl.overworld.registry.ModItems;
import org.tdddd.epca.impl.overworld.registry.ModParticles;
import org.tdddd.epca.impl.overworld.registry.ModSoundEvents;
import org.tdddd.epca.impl.overworld.registry.ModTags;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.List;

public abstract class LivingFleshEntity extends PathfinderMob implements GeoEntity, Enemy {
    private final AnimatableInstanceCache factory = GeckoLibUtil.createInstanceCache(this);
    private final int size;
    private final RawAnimation animIdle;
    private final RawAnimation animWalk;
    private final RawAnimation animIdleWater;
    private final RawAnimation animSwim;
    private final RawAnimation animGrowLand;
    private final RawAnimation animGrowWater;
    private boolean hasPlayedGrowAnimation = false;
    private boolean isInWaterAtSpawn = false;

    protected LivingFleshEntity(EntityType<? extends LivingFleshEntity> type, Level level, int size) {
        super(type, level);
        this.size = size;
        this.xpReward = 0;
        this.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT).setBaseValue(size <= 1 ? 0.5F : 1.0F);
        this.moveControl = new WaterMoveControl(this);
        this.navigation = new WaterBoundPathNavigation(this, level);

        this.animIdle = RawAnimation.begin().thenLoop("size" + size + "_idle");
        this.animWalk = RawAnimation.begin().thenLoop("size" + size + "_walk");
        this.animIdleWater = RawAnimation.begin().thenLoop("size" + size + "_idle_water");
        this.animSwim = RawAnimation.begin().thenLoop("size" + size + "_swim");
        if (size > 0) {
            String grow = "size" + (size - 1) + "_grow_to_size" + size;
            this.animGrowLand = RawAnimation.begin().thenPlay(grow);
            this.animGrowWater = RawAnimation.begin().thenPlay(grow + "_water");
        } else {
            this.animGrowLand = null;
            this.animGrowWater = null;
        }
    }

    protected static AttributeSupplier attributes(double maxHealth) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, maxHealth)
                .add(Attributes.MOVEMENT_SPEED, 0.4D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.0D)
                .add(Attributes.ARMOR, 0.0D)
                .add(Attributes.ATTACK_DAMAGE, 0.0D)
                .build();
    }

    public static boolean checkSpawnRules(
            EntityType<?> entityType,
            ServerLevelAccessor level,
            MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random
    ) {
        return level.getMaxLocalRawBrightness(pos) < 8;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.LIVING_FLESH_SPAWN_EGG.get());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(0, new FindGroupGoal(this, 1.2D, 32.0F));
        this.goalSelector.addGoal(1, new AvoidNonParasiteGoal(this, 1.0D, 8.0F));
        this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0D, 10));
    }

    @Override
    public void tick() {
        super.tick();

        if (this.isInWater()) {
            if (!(this.navigation instanceof WaterBoundPathNavigation)) {
                this.navigation = new WaterBoundPathNavigation(this, this.level());
            }

            Vec3 deltaMovement = this.getDeltaMovement();
            if (!this.isNoGravity()) {
                this.setDeltaMovement(deltaMovement.x * 0.9D, deltaMovement.y * 0.9D + 0.005D, deltaMovement.z * 0.9D);
            }

            if (this.getNavigation().isDone()) {
                this.setDeltaMovement(this.getDeltaMovement().add(
                        (this.random.nextFloat() - 0.5F) * 0.02F,
                        (this.random.nextFloat() - 0.5F) * 0.02F,
                        (this.random.nextFloat() - 0.5F) * 0.02F
                ));
            }
        } else if (!(this.navigation instanceof GroundPathNavigation)) {
            this.navigation = new GroundPathNavigation(this, this.level());
        }
    }

    @Override
    public boolean onClimbable() {
        return this.horizontalCollision;
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Integer.MAX_VALUE, 1, false, false));
        this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Integer.MAX_VALUE, 0, false, false));
        this.isInWaterAtSpawn = this.isInWater();
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide) {
            ServerLevel serverLevel = (ServerLevel) this.level();
            BlockPos deathPos = this.blockPosition();

            int particleCount = 6 + this.random.nextInt(6);
            for (int i = 0; i < particleCount; i++) {
                double x = deathPos.getX() + 0.5 + (this.random.nextDouble() - 0.5) * 2.0;
                double y = deathPos.getY() + 0.5 + this.random.nextDouble();
                double z = deathPos.getZ() + 0.5 + (this.random.nextDouble() - 0.5) * 2.0;
                double dx = (this.random.nextDouble() - 0.5) * 0.5;
                double dy = (this.random.nextDouble() - 0.5) * 0.5;
                double dz = (this.random.nextDouble() - 0.5) * 0.5;
                serverLevel.sendParticles(ModParticles.LIVING_FLESH.get(), x, y, z, 1, dx, dy, dz, 0.1);
            }

            AreaEffectCloud areaEffectCloud = new AreaEffectCloud(this.level(), deathPos.getX(), deathPos.getY(), deathPos.getZ());
            areaEffectCloud.setRadius(3.0F);
            areaEffectCloud.setDuration(100);
            areaEffectCloud.setWaitTime(0);
            areaEffectCloud.setRadiusPerTick(0.0F);
            areaEffectCloud.addEffect(new MobEffectInstance(ModEffects.PARA_CURSE, 1200, 1));
            areaEffectCloud.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
            areaEffectCloud.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
            this.level().addFreshEntity(areaEffectCloud);
        }

        this.remove(RemovalReason.KILLED);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source == this.damageSources().fall()
                || source == this.damageSources().inWall()
                || source == this.damageSources().drown()) {
            return false;
        }
        if (source.getEntity() instanceof LivingEntity attacker
                && ParasiteEvents.shouldIgnoreDamageFrom(this, attacker)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<LivingFleshEntity>(
                this, "controller", EpcaGeoAnimations.GEO_TRANSITION_TICKS, this::predicate));
    }

    private PlayState predicate(AnimationState<LivingFleshEntity> event) {
        AnimationController<LivingFleshEntity> controller = event.getController();
        LivingFleshEntity entity = event.getAnimatable();

        if (entity.size > 0 && !entity.hasPlayedGrowAnimation) {
            entity.hasPlayedGrowAnimation = true;
            controller.setAnimation(entity.isInWaterAtSpawn ? entity.animGrowWater : entity.animGrowLand);
            return PlayState.CONTINUE;
        }

        boolean inWater = entity.isInWater();
        boolean isMoving = event.isMoving();
        if (inWater) {
            controller.setAnimation(isMoving ? entity.animSwim : entity.animIdleWater);
        } else {
            controller.setAnimation(isMoving ? entity.animWalk : entity.animIdle);
        }
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.factory;
    }

    @Override
    public int getAirSupply() {
        return this.getMaxAirSupply();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.INCOMPLETE_FORM_HUNT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.INCOMPLETE_FORM_HUNT.get();
    }

    private static final class FindGroupGoal extends Goal {
        private final LivingFleshEntity entity;
        private final double speedModifier;
        private final float searchRange;
        private LivingEntity target;
        private int cooldown;

        private FindGroupGoal(LivingFleshEntity entity, double speedModifier, float searchRange) {
            this.entity = entity;
            this.speedModifier = speedModifier;
            this.searchRange = searchRange;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.cooldown > 0) {
                this.cooldown--;
                return false;
            }
            this.cooldown = 100;
            this.target = findNearbyLivingFlesh();
            if (this.target == null) {
                this.target = findNearbyAssimilation();
            }
            return this.target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.target != null
                    && this.target.isAlive()
                    && this.entity.distanceToSqr(this.target) < (double) (this.searchRange * this.searchRange);
        }

        @Override
        public void start() {
            this.entity.getNavigation().moveTo(this.target, this.speedModifier);
        }

        @Override
        public void stop() {
            this.target = null;
            this.entity.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.target != null) {
                this.entity.getNavigation().moveTo(this.target, this.speedModifier);
                this.entity.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
            }
        }

        private LivingEntity findNearbyLivingFlesh() {
            List<LivingFleshEntity> nearby = this.entity.level().getEntitiesOfClass(
                    LivingFleshEntity.class,
                    this.entity.getBoundingBox().inflate(this.searchRange)
            );
            for (LivingFleshEntity flesh : nearby) {
                if (flesh != this.entity
                        && flesh.getType() == this.entity.getType()
                        && flesh.isAlive()
                        && this.entity.hasLineOfSight(flesh)) {
                    return flesh;
                }
            }
            return null;
        }

        private LivingEntity findNearbyAssimilation() {
            List<LivingEntity> nearby = this.entity.level().getEntitiesOfClass(
                    LivingEntity.class,
                    this.entity.getBoundingBox().inflate(this.searchRange)
            );
            for (LivingEntity entity : nearby) {
                if (entity != this.entity
                        && entity.isAlive()
                        && (entity.getType().is(ModTags.INFESTED)
                        || entity instanceof LivingFleshEntity
                        || entity instanceof LargeIncompleteForm
                        || this.entity.hasLineOfSight(entity))) {
                    return entity;
                }
            }
            return null;
        }
    }

    private static final class AvoidNonParasiteGoal extends Goal {
        private final LivingFleshEntity entity;
        private final double walkSpeedModifier;
        private final float maxDist;
        private LivingEntity toAvoid;
        private int panicTime;

        private AvoidNonParasiteGoal(LivingFleshEntity entity, double walkSpeedModifier, float maxDist) {
            this.entity = entity;
            this.walkSpeedModifier = walkSpeedModifier;
            this.maxDist = maxDist;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            this.toAvoid = findEntityToAvoid();
            return this.toAvoid != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.toAvoid != null
                    && this.toAvoid.isAlive()
                    && this.entity.distanceToSqr(this.toAvoid) < (double) (this.maxDist * this.maxDist)
                    && this.panicTime > 0;
        }

        @Override
        public void start() {
            this.panicTime = 100 + this.entity.getRandom().nextInt(100);
        }

        @Override
        public void stop() {
            this.toAvoid = null;
            this.panicTime = 0;
        }

        @Override
        public void tick() {
            if (this.toAvoid != null) {
                Vec3 awayVector = this.entity.position().subtract(this.toAvoid.position()).normalize();
                Vec3 targetPos = this.entity.position().add(awayVector.scale(6.0D));
                this.entity.getNavigation().moveTo(targetPos.x, targetPos.y, targetPos.z, this.walkSpeedModifier);
                this.panicTime--;
            }
        }

        private LivingEntity findEntityToAvoid() {
            for (LivingEntity living : this.entity.level().getEntitiesOfClass(
                    LivingEntity.class, this.entity.getBoundingBox().inflate(this.maxDist))) {
                if (living != this.entity
                        && living.isAlive()
                        && !ParasiteEvents.isParasiteByTagOrInterface(living)
                        && this.entity.hasLineOfSight(living)) {
                    return living;
                }
            }
            return null;
        }
    }

    private static final class WaterMoveControl extends MoveControl {
        private final LivingFleshEntity entity;

        private WaterMoveControl(LivingFleshEntity entity) {
            super(entity);
            this.entity = entity;
        }

        @Override
        public void tick() {
            if (this.operation == MoveControl.Operation.MOVE_TO && !this.entity.getNavigation().isDone()) {
                Vec3 vec3 = new Vec3(this.wantedX - this.entity.getX(), this.wantedY - this.entity.getY(), this.wantedZ - this.entity.getZ());
                double d0 = vec3.length();

                if (d0 < 0.01) {
                    this.mob.setSpeed(0.0F);
                    return;
                }

                float speed = (float) (this.speedModifier * this.entity.getAttributeValue(Attributes.MOVEMENT_SPEED));
                this.entity.setSpeed(speed);
                vec3 = vec3.normalize();
                this.entity.setDeltaMovement(this.entity.getDeltaMovement().add(vec3.scale(0.05D)));

                if (d0 > 0.05) {
                    Vec3 lookVec = this.entity.getDeltaMovement().normalize();
                    this.entity.setYRot(-((float) Math.atan2(lookVec.x, lookVec.z)) * (180F / (float) Math.PI));
                    this.entity.yBodyRot = this.entity.getYRot();
                }
            } else {
                this.entity.setSpeed(0.0F);
            }
        }
    }
}
