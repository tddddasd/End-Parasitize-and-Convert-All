package org.tdddd.epca.impl.overworld.registry.entities.entity.link;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.tdddd.epca.impl.ModConfig;
import org.tdddd.epca.impl.overworld.data.BeckonSpawnRules;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import org.tdddd.epca.impl.overworld.registry.entities.entity.poverty.BiomassSmall;

public class StageIBeckon extends AbstractBeckon {
    private static final int GROWTH_INTERVAL = 300;
    private static final int GROWTH_AMOUNT = 3;
    private static final int MAX_KILLS = 64;
    private static final int BIOMASS_COST = 1;
    private static final int PLACE_CORE_COST = 15;
    private static final int AREA_CONVERSION_SPHERE_RADIUS = 18;

    public StageIBeckon(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level, 25, 0.2D);
    }

    public static AttributeSupplier setAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ARMOR, 7.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.ATTACK_DAMAGE, 0.0D)
                .build();
    }

    @Override
    protected double getRiseDistance() {
        return 3.0D;
    }

    @Override
    protected float getIdleParticleYOffset() {
        return -0.2F;
    }

    @Override
    protected int getConversionRadius() {
        return AREA_CONVERSION_SPHERE_RADIUS;
    }

    @Override
    protected boolean convertBlockAndPlants(ServerLevel level, BlockPos pos, BlockState state) {
        boolean converted = conversionManager.convertBlockUsingStageIConfig(level, pos, state);
        if (converted) {
            conversionManager.convertPlantsInRangeForStageI(level, pos);
        }
        return converted;
    }

    @Override
    protected void convertGroundBlock(ServerLevel level, BlockPos groundPos) {
        conversionManager.convertBlockUsingStageIConfig(level, groundPos, level.getBlockState(groundPos));
        conversionManager.convertPlantsInRangeForStageI(level, groundPos);
    }

    @Override
    protected void convertLeavesAround(ServerLevel level) {
        conversionManager.convertNearbyLeavesForStageI(level, this.blockPosition());
    }

    @Override
    protected float getContactConversionChance() {
        return 0.125F;
    }

    @Override
    protected int getSuffocationCooldownTicks() {
        return 60;
    }

    @Override
    protected int getDestroyBlockRadius() {
        return 1;
    }

    @Override
    protected float getMaxDestructibleHardness() {
        return 3.0F;
    }

    @Override
    protected void updateSummoning(ServerLevel level) {
        applySummoning(
                level,
                ModConfig.BECKON_STAGE_I_MAX_ACTIVE_MOBS.get(),
                ModConfig.BECKON_STAGE_I_SUMMON_LIMIT.get(),
                ModConfig.BECKON_STAGE_I_SUMMON_COOLDOWN_SECONDS.get(),
                ModEntities.BIOMASS_SMALL.get(),
                BiomassSmall.class,
                0.5D,
                BIOMASS_COST
        );
    }

    @Override
    protected void afterTick() {
        updateAutoGrowth(GROWTH_INTERVAL, GROWTH_AMOUNT, MAX_KILLS);
        tryPlaceCoreWithCost(PLACE_CORE_COST);
    }

    public static boolean checkStageIBeckonSpawnRules(
            EntityType<StageIBeckon> entityType,
            ServerLevelAccessor level,
            net.minecraft.world.entity.MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random
    ) {
        return BeckonSpawnRules.canNaturallySpawn(level, pos)
                && level.getMaxLocalRawBrightness(pos) < 0;
    }
}
