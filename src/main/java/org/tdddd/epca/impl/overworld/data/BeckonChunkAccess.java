package org.tdddd.epca.impl.overworld.data;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.tdddd.epca.impl.ModConfig;

public final class BeckonChunkAccess {
    private BeckonChunkAccess() {
    }

    public static boolean canRead(ServerLevel level, BlockPos pos) {
        return ModConfig.BECKON_LOAD_CHUNKS.get()
                || level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public static boolean canRead(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return true;
        }
        return canRead(serverLevel, pos);
    }
}
