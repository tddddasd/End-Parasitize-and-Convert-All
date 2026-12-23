package org.tdddd.eej.impl.wand.client;

import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side store of the altar blocks that currently have to be outlined white.
 * Filled by {@code WandGlowPacket}, drained by {@link WandGlowRenderer}.
 */
public final class WandGlowClient {

    private static final Map<BlockPos, Long> GLOWING = new HashMap<>();

    private WandGlowClient() {
    }

    public static void glow(BlockPos pos, int durationMs) {
        GLOWING.put(pos.immutable(), System.currentTimeMillis() + Math.max(1, durationMs));
    }

    /** Live entries, expired ones removed. */
    public static Map<BlockPos, Long> active() {
        long now = System.currentTimeMillis();
        GLOWING.entrySet().removeIf(entry -> entry.getValue() <= now);
        return GLOWING;
    }

    public static void clear() {
        GLOWING.clear();
    }
}
