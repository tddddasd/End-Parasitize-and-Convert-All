package org.tdddd.epca.impl.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import java.util.HashMap;
import java.util.Map;

public final class ClientEvolutionData {
    public record Snapshot(int stage, float coverage, long start, long end) {}
    private static final Map<ResourceLocation, Snapshot> STATES = new HashMap<>();
    private static Object connection;

    public static void updateStage(ResourceLocation id, int stage, float coverage, long start, long end) {
        Object current = Minecraft.getInstance().getConnection();
        if (connection != current) {
            clear();
            connection = current;
        }
        STATES.put(id, new Snapshot(stage, coverage, start, end));
    }

    public static Snapshot snapshot(Level level) {
        return level == null ? null : STATES.get(level.dimension().location());
    }

    public static int getStageForDimension(Level level) {
        Snapshot state = snapshot(level);
        return state == null ? 0 : state.stage();
    }

    public static void clear() {
        STATES.clear();
        connection = null;
    }
}
