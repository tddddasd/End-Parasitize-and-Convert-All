package org.tdddd.epca.impl.overworld.registry.blocks.block.entity;

import net.minecraft.core.BlockPos;
import org.tdddd.epca.impl.events.ParasiteEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.tdddd.epca.impl.overworld.registry.blocks.BlockConversionManager;
import org.tdddd.epca.impl.overworld.registry.blocks.ModBlockEntities;
import org.tdddd.epca.impl.overworld.registry.ModBlocks;
import org.tdddd.epca.impl.overworld.data.BeckonChunkAccess;
import org.tdddd.epca.impl.overworld.data.BeckonSpawnRules;
import org.tdddd.epca.impl.overworld.data.EntityBiomassCountManager;
import org.tdddd.epca.impl.overworld.data.EvolutionManager;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import org.tdddd.epca.impl.overworld.registry.entities.entity.link.StageIBeckon;
import org.tdddd.epca.impl.overworld.registry.entities.entity.link.StageIIBeckon;
import org.tdddd.epca.impl.overworld.registry.ModSoundEvents;

import java.util.List;

public class BeckonCoreBlockEntity extends BlockEntity
        implements org.tdddd.epca.impl.overworld.data.BiomassStorage {
    private static final String BIOMASS_COUNT_KEY = "biomassCount";
    private static final String GENERATION_TIMER_KEY = "generationTimer";
    private static final String IS_GENERATING_KEY = "isGenerating";
    private static final String LAST_GAIN_TICK_KEY = "lastGainTick";

    private static final int IDLE_DEGRADE_TICKS = 5 * 60 * 20;

    private int biomassCount = 0;
    private long lastGainTick = Long.MIN_VALUE;
    private int generationTimer = 0;
    private boolean isGenerating = false;

    public static final int MAX_BIOMASS_COUNT = 128;

    private static final int GENERATION_DELAY_TICKS = 30 * 20;
    private static final int ATTRACT_RADIUS = 48;
    private static final int ABSORB_RADIUS = 2;

    public BeckonCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BECKON_CORE.get(), pos, state);
    }

    public boolean isGenerating() {
        return isGenerating;
    }

    @Override
    public int getMaxBiomassCount() {
        return MAX_BIOMASS_COUNT;
    }

    @Override
    public void setBiomassCount(int count) {
        this.biomassCount = net.minecraft.util.Mth.clamp(count, 0, MAX_BIOMASS_COUNT);
        this.setChanged();
    }

    @Override
    public int getBiomassCount() {
        return biomassCount;
    }

    @Override
    public void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.biomassCount = Math.min(tag.getInt(BIOMASS_COUNT_KEY), MAX_BIOMASS_COUNT);
        this.generationTimer = tag.getInt(GENERATION_TIMER_KEY);
        this.isGenerating = tag.getBoolean(IS_GENERATING_KEY);
        this.lastGainTick = tag.contains(LAST_GAIN_TICK_KEY) ? tag.getLong(LAST_GAIN_TICK_KEY) : Long.MIN_VALUE;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(BIOMASS_COUNT_KEY, this.biomassCount);
        tag.putInt(GENERATION_TIMER_KEY, this.generationTimer);
        tag.putBoolean(IS_GENERATING_KEY, this.isGenerating);
        tag.putLong(LAST_GAIN_TICK_KEY, this.lastGainTick);
    }

    private void absorbKills(ServerLevel level) {
        AABB area = new AABB(this.worldPosition).inflate(ATTRACT_RADIUS);
        List<LivingEntity> parasites = level.getEntitiesOfClass(LivingEntity.class, area,
                e -> ParasiteEvents.isParasiteByTagOrInterface(e) &&
                        EntityBiomassCountManager.getCurrentBiomassCount(e) > 0 &&
                        e.isAlive());

        for (LivingEntity parasite : parasites) {
            double dist = parasite.distanceToSqr(Vec3.atCenterOf(this.worldPosition));
            if (dist <= ABSORB_RADIUS * ABSORB_RADIUS) {
                int current = EntityBiomassCountManager.getCurrentBiomassCount(parasite);
                if (current > 0) {
                    EntityBiomassCountManager.setBiomassCount(parasite, current - 1);
                    if (this.biomassCount < MAX_BIOMASS_COUNT) {
                    this.biomassCount++;
                    this.lastGainTick = this.level == null ? Long.MIN_VALUE : this.level.getGameTime();
                }
                    this.setChanged();
                }
            }
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BeckonCoreBlockEntity be) {
        if (level instanceof net.minecraft.server.level.ServerLevel server
                && org.tdddd.epca.impl.ModConfig.BECKON_CORE_DEGRADE.get()) {
            long now = server.getGameTime();
            if (be.lastGainTick == Long.MIN_VALUE) {
                be.lastGainTick = now;
            } else if (now - be.lastGainTick >= IDLE_DEGRADE_TICKS) {

                if (org.tdddd.epca.impl.overworld.registry.blocks.HiveNodeRules
                        .hasHiveStructureNearby(server, pos)
                        || !org.tdddd.epca.impl.overworld.registry.blocks.HiveNodeRules
                        .canCreateNaturalNode(server, pos)) {
                    be.lastGainTick = now;
                } else {
                    BlockState hiveState = org.tdddd.epca.impl.overworld.registry.ModBlocks.HIVE_NODE.get().defaultBlockState();
                    int carried = Math.min(be.biomassCount, org.tdddd.epca.impl.overworld.registry.blocks.block.entity.HiveNodeBlockEntity.MAX_BIOMASS_COUNT);
                    server.setBlock(pos, hiveState, 3);
                    org.tdddd.epca.impl.overworld.registry.blocks.HiveNodeRules.markNatural(server, pos);
                    if (server.getBlockEntity(pos) instanceof org.tdddd.epca.impl.overworld.registry.blocks.block.entity.HiveNodeBlockEntity node) {
                        node.setBiomassCount(carried);
                    }
                    return;
                }
            }
        }

        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;

        be.absorbKills(serverLevel);

        if (!be.isGenerating && be.biomassCount >= org.tdddd.epca.impl.ModConfig.BECKON_CORE_STAGE_I_THRESHOLD.get()) {
            be.isGenerating = true;
            be.generationTimer = GENERATION_DELAY_TICKS;
            be.setChanged();

            return;
        }

        if (be.isGenerating) {

            EvolutionManager evo = EvolutionManager.forDimension(serverLevel);
            int stage = evo.getStage();
            if (stage < 3) {

                return;
            }

            be.generationTimer--;
            be.setChanged();
            if (be.generationTimer <= 0) {
                BlockPos spawnPos = pos.above();
                if (!BeckonSpawnRules.canSpawnBeckon(serverLevel, spawnPos)
                        || !be.spawnBeckon(serverLevel)) {
                    be.generationTimer = 5 * 20;
                    be.setChanged();
                }
            }
        }
    }

    private boolean spawnBeckon(ServerLevel level) {
        BlockPos above = this.worldPosition.above();
        if (!level.getBlockState(above).isAir()) return false;

        int stageIThreshold = org.tdddd.epca.impl.ModConfig.BECKON_CORE_STAGE_I_THRESHOLD.get();
        int stageIIMin = Math.max(stageIThreshold + 1,
                org.tdddd.epca.impl.ModConfig.BECKON_CORE_STAGE_II_MIN_BIOMASS.get());
        int currentKills = this.biomassCount;
        boolean isStageII = currentKills >= stageIIMin;
        int threshold = isStageII ? stageIIMin - 1 : stageIThreshold;
        int remainingKills = Math.max(0, currentKills - threshold);

        LivingEntity beckon = null;

        if (isStageII) {
            StageIIBeckon stageII = ModEntities.STAGE_II_BECKON.get().create(level);
            if (stageII != null) {
                stageII.setRiseTarget(new Vec3(above.getX() + 0.5, above.getY(), above.getZ() + 0.5));
                level.addFreshEntity(stageII);
                beckon = stageII;

                for (ServerPlayer player : level.players()) {
                    if (player.level().dimension().equals(level.dimension())) {
                        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                                ModSoundEvents.BECKON_STAGE2.get(), SoundSource.HOSTILE, 1.0f, 1.0f);
                    }
                }
            }
        } else {
            StageIBeckon stageI = ModEntities.STAGE_I_BECKON.get().create(level);
            if (stageI != null) {
                stageI.setRiseTarget(new Vec3(above.getX() + 0.5, above.getY(), above.getZ() + 0.5));
                level.addFreshEntity(stageI);
                beckon = stageI;
                for (ServerPlayer player : level.players()) {
                    if (player.level().dimension().equals(level.dimension())) {
                        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                                ModSoundEvents.BECKON_STAGE1.get(), SoundSource.HOSTILE, 1.0f, 1.0f);
                    }
                }
            }
        }

        if (beckon != null) {
            EntityBiomassCountManager.setBiomassCount(beckon, remainingKills);
        } else {
            return false;
        }

        BlockConversionManager conversionManager = BlockConversionManager.getInstance();
        BlockPos center = this.worldPosition;

        final double RADIUS_HIGH = 4.5;
        final double RADIUS_LOW = 5.5;
        final double HIGH_SQR = RADIUS_HIGH * RADIUS_HIGH;
        final double LOW_SQR = RADIUS_LOW * RADIUS_LOW;
        final int MANHATTAN_FULL = 3;
        final float CHANCE_HIGH = 0.7f;
        final float CHANCE_LOW = 0.3f;

        int maxRadius = (int) Math.ceil(RADIUS_LOW);
        for (int dx = -maxRadius; dx <= maxRadius; dx++) {
            for (int dy = -maxRadius; dy <= maxRadius; dy++) {
                for (int dz = -maxRadius; dz <= maxRadius; dz++) {

                    if (dx == 0 && dy == 0 && dz == 0) continue;

                    BlockPos targetPos = center.offset(dx, dy, dz);
                    if (!BeckonChunkAccess.canRead(level, targetPos)) {
                        continue;
                    }
                    BlockState targetState = level.getBlockState(targetPos);
                    if (targetState.isAir()) continue;

                    int manhattanDist = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    double euclideanSqr = dx * dx + dy * dy + dz * dz;

                    boolean shouldConvert = false;

                    if (manhattanDist <= MANHATTAN_FULL) {
                        shouldConvert = true;
                    }

                    else if (euclideanSqr <= HIGH_SQR) {
                        if (level.random.nextFloat() < CHANCE_HIGH) {
                            shouldConvert = true;
                        }
                    }

                    else if (euclideanSqr <= LOW_SQR) {
                        if (level.random.nextFloat() < CHANCE_LOW) {
                            shouldConvert = true;
                        }
                    }

                    if (shouldConvert) {
                        conversionManager.convertBlockUsingGeneralConfig(level, targetPos, targetState);
                    }
                }
            }
        }

        level.setBlock(this.worldPosition, ModBlocks.INFESTED_DIRT.get().defaultBlockState(), 3);
        return true;
    }

    public void addBiomassCount(int amount) {
        this.lastGainTick = this.level == null ? Long.MIN_VALUE : this.level.getGameTime();
        this.biomassCount = Math.min(this.biomassCount + amount, MAX_BIOMASS_COUNT);
        this.setChanged();
    }
}
