package org.tdddd.epca.impl.overworld.registry.entities.entity.onesent;


import net.minecraft.core.BlockPos;
import org.tdddd.epca.impl.events.ParasiteEvents;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;
import org.tdddd.epca.impl.client.entity.EpcaGeoAnimations;
import org.tdddd.epca.impl.overworld.data.EvolutionManager;
import org.tdddd.epca.impl.overworld.data.HiveLeaderManager;
import org.tdddd.epca.impl.overworld.registry.ModEffects;
import org.tdddd.epca.impl.overworld.registry.entities.ai.FollowTargetGoal;
import org.tdddd.epca.impl.overworld.registry.entities.ai.GoToBeckonCoreGoal;
import org.tdddd.epca.impl.overworld.registry.entities.ai.PlaceBeckonCoreGoal;
import org.tdddd.epca.impl.overworld.registry.entities.ai.PriorityTargetGoal;
import org.tdddd.epca.impl.overworld.registry.ModSoundEvents;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;

public class Ripper extends PathfinderMob implements GeoEntity, Enemy {

    @Override
    public boolean onClimbable() {
        if (this.climbCooldown > 0 || this.isBlockedAbove()) {
            return false;
        }
        LivingEntity target = this.getTarget();
        if (target == null) {
            return false;
        }
        double dy = target.getY() - this.getY();
        if (this.onGround()) {
            if (dy <= 0.5D) {
                return false;
            }
        } else if (dy < -1.0D) {
            return false;
        }
        return this.isNearWall();
    }

    public boolean isClimbing() {
        return this.onClimbable();
    }

    public boolean canWallAssist() {
        return this.climbCooldown <= 0
                && this.getTarget() != null
                && this.getTarget().getY() - this.getY() > 0.5D
                && !this.isBlockedAbove();
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isControlledByLocalInstance()) {
            if (this.isInWater()) {
                this.moveRelative(0.01F, travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.8D));
            } else if (this.onClimbable() && !this.onGround()) {
                Vec3 motion = this.getDeltaMovement();
                double pushX = motion.x;
                double pushZ = motion.z;
                if (this.nearWallDir != null) {
                    pushX += this.nearWallDir.getStepX() * CLIMB_WALL_PUSH;
                    pushZ += this.nearWallDir.getStepZ() * CLIMB_WALL_PUSH;
                }
                this.setDeltaMovement(pushX, CLIMB_UP_SPEED, pushZ);
            } else if (!this.onGround()
                    && this.nearWallDir != null
                    && !this.isBlockedAbove()
                    && this.getY() >= this.nearWallTopY - 0.45D
                    && this.getY() <= this.nearWallTopY + 0.75D
                    && this.getTarget() != null
                    && this.getTarget().getY() - this.getY() > -0.5D) {
                Vec3 motion = this.getDeltaMovement();
                this.setDeltaMovement(
                        motion.x + this.nearWallDir.getStepX() * CLIMB_WALL_PUSH,
                        Math.max(motion.y, CLIMB_UP_SPEED),
                        motion.z + this.nearWallDir.getStepZ() * CLIMB_WALL_PUSH);
            }
        }
        super.travel(travelVector);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level);
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEFINED;
    }

    public enum Variant {
        DEFAULT,
        BLEED,
        VIRAL
    }

    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(
            Ripper.class, EntityDataSerializers.INT
    );
    private static final EntityDataAccessor<Boolean> DATA_IS_LEAPING = SynchedEntityData.defineId(Ripper.class, EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache factory = GeckoLibUtil.createInstanceCache(this);
    private int attackTime = 0;
    private double normalSpeed = 0.30D;
    private int para_curseCloudCooldown = 0;
    private static final int PARA_CURSE_CLOUD_COOLDOWN = 20;
    private int leapDirectionTicks = 0;
    private float leapTargetYaw = 0;
    private int stepSoundDelay = 0;
    private int jumpCooldown = 0;
    private static final int CLIMB_COOLDOWN_TICKS = 200;
    private static final int CLIMB_JUMP_COOLDOWN_TICKS = 20;
    private static final double CLIMB_UP_SPEED = 0.2D;
    private static final double CLIMB_WALL_PUSH = 0.18D;
    private int climbCooldown = 0;
    private int climbJumpCooldown = 0;
    private Direction nearWallDir = null;
    private double nearWallTopY = Double.NEGATIVE_INFINITY;

    private static final int EVADE_NON_LEADER_MAX_RIPPER_COUNT = 3;

    private static final int RIPPER_COUNT_CACHE_TICKS = 15;
    private int cachedNearbyRipperCount = 1;
    private int nearbyRipperCountCacheTicker = 0;

    public Ripper(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 5;

        if (!level.isClientSide) {
            int roll = this.random.nextInt(100);
            if (roll < 66) {
                this.setVariant(Variant.DEFAULT);
            } else if (roll < 83) {
                this.setVariant(Variant.BLEED);
            } else {
                this.setVariant(Variant.VIRAL);
            }
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_VARIANT, Variant.DEFAULT.ordinal());
        this.entityData.define(DATA_IS_LEAPING, false);
    }

    public Variant getVariant() {
        Integer variantOrdinal = this.entityData.get(DATA_VARIANT);
        if (variantOrdinal == null) {
            return Variant.DEFAULT;
        }
        int index = Mth.clamp(variantOrdinal, 0, Variant.values().length - 1);
        return Variant.values()[index];
    }

    public void setVariant(Variant variant) {
        this.entityData.set(DATA_VARIANT, variant.ordinal());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", this.getVariant().name());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant", 8)) {
            String variantName = tag.getString("Variant");
            try {
                this.setVariant(Variant.valueOf(variantName));
            } catch (IllegalArgumentException e) {
                this.setVariant(Variant.DEFAULT);
            }
        }
    }

    public void setLeaping(boolean leaping) {
        this.entityData.set(DATA_IS_LEAPING, leaping);
    }

    public boolean isLeaping() {
        return this.entityData.get(DATA_IS_LEAPING);
    }

    public void setLeapDirectionTicks(int ticks) {
        this.leapDirectionTicks = ticks;
    }

    public static AttributeSupplier setAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2D)
                .add(Attributes.ARMOR, 5.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D)
                .build();
    }

    public static boolean checkRupterSpawnRules(
            EntityType<Ripper> entityType,
            ServerLevelAccessor levelAccessor,
            MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random
    ) {
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
            int stage = EvolutionManager.getStageForDimension(levelAccessor.getLevel());
            if (stage < 1 || stage > 5) {
                return false;
            }
        }
        return levelAccessor.getMaxLocalRawBrightness(pos) < 8;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();

        this.goalSelector.addGoal(0, new AvoidNonLeaderPlayersGoal(this));
        this.goalSelector.addGoal(4, new PlaceBeckonCoreGoal(this));
        this.goalSelector.addGoal(5, new GoToBeckonCoreGoal(this));
        this.goalSelector.addGoal(1, new ClimbTowardsTargetGoal(this));
        this.goalSelector.addGoal(5, new FloatGoal(this));
        this.goalSelector.addGoal(1, new ConditionalPanicGoal(this, 1.5D));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.1D, 0.01F));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(7, new RandomSoundGoal(this));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(3, new FollowTargetGoal(this, 1.0, 16));
        this.goalSelector.addGoal(2, new MoveToPassiveGoal(this, 1.5D, 16.0F) {
            @Override
            public void tick() {
                if (target != null && rupter.distanceToSqr(target) < 9.0) {
                    double dy = target.getY() - rupter.getY();
                    if (dy > rupter.getMaxUpStep()) {
                        rupter.getJumpControl().jump();
                    }
                }
                super.tick();
            }
        });

        this.goalSelector.addGoal(4, new ConditionalAvoidGoal<>(this, Mob.class, 16.0F, 1.5D, 1.5D, EntitySelector.NO_CREATIVE_OR_SPECTATOR::test));
        this.targetSelector.addGoal(3, new ConditionalAttackGoal(this));

        this.goalSelector.addGoal(1, new LeapAttackGoal(this, 1.0D, 15, 3, 35));

        this.targetSelector.addGoal(1, new PriorityTargetGoal(this, 16.0D) {
            @Override
            public boolean canUse() {
                int stage = Ripper.this.getEvolutionStage();
                if (stage < 2 || stage > 13) {
                    return false;
                }
                return super.canUse();
            }
        });

        this.goalSelector.addGoal(4, new RandomTargetSelectionGoal(this));
        this.goalSelector.addGoal(6, new org.tdddd.epca.impl.overworld.registry.entities.ai.RipperGatherGoal(this));
    }

    static class ClimbTowardsTargetGoal extends Goal {
        private final Ripper ripper;
        private int cooldown;

        public ClimbTowardsTargetGoal(Ripper ripper) {
            this.ripper = ripper;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = ripper.getTarget();
            if (target == null || !target.isAlive()) {
                return false;
            }
            if (target.getY() - ripper.getY() < 1.5D) {
                return false;
            }
            if (ripper.distanceToSqr(target) < 2.25D) {
                return false;
            }
            if (--cooldown > 0) {
                return false;
            }
            cooldown = 10;
            return true;
        }

        @Override
        public void start() {
            ripper.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = ripper.getTarget();
            if (target != null) {
                ripper.getMoveControl().setWantedPosition(
                        target.getX(), ripper.getY(), target.getZ(), 1.2D);
            }
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = ripper.getTarget();
            return target != null
                    && target.isAlive()
                    && target.getY() - ripper.getY() > -0.5D
                    && ripper.distanceToSqr(target) > 1.0D;
        }

        @Override
        public void stop() {
            ripper.getNavigation().stop();
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (jumpCooldown > 0) {
            jumpCooldown--;
        }

        if (this.climbCooldown > 0) {
            this.climbCooldown--;
        }
        if (this.climbJumpCooldown > 0) {
            this.climbJumpCooldown--;
        }

        if (!this.level().isClientSide
                && this.climbJumpCooldown <= 0
                && this.climbCooldown <= 0
                && !this.isBlockedAbove()
                && this.onGround()
                && this.isNearWall()
                && this.getTarget() != null
                && this.getTarget().getY() - this.getY() > 0.5D) {
            Vec3 dm = this.getDeltaMovement();
            this.setDeltaMovement(dm.x, 0.42D, dm.z);
            this.hasImpulse = true;
            this.climbJumpCooldown = CLIMB_JUMP_COOLDOWN_TICKS;
        }

        if (!this.level().isClientSide
                && this.climbCooldown <= 0
                && this.isNearWall()
                && this.getTarget() != null
                && !this.onGround()
                && this.isBlockedAbove()) {
            boolean purposefulClimb = this.getTarget().getY() - this.getY() > 0.5D;
            if (!purposefulClimb) {
                this.climbCooldown = CLIMB_COOLDOWN_TICKS;
                Vec3 dm = this.getDeltaMovement();
                if (dm.y > 0) {
                    this.setDeltaMovement(dm.x, 0, dm.z);
                }
            }
        }

        if (leapDirectionTicks > 0) {
            leapDirectionTicks--;
            if (this.getTarget() != null) {
                double dx = this.getTarget().getX() - this.getX();
                double dz = this.getTarget().getZ() - this.getZ();
                leapTargetYaw = (float) (Math.atan2(dz, dx) * (180F / Math.PI)) - 90F;
            }
        }

        if (!this.level().isClientSide) {
            if (this.isLeaping() && this.onGround()) {
                this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(normalSpeed);
                this.setLeaping(false);
            }

            if (this.getVariant() == Variant.VIRAL && this.tickCount % 40 == 0) {
                for (LivingEntity entity : this.level().getEntitiesOfClass(
                        LivingEntity.class,
                        this.getBoundingBox().inflate(0.5),
                        e -> e != null &&
                                e.isAlive() &&
                                e != this &&
                                !ParasiteEvents.isParasiteByTagOrInterface(e)
                )) {
                    applyViralEffect(entity);
                }
            }

            int stage = this.getEvolutionStage();
            if (stage >= -2 && stage <= 1) {
                if (para_curseCloudCooldown > 0) {
                    para_curseCloudCooldown--;
                }
                checkPassiveEntityContact();
            }
        }
        if (this.attackTime > 0) {
            --this.attackTime;
        }

        if (!this.level().isClientSide && this.onGround() && this.isMoving()) {
            if (this.stepSoundDelay <= 0) {
                this.playSound(ModSoundEvents.RIPPER_STEP.get(), 0.8F, 1.0F);
                this.stepSoundDelay = 10 + this.random.nextInt(6);
            } else {
                this.stepSoundDelay--;
            }
        } else {
            if (this.stepSoundDelay > 0) this.stepSoundDelay--;
        }

        if (this.isClimbing() && this.getTarget() != null) {
            double dx = this.getTarget().getX() - this.getX();
            double dz = this.getTarget().getZ() - this.getZ();
            float targetYaw = (float) (Math.atan2(dz, dx) * (180F / Math.PI)) - 90F;
            this.setYRot(targetYaw);
            this.yBodyRot = targetYaw;
            this.yHeadRot = targetYaw;
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        super.move(type, movement);
    }

    @Override
    public BlockPos getOnPos() {
        return super.getOnPos();
    }

    @Override
    protected void jumpFromGround() {
        super.jumpFromGround();
    }

    public float getMaxUpStep() {
        return 1.0F;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float damageMultiplier, DamageSource source) {
        return false;
    }

    private boolean isBlockedAbove() {
        AABB bb = this.getBoundingBox();
        int blockY = Mth.ceil(bb.maxY);
        int minX = Mth.floor(bb.minX + 0.01);
        int maxX = Mth.floor(bb.maxX - 0.01);
        int minZ = Mth.floor(bb.minZ + 0.01);
        int maxZ = Mth.floor(bb.maxZ - 0.01);

        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                mp.set(x, blockY, z);
                BlockState state = this.level().getBlockState(mp);
                if (!state.isSolid()) {
                    continue;
                }
                VoxelShape shape = state.getCollisionShape(this.level(), mp);
                if (!shape.isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (this.attackTime > 0) {
            return false;
        }
        double distanceSqr = this.distanceToSqr(target);
        if (distanceSqr > 9.0) {
            return false;
        }
        if (ParasiteEvents.isParasiteByTagOrInterface(target)) {
            return false;
        }
        return super.canAttack(target);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean attackSuccess = super.doHurtTarget(target);
        if (attackSuccess && target instanceof LivingEntity livingTarget) {
            this.attackTime = 15;
            switch (this.getVariant()) {
                case BLEED -> applyBleedingEffect(livingTarget);
                case VIRAL -> applyViralEffect(livingTarget);
            }
            if (!this.level().isClientSide) {
                if (!(livingTarget instanceof Ripper) && !ParasiteEvents.isParasiteByTagOrInterface(livingTarget)) {
                    alertNearbyRupters(livingTarget);
                }
            }
        }
        return attackSuccess;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity attacker) {
            if (ParasiteEvents.shouldIgnoreDamageFrom(this, attacker)) {
                return false;
            }
        }
        if (!this.level().isClientSide && source.getEntity() instanceof LivingEntity attacker) {
            ParasiteEvents.onAttacked(this, attacker);
        }
        boolean result = super.hurt(source, amount);
        if (!this.level().isClientSide && result && source.getEntity() instanceof LivingEntity attacker) {
            if (!ParasiteEvents.isParasiteByTagOrInterface(attacker)) {
                alertNearbyRupters(attacker);
            }
        }
        return result;
    }

    private void applyBleedingEffect(LivingEntity target) {
        MobEffectInstance existingEffect = target.getEffect(ModEffects.BLEEDING.get());
        int newAmplifier = 0;
        if (existingEffect != null) {
            newAmplifier = Math.min(existingEffect.getAmplifier() + 1, 4);
        }
        target.addEffect(new MobEffectInstance(
                ModEffects.BLEEDING.get(),
                100,
                newAmplifier,
                false, false, true
        ));
    }

    private void applyViralEffect(LivingEntity target) {
        MobEffectInstance existingEffect = target.getEffect(ModEffects.VIRAL.get());
        int newAmplifier = 0;
        if (existingEffect != null) {
            newAmplifier = Math.min(existingEffect.getAmplifier() + 1, 255);
        }
        target.addEffect(new MobEffectInstance(
                ModEffects.VIRAL.get(),
                100,
                newAmplifier,
                false, false, true
        ));
    }

    private void checkPassiveEntityContact() {
        List<Entity> entities = this.level().getEntities(this, this.getBoundingBox());
        for (Entity entity : entities) {
            if (entity instanceof LivingEntity living &&
                    entity.isAlive() &&
                    !ParasiteEvents.isParasiteByTagOrInterface(living) &&
                    isPassiveOrNeutral(living) &&
                    !isAggressiveUtilityMob(living) &&
                    para_curseCloudCooldown <= 0) {
                MobEffectInstance para_curseEffect = living.getEffect(ModEffects.PARA_CURSE.get());
                if (para_curseEffect == null || para_curseEffect.getAmplifier() < 2) {
                    spawnParaCurseCloud();
                    para_curseCloudCooldown = PARA_CURSE_CLOUD_COOLDOWN;
                }
            }
        }
    }

    private void spawnParaCurseCloud() {
        if (this.level() instanceof ServerLevel serverLevel) {
            AreaEffectCloud cloud = new AreaEffectCloud(
                    serverLevel,
                    this.getX(),
                    this.getY() + 0.5,
                    this.getZ()
            );
            cloud.setRadius(1.5F);
            cloud.setDuration(160);
            cloud.setWaitTime(0);
            cloud.setRadiusPerTick(0);
            cloud.setParticle(new DustParticleOptions(
                    new Vector3f(0.6f, 0.0f, 0.0f),
                    1.0f
            ));
            cloud.addEffect(new MobEffectInstance(
                    ModEffects.PARA_CURSE.get(),
                    40,
                    1,
                    false, false, true
            ));
            serverLevel.addFreshEntity(cloud);
        }
    }

    private boolean isPassiveOrNeutral(LivingEntity entity) {
        return entity instanceof Animal ||
                entity instanceof Villager ||
                entity instanceof Wolf ||
                entity instanceof Panda ||
                entity instanceof Dolphin ||
                entity instanceof Fox ||
                entity instanceof Ocelot ||
                entity instanceof Rabbit ||
                entity instanceof Parrot ||
                entity instanceof PolarBear ||
                entity instanceof Turtle ||
                entity instanceof Bee ||
                entity instanceof Creeper;
    }

    private boolean isAggressiveUtilityMob(LivingEntity entity) {
        return entity instanceof IronGolem ||
                entity instanceof SnowGolem ||
                ParasiteEvents.isParasiteByTagOrInterface(entity);
    }

    private void alertNearbyRupters(LivingEntity target) {
        if (this.level().isClientSide) return;
        if (target == null || !target.isAlive() || target.isRemoved()) {
            return;
        }
        for (Ripper rupter : this.level().getEntitiesOfClass(
                Ripper.class,
                this.getBoundingBox().inflate(32.0),
                e -> e != null && e.isAlive() && e != this
        )) {
            if (rupter.getTarget() == null || !rupter.getTarget().isAlive()) {
                rupter.setTarget(target);
            } else if (rupter.getTarget() instanceof Ripper || ParasiteEvents.isParasiteByTagOrInterface(rupter.getTarget())) {
                rupter.setTarget(target);
            }
        }
    }

    private void alertNearbyRuptersAboutTarget(LivingEntity target) {
        if (this.level().isClientSide) return;
        if (target == null || !target.isAlive() || target.isRemoved()) {
            return;
        }
        for (Ripper rupter : this.level().getEntitiesOfClass(
                Ripper.class,
                this.getBoundingBox().inflate(25.0),
                e -> e != null && e.isAlive() && e != this
        )) {
            rupter.setTarget(target);
        }
    }

    private int getNearbyRupterCount() {
        return this.level().getEntitiesOfClass(
                Ripper.class,
                this.getBoundingBox().inflate(32.0),
                e -> e != null && e.isAlive()
        ).size();
    }

    private int getCachedNearbyRipperCount() {
        if (--this.nearbyRipperCountCacheTicker > 0) {
            return this.cachedNearbyRipperCount;
        }
        this.nearbyRipperCountCacheTicker = RIPPER_COUNT_CACHE_TICKS;
        if (this.level().isClientSide) {
            return this.cachedNearbyRipperCount;
        }
        this.cachedNearbyRipperCount = this.getNearbyRupterCount();
        return this.cachedNearbyRipperCount;
    }

    private boolean isBelowRipperPackThreshold() {
        return this.getCachedNearbyRipperCount() < EVADE_NON_LEADER_MAX_RIPPER_COUNT;
    }

    private int getEvolutionStage() {
        if (this.level() instanceof ServerLevel serverLevel) {
            EvolutionManager evolutionManager;
            if (serverLevel.dimension().equals(Level.OVERWORLD)) {
                evolutionManager = EvolutionManager.forOverworld(serverLevel);
            } else if (serverLevel.dimension().equals(Level.NETHER)) {
                evolutionManager = EvolutionManager.forNether(serverLevel);
            } else if (serverLevel.dimension().equals(Level.END)) {
                evolutionManager = EvolutionManager.forEnd(serverLevel);
            } else {
                evolutionManager = EvolutionManager.forOverworld(serverLevel);
            }
            return evolutionManager.getStage();
        }
        return 0;
    }

    private boolean isMoving() {
        return this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-6;
    }

    private boolean isNonLeaderPlayer(LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        if (!EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)) {
            return false;
        }
        return !HiveLeaderManager.isHiveLeader(player.getUUID());
    }

    static class MoveToPassiveGoal extends Goal {
        public final Ripper rupter;
        private final double speedModifier;
        private final float followDistance;
        public LivingEntity target;
        private int calmDown;

        public MoveToPassiveGoal(Ripper rupter, double speedModifier, float followDistance) {
            this.rupter = rupter;
            this.speedModifier = speedModifier;
            this.followDistance = followDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            int stage = rupter.getEvolutionStage();
            if (stage < -2 || stage > 1) {
                return false;
            }
            List<LivingEntity> list = rupter.level().getEntitiesOfClass(
                    LivingEntity.class,
                    rupter.getBoundingBox().inflate(followDistance),
                    this::isValidTarget
            );
            if (list.isEmpty()) {
                return false;
            }
            this.target = list.get(rupter.getRandom().nextInt(list.size()));
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null &&
                    target.isAlive() &&
                    rupter.distanceToSqr(target) < (double) (followDistance * followDistance) &&
                    isValidTarget(target);
        }

        @Override
        public void start() {
            this.calmDown = reducedTickDelay(10);
        }

        @Override
        public void stop() {
            this.target = null;
            rupter.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (--calmDown <= 0) {
                calmDown = 10;
                rupter.getLookControl().setLookAt(target, 10.0F, (float) rupter.getMaxHeadXRot());
                rupter.getNavigation().moveTo(target, speedModifier);
            }
        }

        private boolean isValidTarget(LivingEntity entity) {
            if (entity == null ||
                    !entity.isAlive() ||
                    entity == rupter ||
                    ParasiteEvents.isParasiteByTagOrInterface(entity) ||
                    (entity instanceof Player player && !(player.isCreative() || player.isSpectator())) ||
                    rupter.isAggressiveUtilityMob(entity)) {
                return false;
            }
            MobEffectInstance para_curseEffect = entity.getEffect(ModEffects.PARA_CURSE.get());
            if (para_curseEffect != null && para_curseEffect.getAmplifier() >= 2) {
                return false;
            }
            return rupter.isPassiveOrNeutral(entity);
        }
    }

    static class RandomTargetSelectionGoal extends Goal {
        private final Ripper rupter;
        private int cooldown;
        private final int minCooldown = 60;
        private final int maxCooldown = 100;

        public RandomTargetSelectionGoal(Ripper rupter) {
            this.rupter = rupter;
            this.cooldown = rupter.getRandom().nextInt(maxCooldown - minCooldown) + minCooldown;
        }

        @Override
        public boolean canUse() {
            int stage = rupter.getEvolutionStage();
            if (stage < 2 || stage > 10) {
                return false;
            }
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            return true;
        }

        @Override
        public void start() {
            cooldown = rupter.getRandom().nextInt(maxCooldown - minCooldown) + minCooldown;
            LivingEntity target = findRandomTarget();
            if (target != null) {
                rupter.alertNearbyRuptersAboutTarget(target);
            }
        }

        private LivingEntity findRandomTarget() {
            var entities = rupter.level().getEntitiesOfClass(
                    LivingEntity.class,
                    rupter.getBoundingBox().inflate(20.0),
                    e -> isValidTarget(e)
            );
            if (entities.isEmpty()) {
                return null;
            }
            return entities.get(rupter.getRandom().nextInt(entities.size()));
        }

        private boolean isValidTarget(LivingEntity entity) {
            if (entity == null || !entity.isAlive() || entity.isRemoved()) {
                return false;
            }
            return entity != rupter &&
                    !ParasiteEvents.isParasiteByTagOrInterface(entity) &&
                    !(entity instanceof Creeper) &&
                    EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity);
        }
    }

    static class ConditionalPanicGoal extends PanicGoal {
        private final Ripper rupter;

        public ConditionalPanicGoal(Ripper rupter, double speedModifier) {
            super(rupter, speedModifier);
            this.rupter = rupter;
        }

        @Override
        public boolean canUse() {
            int stage = rupter.getEvolutionStage();
            if (stage >= -2 && stage <= 1) {
                return super.canUse();
            }
            return false;
        }
    }

    static class AvoidNonLeaderPlayersGoal extends AvoidEntityGoal<Player> {
        private final Ripper rupter;

        public AvoidNonLeaderPlayersGoal(Ripper rupter) {
            super(rupter, Player.class, 16.0F, 1.5D, 1.5D, rupter::isNonLeaderPlayer);
            this.rupter = rupter;
        }

        @Override
        public boolean canUse() {
            if (!this.rupter.isBelowRipperPackThreshold()) {
                return false;
            }
            return super.canUse();
        }
    }

    static class ConditionalAvoidGoal<T extends LivingEntity> extends AvoidEntityGoal<T> {
        private final Ripper rupter;

        public ConditionalAvoidGoal(Ripper rupter, Class<T> entityClass, float maxDistance, double walkSpeed, double sprintSpeed, Predicate<LivingEntity> predicate) {
            super(rupter, entityClass, maxDistance, walkSpeed, sprintSpeed, predicate);
            this.rupter = rupter;
        }

        @Override
        public boolean canUse() {
            int stage = rupter.getEvolutionStage();
            if (stage >= -2 && stage <= 1) {
                return super.canUse();
            }
            return false;
        }
    }

    static class ConditionalAttackGoal extends NearestAttackableTargetGoal<LivingEntity> {
        private final Ripper rupter;

        private static final Predicate<LivingEntity> TARGET_PREDICATE = entity -> {
            if (entity == null || !entity.isAlive() || entity.isRemoved())
                return false;
            if (ParasiteEvents.isParasiteByTagOrInterface(entity) || entity instanceof Creeper) {
                return false;
            }
            if (entity instanceof Animal ||
                    entity instanceof AmbientCreature ||
                    entity instanceof WaterAnimal ||
                    entity instanceof Villager) {
                return false;
            }
            return true;
        };

        public ConditionalAttackGoal(Ripper rupter) {
            super(rupter, LivingEntity.class, 10, true, false, TARGET_PREDICATE);
            this.rupter = rupter;
        }

        @Override
        public boolean canUse() {
            int stage = rupter.getEvolutionStage();
            if (stage < -2 || stage > 1) {
                return false;
            }
            int count = rupter.getCachedNearbyRipperCount();
            return count >= 3 && super.canUse();
        }

        @Override
        protected void findTarget() {
            super.findTarget();
            if (target != null && (target instanceof Creeper ||
                    ParasiteEvents.isParasiteByTagOrInterface(target))) {
                target = null;
            }
        }
    }

    static class LeapAttackGoal extends Goal {
        private final Ripper rupter;
        private LivingEntity target;
        private final double speedModifier;
        private final int minLeapDistance;
        private final int maxLeapDistance;
        private int leapCooldown;
        private final int leapCooldownTime;
        private int leapingTicks;

        public LeapAttackGoal(Ripper rupter, double speedModifier, int maxLeapDistance, int minLeapDistance, int leapCooldownTime) {
            this.rupter = rupter;
            this.speedModifier = speedModifier;
            this.minLeapDistance = minLeapDistance;
            this.maxLeapDistance = maxLeapDistance;
            this.leapCooldownTime = leapCooldownTime;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {

            if (rupter.isClimbing()) {
                return false;
            }

            int stage = rupter.getEvolutionStage();
            if (stage < 2 || stage > 10) {
                return false;
            }
            this.target = rupter.getTarget();
            if (target == null || !target.isAlive()) {
                return false;
            }
            if (target instanceof Creeper ||
                    ParasiteEvents.isParasiteByTagOrInterface(target)) {
                return false;
            }
            if (leapCooldown > 0) {
                leapCooldown--;
                return false;
            }
            double distance = rupter.distanceToSqr(target);
            if (distance < minLeapDistance * minLeapDistance) {
                return false;
            }
            if (distance > maxLeapDistance * maxLeapDistance) {
                return false;
            }
            return true;
        }

        @Override
        public void start() {
            if (target != null) {
                double dx = target.getX() - rupter.getX();
                double dz = target.getZ() - rupter.getZ();
                float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
                rupter.setYRot(yaw);
                rupter.yBodyRot = yaw;
                rupter.yHeadRot = yaw;
            }
            Vec3 vec = new Vec3(
                    target.getX() - rupter.getX(),
                    0,
                    target.getZ() - rupter.getZ()
            ).normalize();
            rupter.setDeltaMovement(
                    vec.x * speedModifier,
                    0.5,
                    vec.z * speedModifier
            );
            rupter.normalSpeed = rupter.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
            rupter.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(rupter.normalSpeed * 1.0);
            rupter.setLeaping(true);
            leapingTicks = 0;
            rupter.setLeapDirectionTicks(5);
            rupter.getLookControl().setLookAt(target, 30.0F, 30.0F);
            leapCooldown = leapCooldownTime;
        }

        @Override
        public void tick() {
            if (rupter.onGround() && rupter.isLeaping()) {
                rupter.setLeaping(false);
            }
            leapingTicks++;
        }

        @Override
        public void stop() {
            rupter.setLeaping(false);
            rupter.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(rupter.normalSpeed);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    static class RandomSoundGoal extends Goal {
        private final Ripper rupter;
        private int nextSoundTick;

        RandomSoundGoal(Ripper rupter) {
            this.rupter = rupter;
        }

        @Override
        public boolean canUse() {
            return rupter.isAlive() && !rupter.isAggressive();
        }

        @Override
        public void start() {
            this.nextSoundTick = rupter.getRandom().nextInt(120) + 80;
        }

        @Override
        public void tick() {
            if (this.nextSoundTick-- <= 0) {
                playRandomLivingSound();
                this.nextSoundTick = rupter.getRandom().nextInt(120) + 80;
            }
        }

        private void playRandomLivingSound() {
            rupter.playSound(ModSoundEvents.RIPPER_IDLE.get(), 1.0F, 1.0F);
        }
    }

    private boolean isNearWall() {
        AABB bb = this.getBoundingBox();
        AABB expanded = bb.inflate(0.25D, 0.0D, 0.25D);
        BlockPos base = this.blockPosition();

        for (Direction dir : Direction.Plane.HORIZONTAL) {
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos neighbor = base.relative(dir).above(dy);
                BlockState state = this.level().getBlockState(neighbor);
                if (!state.isSolid()) {
                    continue;
                }
                VoxelShape shape = state.getCollisionShape(this.level(), neighbor);
                if (shape.isEmpty()) {
                    continue;
                }
                AABB wallBox = shape.bounds().move(neighbor.getX(), neighbor.getY(), neighbor.getZ());
                if (expanded.intersects(wallBox)) {
                    this.nearWallDir = dir;
                    this.nearWallTopY = neighbor.getY() + 1.0D;
                    return true;
                }
            }
        }
        if (this.onGround()) {
            this.nearWallDir = null;
            this.nearWallTopY = Double.NEGATIVE_INFINITY;
        }
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<Ripper> controller = new AnimationController<>(this, "controller", EpcaGeoAnimations.GEO_TRANSITION_TICKS, event -> {
            if (isAprilFoolsDay()) {
                event.getController().setAnimation(RawAnimation.begin().thenLoop("dance"));
                return PlayState.CONTINUE;
            }
            boolean isMoving = event.isMoving();
            if (isLeaping()) {
                event.getController().setAnimation(RawAnimation.begin().thenLoop("pounce_flying"));
            } else if (this.isClimbing()) {
                event.getController().setAnimation(RawAnimation.begin().thenLoop("climb"));
            } else if (isMoving) {
                event.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
            } else {
                event.getController().setAnimation(RawAnimation.begin().thenLoop("idle"));
            }
            return PlayState.CONTINUE;
        });
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.factory;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.RIPPER_DEATH.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSoundEvents.RIPPER_HUNT.get();
    }

    public ResourceLocation getTextureResource() {
        switch (getVariant()) {
            case BLEED:
                return new ResourceLocation("epca", "textures/entity/ripper_bleed.png");
            case VIRAL:
                return new ResourceLocation("epca", "textures/entity/ripper_viral.png");
            default:
                return new ResourceLocation("epca", "textures/entity/ripper.png");
        }
    }

    private static boolean isAprilFoolsDay() {
        return LocalDate.now().getMonthValue() == 4 && LocalDate.now().getDayOfMonth() == 1;
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        if (vehicle instanceof Entity && (vehicle instanceof Boat || vehicle instanceof Minecart)) {
            return false;
        }
        return super.startRiding(vehicle, force);
    }

    @Override
    protected boolean canRide(Entity entity) {
        if (entity instanceof Entity && (entity instanceof Boat || entity instanceof Minecart)) {
            return false;
        }
        return super.canRide(entity);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
    }

        public void onKillEntity(LivingEntity killedEntity) {
        if (!this.level().isClientSide) {
            ParasiteEvents.onKillEntity(this, killedEntity);
        }
    }

        public boolean canPassThroughInfestedLeaves() {
        return true;
    }

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return false;
    }
}
