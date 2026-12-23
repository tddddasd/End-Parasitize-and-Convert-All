package org.tdddd.eej.impl.wand;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.PacketDistributor;
import org.tdddd.eej.impl.network.WandGlowPacket;

/**
 * Server side helper that broadcasts "this altar block must glow white" to the clients that can see it.
 * Uses the same {@code PacketDistributor#sendToPlayersTrackingChunk} call the pedestal sync packets in this mod use.
 */
public final class WandGlow {

    private WandGlow() {
    }

    public static void glow(ServerLevel level, BlockPos pos, int durationMs) {
        PacketDistributor.sendToPlayersTrackingChunk(level,
                new net.minecraft.world.level.ChunkPos(pos.getX() >> 4, pos.getZ() >> 4),
                new WandGlowPacket(pos, durationMs));
    }
}
