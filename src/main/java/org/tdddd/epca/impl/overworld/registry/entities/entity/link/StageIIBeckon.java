package org.tdddd.epca.impl.overworld.registry.entities.entity.link;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.tdddd.epca.impl.ModConfig;
import org.tdddd.epca.impl.overworld.data.BeckonChunkAccess;
import org.tdddd.epca.impl.overworld.data.BeckonSpawnRules;
import org.tdddd.epca.impl.overworld.data.EntityBiomassCountManager;
import org.tdddd.epca.impl.overworld.registry.ModBlocks;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import org.tdddd.epca.impl.overworld.registry.ModParticles;
import org.tdddd.epca.impl.overworld.registry.blocks.block.entity.BeckonCoreBlockEntity;
import org.tdddd.epca.impl.overworld.registry.entities.entity.poverty.BiomassMedium;

public class StageIIBeckon extends AbstractBeckon {
    private static final int GROWTH_INTERVAL = 300;
    private static final int GROWTH_AMOUNT = 7;
    private static final int MAX_KILLS = 128;
    private static final int BIOMASS_COST = 3;
    private static final int PLACE_CORE_COST = 15;
    private static final int GIVE_CORE_POINTS_AMOUNT = 3;
    private static final int GIVE_CORE_POINTS_INTERVAL = 300;
    private static final int AREA_CONVERSION_SPHERE_RADIUS = 27;

    private boolean spawnedByItem = false;
    private boolean hasSpawnedRandomParticles = false;
    private int giveCorePointsTimer = 0;

    public StageIIBeckon(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level, 60, 0.25D);
    }

    public static AttributeSupplier setAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 140.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ARMOR, 14.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.ATTACK_DAMAGE, 0.0D)
                .build();
    }

    @Override
    protected double getRiseDistance() {
        return 5.0D;
    }

    @Override
    protected float getIdleParticleYOffset() {
        return -2.0F;
    }

    @Override
    protected int getConversionRadius() {
        return AREA_CONVERSION_SPHERE_RADIUS;
    }

    @Override
    protected boolean convertBlockAndPlants(ServerLevel level, BlockPos pos, BlockState state) {
        boolean converted = conversionManager.convertBlockUsingStageIIConfig(level, pos, state);
        if (converted) {
            conversionManager.convertPlantsInRangeForStageII(level, pos);
        }
        return converted;
    }

    @Override
    protected void convertGroundBlock(ServerLevel level, BlockPos groundPos) {
        conversionManager.convertBlockUsingStageIIConfig(level, groundPos, level.getBlockState(groundPos));
        conversionManager.convertPlantsInRangeForStageI(level, groundPos);
    }

    @Override
    protected void convertLeavesAround(ServerLevel level) {
        conversionManager.convertNearbyLeavesForStageII(level, this.blockPosition());
    }

    @Override
    protected float getContactConversionChance() {
        return 0.5F;
    }

    @Override
    protected int getSuffocationCooldownTicks() {
        return 20;
    }

    @Override
    protected int getDestroyBlockRadius() {
        return 2;
    }

    @Override
    protected float getMaxDestructibleHardness() {
        return 5.5F;
    }

    @Override
    protected void convertOneBlockByContact() {
        super.convertOneBlockByContact();

        updateAutoGrowth(GROWTH_INTERVAL, GROWTH_AMOUNT, MAX_KILLS);
        tryPlaceCoreWithCost(PLACE_CORE_COST);

        if (EntityBiomassCountManager.getCurrentBiomassCount(this) >= MAX_KILLS && !hasTargets()) {
            if (--giveCorePointsTimer <= 0) {
                giveCorePointsTimer = GIVE_CORE_POINTS_INTERVAL;
                givePointsToNearestCore();
            }
        } else {
            giveCorePointsTimer = 0;
        }
    }

    @Override
    protected void updateSummoning(ServerLevel level) {
        applySummoning(
                level,
                ModConfig.BECKON_STAGE_II_MAX_ACTIVE_MOBS.get(),
                ModConfig.BECKON_STAGE_II_SUMMON_LIMIT.get(),
                ModConfig.BECKON_STAGE_II_SUMMON_COOLDOWN_SECONDS.get(),
                ModEntities.BIOMASS_MEDIUM.get(),
                BiomassMedium.class,
                0.75D,
                BIOMASS_COST
        );
    }

    @Override
    protected void onClientTick() {
        if (!spawnedByItem && !hasSpawnedRandomParticles) {
            spawnRandomUpwardParticles();
            hasSpawnedRandomParticles = true;
        }
    }

    @Override
    protected void onRiseTargetSet(Vec3 targetPosition) {
        this.spawnedByItem = true;
    }

    private void givePointsToNearestCore() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos center = this.blockPosition();
        BeckonCoreBlockEntity bestCore = null;
        int bestKills = -1;
        int radius = 48;
        int verticalRange = 16;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -verticalRange; dy <= verticalRange; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!BeckonChunkAccess.canRead(serverLevel, pos)) {
                        continue;
                    }
                    if (serverLevel.getBlockState(pos).getBlock() == ModBlocks.BECKON_CORE.get()) {
                        BlockEntity blockEntity = serverLevel.getBlockEntity(pos);
                        if (blockEntity instanceof BeckonCoreBlockEntity core
                                && core.getBiomassCount() > bestKills) {
                            bestKills = core.getBiomassCount();
                            bestCore = core;
                        }
                    }
                }
            }
        }

        if (bestCore != null) {
            bestCore.addBiomassCount(GIVE_CORE_POINTS_AMOUNT);
            bestCore.setChanged();
        }
    }

    private void spawnRandomUpwardParticles() {
        int particleCount = 12 + this.random.nextInt(6);
        for (int i = 0; i < particleCount; i++) {
            AABB boundingBox = this.getBoundingBox();
            double minX = boundingBox.minX - 0.15;
            double maxX = boundingBox.maxX + 0.15;
            double minY = boundingBox.minY;
            double maxY = boundingBox.maxY;
            double minZ = boundingBox.minZ - 0.15;
            double maxZ = boundingBox.maxZ + 0.15;

            double randomX = minX + this.random.nextDouble() * (maxX - minX);
            double randomY = minY + this.random.nextDouble() * (maxY - minY);
            double randomZ = minZ + this.random.nextDouble() * (maxZ - minZ);

            this.level().addParticle(
                    ModParticles.BIOMASS.get(),
                    randomX,
                    randomY,
                    randomZ,
                    (this.random.nextDouble() - 0.5) * 0.01,
                    0.03,
                    (this.random.nextDouble() - 0.5) * 0.01
            );
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compoundTag) {
        super.readAdditionalSaveData(compoundTag);
        if (compoundTag.contains("SpawnedByItem")) {
            this.spawnedByItem = compoundTag.getBoolean("SpawnedByItem");
        }
        if (compoundTag.contains("HasSpawnedRandomParticles")) {
            this.hasSpawnedRandomParticles = compoundTag.getBoolean("HasSpawnedRandomParticles");
        }
        if (compoundTag.contains("GiveCorePointsTimer")) {
            this.giveCorePointsTimer = compoundTag.getInt("GiveCorePointsTimer");
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compoundTag) {
        super.addAdditionalSaveData(compoundTag);
        compoundTag.putBoolean("SpawnedByItem", this.spawnedByItem);
        compoundTag.putBoolean("HasSpawnedRandomParticles", this.hasSpawnedRandomParticles);
        compoundTag.putInt("GiveCorePointsTimer", this.giveCorePointsTimer);
    }

    public static boolean checkStageIIBeckonSpawnRules(
            EntityType<StageIIBeckon> entityType,
            ServerLevelAccessor level,
            MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random
    ) {
        return BeckonSpawnRules.canNaturallySpawn(level, pos)
                && level.getMaxLocalRawBrightness(pos) < 0;
    }
}
