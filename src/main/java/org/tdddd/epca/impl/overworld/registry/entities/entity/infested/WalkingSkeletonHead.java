package org.tdddd.epca.impl.overworld.registry.entities.entity.infested;

import net.minecraft.core.BlockPos;
import org.tdddd.epca.impl.events.ParasiteEvents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.tdddd.epca.impl.client.entity.EpcaGeoAnimations;
import org.tdddd.epca.impl.overworld.data.EvolutionManager;
import org.tdddd.epca.impl.overworld.registry.entities.ai.GoToBeckonCoreGoal;
import org.tdddd.epca.impl.overworld.registry.entities.ai.PlaceBeckonCoreGoal;
import org.tdddd.epca.impl.overworld.registry.entities.ai.PriorityTargetGoal;
import org.tdddd.epca.impl.overworld.registry.entities.entity.misc.BoneFragment;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import org.tdddd.epca.impl.overworld.registry.ModSoundEvents;

public class WalkingSkeletonHead extends WalkingHeadEntity implements GeoEntity, Enemy {

    private int ambientSoundTime;
    private static final int MIN_AMBIENT_SOUND_DELAY = 5 * 20;
    private static final int MAX_AMBIENT_SOUND_DELAY = 8 * 20;

    public enum Variant {
        DEFAULT,
        FIRED
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder dataBuilder) {
        super.defineSynchedData(dataBuilder);

        dataBuilder.define(DATA_VARIANT, WalkingSkeletonHead.Variant.DEFAULT.ordinal());
    }

    public WalkingSkeletonHead(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level, false);
        this.xpReward = 8;

        this.ambientSoundTime = this.random.nextInt(MIN_AMBIENT_SOUND_DELAY, MAX_AMBIENT_SOUND_DELAY);

        if (!level.isClientSide) {
            int roll = this.random.nextInt(100);
            if (roll < 70) {
                this.setVariant(WalkingSkeletonHead.Variant.DEFAULT);
            } else {
                this.setVariant(WalkingSkeletonHead.Variant.FIRED);
            }
        }

        this.navigation = new GroundPathNavigation(this, level);
    }

    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(
            WalkingSkeletonHead.class, EntityDataSerializers.INT
    );

    public WalkingSkeletonHead.Variant getVariant() {

        Integer variantOrdinal = this.entityData.get(DATA_VARIANT);
        if (variantOrdinal == null) {

            return WalkingSkeletonHead.Variant.DEFAULT;
        }

        int index = Mth.clamp(variantOrdinal, 0, WalkingSkeletonHead.Variant.values().length - 1);
        return WalkingSkeletonHead.Variant.values()[index];
    }

    public void setVariant(WalkingSkeletonHead.Variant variant) {
        this.entityData.set(DATA_VARIANT, variant.ordinal());
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isEffectiveAi() && this.isInWater()) {
            applyWaterTravel(travelVector);
        } else {
            super.travel(travelVector);
        }
    }

    public static AttributeSupplier setAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D)
                .build();
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(4, new PlaceBeckonCoreGoal(this));
        this.goalSelector.addGoal(5, new GoToBeckonCoreGoal(this));

        this.goalSelector.addGoal(5, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new PriorityTargetGoal(this, 16.0D));
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {

            if (this.getTarget() == null) {
                if (--this.ambientSoundTime <= 0) {

                    this.ambientSoundTime = this.random.nextInt(MIN_AMBIENT_SOUND_DELAY, MAX_AMBIENT_SOUND_DELAY);

                    playAmbientSound();
                }
            }

            updateSharedWaterFloating();
        }
    }

    public void playAmbientSound() {
        if (!this.isSilent()) {
            this.playSound(ModSoundEvents.WALKING_HEAD_SAY.get(), 1.0F, 1.0F);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.WALKING_HEAD_SAY.get();
    }

    @Override
    protected SoundEvent getDeathSound() {

        return ModSoundEvents.WALKING_HEAD_DEATH.get();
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

        return super.hurt(source, amount);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", EpcaGeoAnimations.GEO_TRANSITION_TICKS, this::animationPredicate));
    }

    private PlayState animationPredicate(AnimationState<WalkingSkeletonHead> event) {

        if (event.isMoving()) {

            event.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
        } else {

            event.getController().setAnimation(RawAnimation.begin().thenLoop("idle"));
        }

        return PlayState.CONTINUE;
    }

    public static boolean checkWalkingSkeletonHeadSpawnRules(
            EntityType<WalkingSkeletonHead> entityType,
            ServerLevelAccessor level,
            MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random
    ) {

        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {

            int stage = EvolutionManager.getStageForDimension(level.getLevel());

            if (stage < 2 || stage > 5) {
                return false;
            }
        }

        return level.getMaxLocalRawBrightness(pos) < 0;
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide) {

            int fragmentCount = 6 + this.random.nextInt(5);
            boolean isFired = this.getVariant() == Variant.FIRED;

            for (int i = 0; i < fragmentCount; i++) {
                BoneFragment fragment = new BoneFragment(this.level(), this);
                double spawnX = this.getX();
                double spawnY = this.getY() + 0.7;
                double spawnZ = this.getZ();
                fragment.setPos(spawnX, spawnY, spawnZ);

                float angle = this.random.nextFloat() * (float) Math.PI * 2;
                float speed = 0.3f + this.random.nextFloat() * 0.3f;
                double vx = Math.cos(angle) * speed;
                double vz = Math.sin(angle) * speed;
                double vy = 0.1 + this.random.nextFloat() * 0.2;

                fragment.setDeltaMovement(vx, vy, vz);

                if (getVariant() == WalkingSkeletonHead.Variant.FIRED) {

                    fragment.setRemainingFireTicks(300);

                    fragment.getPersistentData().putBoolean("InfestedFireArrow", true);
                }

                this.level().addFreshEntity(fragment);
            }
        }
        super.die(source);
    }

    @Override
    protected boolean isAffectedByFluids() {
        return true;
    }

    @Override
    public boolean canStandOnFluid(net.minecraft.world.level.material.FluidState fluid) {
        return false;
    }

    public ResourceLocation getTextureResource() {
        switch (getVariant()) {
            case FIRED:
                return ResourceLocation.fromNamespaceAndPath("epca", "textures/entity/walking_skeleton_head_fired.png");
            default:
                return ResourceLocation.fromNamespaceAndPath("epca", "textures/entity/walking_skeleton_head.png");
        }
    }
}
