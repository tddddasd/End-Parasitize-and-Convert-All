package org.tdddd.epca.impl.client.render.sky;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.tdddd.epca.impl.client.ClientEvolutionData;
import org.tdddd.epca.impl.client.ClientEvolutionData.Snapshot;
import org.tdddd.epca.impl.overworld.data.RiftState;

public final class SkyRuptureEffect {
    private static Level world;
    private static Snapshot preview;
    private static float area, alpha, time;
    private static double lastTick;
    private SkyRuptureEffect() {}

    public static void trigger(int stage) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        long now = level.getGameTime();
        world = level;
        preview = stage < 0 ? null : new Snapshot(stage, Math.min(0.65F, Math.max(0.0002F, stage * 0.05F)),
                now, now + RiftState.RISE);
    }

    public static void update(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level != world) {
            world = level;
            preview = null;
            alpha = 0;
        }
        if (level == null) {
            if (mc.getConnection() == null) ClientEvolutionData.clear();
            return;
        }
        double now = (double)level.getGameTime() + partialTick;
        if (preview != null && now >= preview.end()) preview = null;
        Snapshot data = preview != null ? preview : ClientEvolutionData.snapshot(level);
        if (data == null || data.stage() < 0 || now < data.start() || now >= data.end()) {
            alpha = 0;
            return;
        }
        // Ease discrete point updates in either direction without changing the event timer.
        double dt = Math.max(0.0, now - lastTick);
        area += (data.coverage() - area) * (alpha == 0 ? 1 : (float)-Math.expm1(-dt / 6.0));
        alpha = RiftState.opacity(now, data.start(), data.end());
        lastTick = now;
        time = (float)((now % 24000.0) / 20.0);
    }

    public static boolean isActive() { return alpha > 0 && area > 0; }
    public static float elapsedSeconds() { return time; }
    public static float breakAmount() { return area; }
    public static float fade() { return alpha; }
}
