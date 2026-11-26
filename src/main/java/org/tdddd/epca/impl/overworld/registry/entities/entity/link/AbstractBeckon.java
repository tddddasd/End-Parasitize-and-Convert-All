package org.tdddd.epca.impl.overworld.registry.entities.entity.link;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.tdddd.epca.impl.client.entity.EpcaGeoAnimations;
import org.tdddd.epca.impl.events.ParasiteEvents;
import org.tdddd.epca.impl.overworld.data.BeckonChunkAccess;
import org.tdddd.epca.impl.overworld.data.BeckonSpawnRules;
import org.tdddd.epca.impl.overworld.data.EntityBiomassCountManager;
import org.tdddd.epca.impl.overworld.data.EvolutionManager;
import org.tdddd.epca.impl.overworld.registry.ModBlocks;
import org.tdddd.epca.impl.overworld.registry.ModParticles;
import org.tdddd.epca.impl.overworld.registry.blocks.BlockConversionManager;
import org.tdddd.epca.impl.overworld.registry.blocks.InfestedBlockInterface;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Objects;


public abstract class AbstractBeckon extends PathfinderMob implements GeoEntity, Enemy {
    protected static final EntityDataAccessor<Integer> TICK_COUNT =
            SynchedEntityData.defineId(AbstractBeckon.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> ANIMATION_STATE =
            SynchedEntityData.defineId(AbstractBeckon.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> IS_RISING =
            SynchedEntityData.defineId(AbstractBeckon.class, EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Integer> RISE_TIMER =
            SynchedEntityData.defineId(AbstractBeckon.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Float> TARGET_Y =
            SynchedEntityData.defineId(AbstractBeckon.class, EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Float> TARGET_X =
            SynchedEntityData.defineId(AbstractBeckon.class, EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Float> TARGET_Z =
            SynchedEntityData.defineId(AbstractBeckon.class, EntityDataSerializers.FLOAT);

    protected static final RawAnimation SPAWN_ANIMATION = RawAnimation.begin().thenPlay("spawn");
    protected static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    protected static final RawAnimation OPEN_ANIMATION = RawAnimation.begin().thenPlay("open");
    protected static final RawAnimation IDLE_OPEN_ANIMATION = RawAnimation.begin().thenLoop("idle_open");
    protected static final RawAnimation CLOSE_ANIMATION = RawAnimation.begin().thenPlay("close");

    protected static final int ANIM_STATE_IDLE = 0;
    protected static final int ANIM_STATE_OPEN = 1;
    protected static final int ANIM_STATE_IDLE_OPEN = 2;
    protected static final int ANIM_STATE_CLOSE = 3;
    protected static final int ANIM_STATE_SPAWN = 4;

    private static final int OPEN_ANIMATION_DURATION = 15;
    private static final int CLOSE_ANIMATION_DURATION = 15;
    private static final int PARTICLE_INTERVAL = 3;
    private static final float PARTICLE_SPEED = 0.02F;
    private static final double MAX_ANGLE_RADIANS = Math.toRadians(35);
    private static final double SPAWN_HEIGHT_OFFSET = 1.0;
    private static final int CONVERSION_ATTEMPTS = 20;
    private static final int PLACE_CORE_RADIUS_MIN = 31;
    private static final int PLACE_CORE_RADIUS_MAX = 32;
    private static final int PLACE_CORE_NEARBY_RADIUS = 16;
    private static final int PLACE_CORE_ATTEMPTS = 100;
    private static final int SUMMON_AREA_RADIUS = 32;
    private static final int DISABLED_SUMMON_COOLDOWN = 100;

    private final AnimatableInstanceCache factory = GeckoLibUtil.createInstanceCache(this);
    protected final BlockConversionManager conversionManager = BlockConversionManager.getInstance();

    private boolean isFoolsBehavior = false;
    private BlockPos spawnTargetPos;
    private int groundConversionTimer = 0;
    private int leavesConversionTimer = 0;
    private int suffocationCooldown = 0;
    private int attackCooldown = 0;
    private int summonCount = 0;
    private boolean hasTargets = false;
    private boolean wasTargeting = false;
    private int forcedAnimationTimer = 0;
    private int forcedAnimationState = ANIM_STATE_IDLE;
    private int autoGrowthTimer = 0;
    private int placeCoreCooldown = 0;

    protected AbstractBeckon(EntityType<? extends PathfinderMob> type, Level level, int xpReward,
                             double foolsMovementSpeed) {
        super(type, level);
        this.xpReward = xpReward;
        this.noPhysics = false;
        this.setPersistenceRequired();

        if (isAprilFoolsDay() && this.random.nextInt(100) < 10) {
            this.isFoolsBehavior = true;
            Objects.requireNonNull(this.getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(foolsMovementSpeed);
            this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8D));
            this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
            this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        }
    }

    private boolean isAprilFoolsDay() {
        java.time.LocalDate now = java.time.LocalDate.now();
        return now.getMonthValue() == 4 && now.getDayOfMonth() == 1;
    }

    protected abstract double getRiseDistance();

    protected abstract float getIdleParticleYOffset();

    protected abstract int getConversionRadius();

    protected abstract boolean convertBlockAndPlants(ServerLevel level, BlockPos pos, BlockState state);

    protected abstract void convertGroundBlock(ServerLevel level, BlockPos groundPos);

    protected abstract void convertLeavesAround(ServerLevel level);

    protected abstract float getContactConversionChance();

    protected abstract int getSuffocationCooldownTicks();

    protected abstract int getDestroyBlockRadius();

    protected abstract float getMaxDestructibleHardness();

    protected abstract void updateSummoning(ServerLevel level);

    protected void onClientTick() {
    }

    protected void afterTick() {
    }

    protected void onRiseTargetSet(Vec3 targetPosition) {
    }

    protected boolean hasTargets() {
        return this.hasTargets;
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (this.entityData.get(IS_RISING)) {
            startRiseEffect();
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(TICK_COUNT, 0);
        this.entityData.define(ANIMATION_STATE, ANIM_STATE_IDLE);
        this.entityData.define(IS_RISING, false);
        this.entityData.define(RISE_TIMER, 0);
        this.entityData.define(TARGET_Y, 0.0f);
        this.entityData.define(TARGET_X, 0.0f);
        this.entityData.define(TARGET_Z, 0.0f);
    }

    public void setRiseTarget(Vec3 targetPosition) {
        this.entityData.set(IS_RISING, true);
        this.entityData.set(RISE_TIMER, 0);
        this.entityData.set(TARGET_Y, (float) targetPosition.y);
        this.entityData.set(TARGET_X, (float) targetPosition.x);
        this.entityData.set(TARGET_Z, (float) targetPosition.z);
        this.spawnTargetPos = BlockPos.containing(targetPosition);

        this.setPos(targetPosition.x, targetPosition.y - getRiseDistance(), targetPosition.z);
        this.entityData.set(ANIMATION_STATE, ANIM_STATE_SPAWN);
        onRiseTargetSet(targetPosition);

        startRiseEffect();
    }

    private void startRiseEffect() {
        this.setInvulnerable(true);
        this.setNoGravity(true);
        this.noPhysics = true;
        this.entityData.set(RISE_TIMER, 0);
    }

    private void finishRiseEffect() {
        this.setInvulnerable(false);
        this.setNoGravity(false);
        this.noPhysics = false;

        double targetX = this.entityData.get(TARGET_X);
        double targetY = this.entityData.get(TARGET_Y);
        double targetZ = this.entityData.get(TARGET_Z);
        this.setPos(targetX, targetY, targetZ);
        this.entityData.set(ANIMATION_STATE, ANIM_STATE_IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.factory;
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (this.entityData.get(IS_RISING)) {
            return false;
        }
        if (source.getEntity() instanceof LivingEntity attacker
                && ParasiteEvents.shouldIgnoreDamageFrom(this, attacker)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState block) {
    }

    @Override
    public void travel(@NotNull Vec3 travelVector) {
        if (this.entityData.get(IS_RISING)) {
            return;
        }
        super.travel(travelVector);
    }

    @Override
    public void tick() {
        int currentTick = this.entityData.get(TICK_COUNT);
        this.entityData.set(TICK_COUNT, currentTick + 1);

        if (this.entityData.get(IS_RISING)) {
            handleRiseAnimation();
            super.tick();
            return;
        }

        super.tick();

        this.hasTargets = hasValidTargets();
        updateAnimationState();

        if (this.level().isClientSide) {
            onClientTick();
            if (this.entityData.get(ANIMATION_STATE) == ANIM_STATE_IDLE_OPEN) {
                spawnIdleOpenParticles(currentTick);
            }
        } else if (this.level() instanceof ServerLevel serverLevel) {
            tickServer(serverLevel);
        }

        this.wasTargeting = this.hasTargets;
        afterTick();
    }

    private void tickServer(ServerLevel serverLevel) {
        int stage = EvolutionManager.getStageForDimension(this.level());
        if (stage >= -2 && stage <= 2) {
            this.kill();
            return;
        }

        if (this.random.nextFloat() < getContactConversionChance()) {
            convertOneBlockByContact();
        }

        if (groundConversionTimer <= 0) {
            groundConversionTimer = 20;
            convertGroundBlock(serverLevel, BlockPos.containing(this.getX(), this.getY() - 1, this.getZ()));
        } else {
            groundConversionTimer--;
        }

        if (leavesConversionTimer <= 0) {
            leavesConversionTimer = 10;
            convertLeavesAround(serverLevel);
        } else {
            leavesConversionTimer--;
        }

        if (attackCooldown > 0) {
            attackCooldown--;
        }

        if (this.isAlive()) {
            if (suffocationCooldown > 0) {
                suffocationCooldown--;
            }

            BlockPos headPos = BlockPos.containing(this.getX(), this.getEyeY(), this.getZ());
            if (this.isInWall()
                    || (!this.level().getFluidState(headPos).is(Fluids.EMPTY)
                    && !this.level().getBlockState(headPos).isAir())) {
                if (suffocationCooldown <= 0) {
                    suffocationCooldown = getSuffocationCooldownTicks();
                    destroyBlocksAround(serverLevel, headPos);
                }
            }
        }

        updateSummoning(serverLevel);
    }

    protected void convertOneBlockByContact() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos center = this.blockPosition();
        int radius = getConversionRadius();
        RandomSource random = this.random;

        for (int i = 0; i < CONVERSION_ATTEMPTS; i++) {
            int dx = random.nextInt(2 * radius + 1) - radius;
            int dy = random.nextInt(2 * radius + 1) - radius;
            int dz = random.nextInt(2 * radius + 1) - radius;

            if (dx * dx + dy * dy + dz * dz > radius * radius) {
                continue;
            }

            BlockPos targetPos = center.offset(dx, dy, dz);
            if (!BeckonChunkAccess.canRead(serverLevel, targetPos)) {
                continue;
            }
            if (serverLevel.getBlockState(targetPos).getBlock() instanceof InfestedBlockInterface) {
                continue;
            }

            boolean hasInfestedNeighbor = false;
            for (Direction dir : Direction.values()) {
                BlockPos neighborPos = targetPos.relative(dir);
                if (!BeckonChunkAccess.canRead(serverLevel, neighborPos)) {
                    continue;
                }
                if (serverLevel.getBlockState(neighborPos).getBlock()
                        instanceof InfestedBlockInterface) {
                    hasInfestedNeighbor = true;
                    break;
                }
            }
            if (!hasInfestedNeighbor) {
                continue;
            }

            convertBlockAndPlants(serverLevel, targetPos, serverLevel.getBlockState(targetPos));
        }
    }

    private void spawnIdleOpenParticles(int currentTick) {
        if (currentTick % PARTICLE_INTERVAL != 0) {
            return;
        }

        int particleCount = 1 + this.random.nextInt(2);
        for (int i = 0; i < particleCount; i++) {
            double angleYaw = this.random.nextDouble() * 2 * Math.PI;
            double anglePitch = this.random.nextDouble() * MAX_ANGLE_RADIANS;

            double speedX = Math.sin(angleYaw) * Math.cos(anglePitch) * PARTICLE_SPEED;
            double speedY = Math.sin(anglePitch) * PARTICLE_SPEED;
            double speedZ = Math.cos(angleYaw) * Math.cos(anglePitch) * PARTICLE_SPEED;

            double spawnX = this.getX();
            double spawnY = this.getY() + getIdleParticleYOffset() + this.getBbHeight() * SPAWN_HEIGHT_OFFSET;
            double spawnZ = this.getZ();

            double offsetX = (this.random.nextDouble() - 0.5) * this.getBbWidth() * 0.15;
            double offsetZ = (this.random.nextDouble() - 0.5) * this.getBbWidth() * 0.15;

            this.level().addParticle(
                    ModParticles.BIOMASS.get(),
                    spawnX + offsetX,
                    spawnY,
                    spawnZ + offsetZ,
                    speedX,
                    speedY,
                    speedZ
            );
        }
    }

    private void destroyBlocksAround(ServerLevel serverLevel, BlockPos center) {
        int radius = getDestroyBlockRadius();
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos targetPos = center.offset(x, y, z);
                    if (!BeckonChunkAccess.canRead(serverLevel, targetPos)) {
                        continue;
                    }
                    BlockState state = level().getBlockState(targetPos);
                    float hardness = state.getDestroySpeed(level(), targetPos);

                    if (hardness >= 0.0f && hardness <= getMaxDestructibleHardness()
                            && !state.isAir() && state.getFluidState().isEmpty()) {
                        level().destroyBlock(targetPos, true, this);
                    }
                }
            }
        }
    }

    protected void updateAutoGrowth(int interval, int amount, int maxKills) {
        if (--autoGrowthTimer <= 0) {
            autoGrowthTimer = interval;
            int current = EntityBiomassCountManager.getCurrentBiomassCount(this);
            if (current < maxKills) {
                EntityBiomassCountManager.setBiomassCount(this, Math.min(current + amount, maxKills));
            }
        }
    }

    protected void tryPlaceCoreWithCost(int cost) {
        if (EntityBiomassCountManager.getCurrentBiomassCount(this) < cost) {
            return;
        }
        if (placeCoreCooldown > 0) {
            placeCoreCooldown--;
            return;
        }

        placeCoreCooldown = 20;
        if (tryPlaceCore()) {
            EntityBiomassCountManager.setBiomassCount(this,
                    EntityBiomassCountManager.getCurrentBiomassCount(this) - cost);
        }
    }

    private boolean tryPlaceCore() {
        Level level = this.level();
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }

        BlockPos center = this.blockPosition();
        RandomSource random = this.random;
        for (int i = 0; i < PLACE_CORE_ATTEMPTS; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double dist = PLACE_CORE_RADIUS_MIN
                    + random.nextDouble() * (PLACE_CORE_RADIUS_MAX - PLACE_CORE_RADIUS_MIN);
            int dx = (int) Math.round(Math.cos(angle) * dist);
            int dz = (int) Math.round(Math.sin(angle) * dist);
            int dy = random.nextInt(33) - 16;
            BlockPos pos = center.offset(dx, dy, dz);
            if (!BeckonChunkAccess.canRead(serverLevel, pos)) {
                continue;
            }
            BlockState state = serverLevel.getBlockState(pos);

            if (isValidBlock(serverLevel, pos, state)
                    && BeckonSpawnRules.canPlaceCore(serverLevel, pos)
                    && !isBeckonCoreNearby(serverLevel, pos, PLACE_CORE_NEARBY_RADIUS)
                    && !isBeckonEntityNearby(serverLevel, pos, PLACE_CORE_NEARBY_RADIUS)) {
                serverLevel.setBlock(pos, ModBlocks.BECKON_CORE.get().defaultBlockState(), 3);
                return true;
            }
        }
        return false;
    }

    private boolean isBeckonCoreNearby(ServerLevel level, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!BeckonChunkAccess.canRead(level, pos)) {
                        continue;
                    }
                    if (level.getBlockState(pos).getBlock()
                            == ModBlocks.BECKON_CORE.get()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isValidBlock(Level level, BlockPos pos, BlockState state) {
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || hardness > 4) {
            return false;
        }
        if (!state.isCollisionShapeFullBlock(level, pos)) {
            return false;
        }

        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        if (!belowState.isCollisionShapeFullBlock(level, below)) {
            return false;
        }

        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        return aboveState.isCollisionShapeFullBlock(level, above);
    }

    private boolean isBeckonEntityNearby(Level level, BlockPos center, int radius) {
        AABB area = new AABB(center).inflate(radius);
        return !level.getEntitiesOfClass(AbstractBeckon.class, area, Entity::isAlive).isEmpty();
    }

    protected void applySummoning(ServerLevel level, int maxActiveMobs, int summonLimit,
                                  int cooldownSeconds, EntityType<?> biomassType,
                                  Class<? extends Entity> biomassClass, double spawnRadius,
                                  int biomassCost) {
        if (!hasTargets || attackCooldown > 0) {
            return;
        }
        if (!BeckonSpawnRules.beckonsEnabled() || maxActiveMobs <= 0 || summonLimit <= 0) {
            attackCooldown = DISABLED_SUMMON_COOLDOWN;
            return;
        }

        if (countActiveBiomass(level, biomassClass) >= maxActiveMobs) {
            attackCooldown = 20;
            return;
        }

        spawnBiomass(biomassType, spawnRadius, biomassCost);
        summonCount++;

        if (summonCount >= summonLimit) {
            summonCount = 0;
            attackCooldown = cooldownSeconds * 20;
        } else {
            attackCooldown = 20;
        }
    }

    private int countActiveBiomass(ServerLevel level, Class<? extends Entity> biomassClass) {
        return BeckonSpawnRules.countEntities(
                level,
                new AABB(this.blockPosition()).inflate(SUMMON_AREA_RADIUS),
                biomassClass
        );
    }

    private void spawnBiomass(EntityType<?> biomassType, double spawnRadius, int biomassCost) {
        if (!(this.level() instanceof ServerLevelAccessor)) {
            return;
        }

        Vec3 eyePosition = this.getEyePosition();
        double angle = this.random.nextDouble() * Math.PI * 2;
        double x = eyePosition.x + Math.cos(angle) * spawnRadius;
        double y = eyePosition.y + 0.2;
        double z = eyePosition.z + Math.sin(angle) * spawnRadius;

        Entity biomass = biomassType.create(this.level());
        if (biomass == null) {
            return;
        }

        int current = EntityBiomassCountManager.getCurrentBiomassCount(this);
        EntityBiomassCountManager.setBiomassCount(this, Math.max(0, current - biomassCost));
        biomass.setPos(x, y, z);
        if (biomass instanceof LivingEntity livingBiomass) {
            ParasiteEvents.markBiomassSpawned(livingBiomass);
        }
        this.level().addFreshEntity(biomass);
    }

    private boolean hasValidTargets() {
        if (this.entityData.get(IS_RISING)) {
            return false;
        }

        double range = this.getAttributeValue(Attributes.FOLLOW_RANGE);
        for (Entity entity : this.level().getEntities(this, this.getBoundingBox().inflate(range))) {
            if (!(entity instanceof LivingEntity living)) {
                continue;
            }
            if (living instanceof Creeper || ParasiteEvents.isParasiteByTagOrInterface(living)) {
                continue;
            }
            if (living instanceof Player player && (player.isCreative() || player.isSpectator())) {
                continue;
            }
            if (living.isAlive()) {
                return true;
            }
        }
        return false;
    }

    private void handleRiseAnimation() {
        int riseTimer = this.entityData.get(RISE_TIMER) + 1;
        this.entityData.set(RISE_TIMER, riseTimer);

        if (riseTimer > 60) {
            this.entityData.set(IS_RISING, false);
            finishRiseEffect();
            return;
        }

        float progress = riseTimer / 60.0f;
        double targetY = this.entityData.get(TARGET_Y);
        double riseDistance = getRiseDistance();
        double currentY = targetY - riseDistance + riseDistance * progress;
        this.setPos(this.getX(), currentY, this.getZ());

        if (this.level() instanceof ServerLevel serverLevel) {
            spawnRiseParticles(serverLevel, progress);
        }
    }

    private void spawnRiseParticles(ServerLevel level, float progress) {
        double targetX = this.entityData.get(TARGET_X);
        double targetY = this.entityData.get(TARGET_Y);
        double targetZ = this.entityData.get(TARGET_Z);

        BlockPos particleBasePos = BlockPos.containing(targetX, targetY - 1, targetZ);
        BlockState blockState = level.getBlockState(particleBasePos);
        if (blockState.isAir()) {
            return;
        }

        BlockParticleOption particleOption = new BlockParticleOption(ParticleTypes.BLOCK, blockState);
        int particleCount = 8;
        double radius = 0.5;

        for (int i = 0; i < particleCount; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2;
            double distance = this.random.nextDouble() * radius;
            level.sendParticles(
                    particleOption,
                    targetX + Math.cos(angle) * distance,
                    targetY,
                    targetZ + Math.sin(angle) * distance,
                    1,
                    (this.random.nextDouble() - 0.5) * 0.1,
                    0.1 + this.random.nextDouble() * 0.1,
                    (this.random.nextDouble() - 0.5) * 0.1,
                    0.1
            );
        }

        if (this.entityData.get(RISE_TIMER) % 5 == 0) {
            for (int i = 0; i < 4; i++) {
                double angle = this.random.nextDouble() * Math.PI * 2;
                double distance = this.random.nextDouble() * radius;
                level.sendParticles(
                        particleOption,
                        targetX + Math.cos(angle) * distance,
                        targetY - 0.9,
                        targetZ + Math.sin(angle) * distance,
                        1,
                        (this.random.nextDouble() - 0.5) * 0.2,
                        0.05 + this.random.nextDouble() * 0.1,
                        (this.random.nextDouble() - 0.5) * 0.2,
                        0.05
                );
            }
        }
    }

    private void updateAnimationState() {
        if (this.entityData.get(IS_RISING)) {
            return;
        }

        int currentAnimState = this.entityData.get(ANIMATION_STATE);
        if (forcedAnimationTimer > 0) {
            forcedAnimationTimer--;
            this.entityData.set(ANIMATION_STATE, forcedAnimationState);
            return;
        }

        if (hasTargets && !wasTargeting) {
            startForcedAnimation(ANIM_STATE_OPEN, OPEN_ANIMATION_DURATION);
        } else if (hasTargets && currentAnimState == ANIM_STATE_OPEN) {
            this.entityData.set(ANIMATION_STATE, ANIM_STATE_IDLE_OPEN);
        } else if (!hasTargets && wasTargeting) {
            startForcedAnimation(ANIM_STATE_CLOSE, CLOSE_ANIMATION_DURATION);
        } else if (!hasTargets && currentAnimState == ANIM_STATE_CLOSE) {
            this.entityData.set(ANIMATION_STATE, ANIM_STATE_IDLE);
        }
    }

    private void startForcedAnimation(int animationState, int duration) {
        this.forcedAnimationState = animationState;
        this.forcedAnimationTimer = duration;
        this.entityData.set(ANIMATION_STATE, animationState);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller",
                EpcaGeoAnimations.GEO_TRANSITION_TICKS, this::predicate));
    }

    private PlayState predicate(AnimationState<AbstractBeckon> event) {
        AnimationController<AbstractBeckon> controller = event.getController();
        switch (this.entityData.get(ANIMATION_STATE)) {
            case ANIM_STATE_SPAWN -> controller.setAnimation(SPAWN_ANIMATION);
            case ANIM_STATE_OPEN -> controller.setAnimation(OPEN_ANIMATION);
            case ANIM_STATE_IDLE_OPEN -> controller.setAnimation(IDLE_OPEN_ANIMATION);
            case ANIM_STATE_CLOSE -> controller.setAnimation(CLOSE_ANIMATION);
            case ANIM_STATE_IDLE -> controller.setAnimation(IDLE_ANIMATION);
            default -> controller.setAnimation(IDLE_ANIMATION);
        }
        return PlayState.CONTINUE;
    }

    @Override
    public void die(@NotNull DamageSource damageSource) {
        var config = org.tdddd.yawning_neko_api.data.DamageAdaptation.getEntityConfig(this);
        if (config != null) {
            var data = this.getCapability(
                    org.tdddd.yawning_neko_api.data.IAdaptationData.CAPABILITY).orElse(null);
            org.apache.logging.log4j.LogManager.getLogger("epca").info(
                    "[beckon] " + this.getClass().getSimpleName()
                            + " die: minKills=0"
                            + " deaths=0"
                            + " capabilityPresent=" + (data != null)
                            + " configId=" + (data == null ? "-" : data.getCurrentConfigId()));
        }
        super.die(damageSource);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compoundTag) {
        if (compoundTag.contains("TickCount")) {
            this.entityData.set(TICK_COUNT, compoundTag.getInt("TickCount"));
        }
        if (compoundTag.contains("AnimationState")) {
            this.entityData.set(ANIMATION_STATE, compoundTag.getInt("AnimationState"));
        }
        if (compoundTag.contains("IsRising")) {
            this.entityData.set(IS_RISING, compoundTag.getBoolean("IsRising"));
        }
        if (compoundTag.contains("RiseTimer")) {
            this.entityData.set(RISE_TIMER, compoundTag.getInt("RiseTimer"));
        }
        if (compoundTag.contains("TargetY")) {
            this.entityData.set(TARGET_Y, compoundTag.getFloat("TargetY"));
        }
        if (compoundTag.contains("TargetX")) {
            this.entityData.set(TARGET_X, compoundTag.getFloat("TargetX"));
        }
        if (compoundTag.contains("TargetZ")) {
            this.entityData.set(TARGET_Z, compoundTag.getFloat("TargetZ"));
        }
        if (compoundTag.contains("ForcedAnimationTimer")) {
            this.forcedAnimationTimer = compoundTag.getInt("ForcedAnimationTimer");
        }
        if (compoundTag.contains("ForcedAnimationState")) {
            this.forcedAnimationState = compoundTag.getInt("ForcedAnimationState");
        }
        if (compoundTag.contains("FoolsBehavior")) {
            this.isFoolsBehavior = compoundTag.getBoolean("FoolsBehavior");
            if (this.isFoolsBehavior && !this.level().isClientSide) {
                this.goalSelector.removeGoal(new WaterAvoidingRandomStrollGoal(this, 0.8D));
                this.goalSelector.removeGoal(new LookAtPlayerGoal(this, Player.class, 8.0F));
                this.goalSelector.removeGoal(new RandomLookAroundGoal(this));
                this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8D));
                this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
                this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
            }
        }
        if (compoundTag.contains("AutoGrowthTimer")) {
            this.autoGrowthTimer = compoundTag.getInt("AutoGrowthTimer");
        }
        if (compoundTag.contains("PlaceCoreCooldown")) {
            this.placeCoreCooldown = compoundTag.getInt("PlaceCoreCooldown");
        }
        if (compoundTag.contains("SummonCount")) {
            this.summonCount = compoundTag.getInt("SummonCount");
        }

        if (this.entityData.get(IS_RISING)) {
            startRiseEffect();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compoundTag) {
        compoundTag.putInt("TickCount", this.entityData.get(TICK_COUNT));
        compoundTag.putInt("AnimationState", this.entityData.get(ANIMATION_STATE));
        compoundTag.putBoolean("IsRising", this.entityData.get(IS_RISING));
        compoundTag.putInt("RiseTimer", this.entityData.get(RISE_TIMER));
        compoundTag.putFloat("TargetY", this.entityData.get(TARGET_Y));
        compoundTag.putFloat("TargetX", this.entityData.get(TARGET_X));
        compoundTag.putFloat("TargetZ", this.entityData.get(TARGET_Z));
        compoundTag.putInt("ForcedAnimationTimer", this.forcedAnimationTimer);
        compoundTag.putInt("ForcedAnimationState", this.forcedAnimationState);
        compoundTag.putBoolean("FoolsBehavior", this.isFoolsBehavior);
        compoundTag.putInt("AutoGrowthTimer", this.autoGrowthTimer);
        compoundTag.putInt("PlaceCoreCooldown", this.placeCoreCooldown);
        compoundTag.putInt("SummonCount", this.summonCount);
    }

    @Override
    public boolean startRiding(@NotNull Entity vehicle, boolean force) {
        if (vehicle instanceof Boat || vehicle instanceof Minecart) {
            return false;
        }
        return super.startRiding(vehicle, force);
    }

    @Override
    protected boolean canRide(@NotNull Entity entity) {
        if (entity instanceof Boat || entity instanceof Minecart) {
            return false;
        }
        return super.canRide(entity);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !this.entityData.get(IS_RISING);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    public void onKillEntity(LivingEntity killedEntity) {
        if (!this.level().isClientSide) {
            ParasiteEvents.onKillEntity(this, killedEntity);
        }
    }
}
