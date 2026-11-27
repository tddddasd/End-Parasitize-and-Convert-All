package org.tdddd.epca.impl.overworld.registry.entities.entity.infested;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.tdddd.epca.impl.client.entity.EpcaGeoAnimations;
import org.tdddd.epca.impl.overworld.data.EvolutionManager;
import org.tdddd.epca.impl.overworld.registry.ModSoundEvents;
import org.tdddd.epca.impl.overworld.registry.entities.ai.GoToBeckonCoreGoal;
import org.tdddd.epca.impl.overworld.registry.entities.ai.PlaceBeckonCoreGoal;
import org.tdddd.epca.impl.overworld.registry.entities.ai.PriorityTargetGoal;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public abstract class WalkingHeadEntity extends InfestedMob {
    private static final int MIN_AMBIENT_SOUND_DELAY = 5 * 20;
    private static final int MAX_AMBIENT_SOUND_DELAY = 8 * 20;

    private final boolean sharedSimpleBehavior;
    private int ambientSoundTime;

    protected WalkingHeadEntity(EntityType<? extends PathfinderMob> type, Level level) {
        this(type, level, true);
    }

    protected WalkingHeadEntity(EntityType<? extends PathfinderMob> type, Level level, boolean sharedSimpleBehavior) {
        super(type, level);
        this.sharedSimpleBehavior = sharedSimpleBehavior;
        this.xpReward = 8;
        this.ambientSoundTime = this.random.nextInt(MIN_AMBIENT_SOUND_DELAY, MAX_AMBIENT_SOUND_DELAY);
        this.navigation = createGroundNavigation(level);
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (sharedSimpleBehavior && this.isEffectiveAi() && this.isInWater()) {
            applyWaterTravel(travelVector);
        } else {
            super.travel(travelVector);
        }
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        if (!sharedSimpleBehavior) {
            return;
        }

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

        if (!sharedSimpleBehavior || this.level().isClientSide) {
            return;
        }

        if (this.getTarget() == null && --this.ambientSoundTime <= 0) {
            this.ambientSoundTime = this.random.nextInt(MIN_AMBIENT_SOUND_DELAY, MAX_AMBIENT_SOUND_DELAY);
            playAmbientSound();
        }

        updateSharedWaterFloating();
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
        if (!sharedSimpleBehavior) {
            return super.hurt(source, amount);
        }

        if (source.getEntity() instanceof LivingEntity attacker) {
            if (shouldIgnoreDamageFrom(attacker)) {
                return false;
            }
        }

        if (!this.level().isClientSide && source.getEntity() instanceof LivingEntity attacker) {
            notifyAttacked(attacker);
        }

        return super.hurt(source, amount);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", EpcaGeoAnimations.GEO_TRANSITION_TICKS, this::sharedAnimationPredicate));
    }

    protected PlayState sharedAnimationPredicate(AnimationState<WalkingHeadEntity> event) {
        boolean inWater = this.isInWater();
        String animation = event.isMoving() ? getWalkAnimation(inWater) : getIdleAnimation(inWater);
        event.getController().setAnimation(RawAnimation.begin().thenLoop(animation));
        return PlayState.CONTINUE;
    }

    protected String getWalkAnimation(boolean inWater) {
        return "walk";
    }

    protected String getIdleAnimation(boolean inWater) {
        return "idle";
    }

    protected static boolean checkSpawnRules(
            ServerLevelAccessor level,
            MobSpawnType spawnType,
            BlockPos pos,
            int minStage,
            int maxStage
    ) {
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
            int stage = EvolutionManager.getStageForDimension(level.getLevel());
            if (stage < minStage || stage > maxStage) {
                return false;
            }
        }

        return level.getMaxLocalRawBrightness(pos) < 0;
    }

    @Override
    protected boolean isAffectedByFluids() {
        return sharedSimpleBehavior || super.isAffectedByFluids();
    }

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return sharedSimpleBehavior ? false : super.canStandOnFluid(fluid);
    }
}
