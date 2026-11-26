package org.tdddd.epca.impl.overworld.data;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import org.tdddd.epca.impl.ModConfig;
import org.tdddd.epca.impl.overworld.registry.entities.entity.link.AbstractBeckon;

public final class BeckonSpawnRules {
    private BeckonSpawnRules() {
    }

    public static boolean beckonsEnabled() {
        return ModConfig.BECKONS_ENABLED.get();
    }

    public static boolean canNaturallySpawn(ServerLevelAccessor level, BlockPos spawnPos) {
        if (!beckonsEnabled()) {
            return false;
        }
        if (ModConfig.BECKON_SURFACE_ONLY.get() && !level.canSeeSky(spawnPos)) {
            return false;
        }
        if (level instanceof ServerLevel serverLevel) {
            return canSpawnBeckon(serverLevel, spawnPos);
        }
        return true;
    }

    public static boolean canSpawnBeckon(ServerLevel level, BlockPos spawnPos) {
        if (!beckonsEnabled()) {
            return false;
        }
        if (ModConfig.BECKON_SURFACE_ONLY.get() && !level.canSeeSky(spawnPos)) {
            return false;
        }

        int maxPerDimension = ModConfig.BECKON_MAX_PER_DIMENSION.get();
        int maxPerChunk = ModConfig.BECKON_MAX_PER_CHUNK.get();
        if (maxPerDimension <= 0 || maxPerChunk <= 0) {
            return false;
        }

        ChunkPos targetChunk = new ChunkPos(spawnPos);
        int dimensionCount = 0;
        int chunkCount = 0;

        for (Entity entity : level.getAllEntities()) {
            if (!entity.isAlive()) {
                continue;
            }
            if (!(entity instanceof AbstractBeckon)) {
                continue;
            }

            dimensionCount++;
            if (entity.chunkPosition().equals(targetChunk)) {
                chunkCount++;
            }

            if (dimensionCount >= maxPerDimension || chunkCount >= maxPerChunk) {
                return false;
            }
        }

        return true;
    }

    public static boolean canPlaceCore(ServerLevel level, BlockPos corePos) {
        if (!beckonsEnabled()) {
            return false;
        }
        if (ModConfig.BECKON_SURFACE_ONLY.get()) {
            return level.canSeeSky(corePos.above());
        }
        return true;
    }

    public static <T extends Entity> int countEntities(ServerLevel level, AABB area, Class<T> type) {
        return level.getEntitiesOfClass(type, area, Entity::isAlive).size();
    }
}
