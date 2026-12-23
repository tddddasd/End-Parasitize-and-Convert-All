package org.tdddd.epca.impl.overworld.data;

import net.minecraft.nbt.CompoundTag;

/** One dimension's timeline, in game ticks (independent of daylight changes). */
public final class RiftState {
    public static final int FADE = 600;
    public static final int RISE = 2400;
    public static final int DUSK = 6000;
    public long start, end;
    private long lastDusk = Long.MIN_VALUE;
    int sentPoints = Integer.MIN_VALUE;
    int sentStage = Integer.MIN_VALUE;

    public static float opacity(double now, long start, long end) {
        double x = Math.max(0, Math.min(1, Math.min(now - start, end - now) / FADE));
        return (float)(x * x * (3 - 2 * x));
    }

    public void begin(long now, int duration) {
        // Overlap uses one opening. Never shorten a longer event or restart from black.
        long ramp = Math.max(0L, Math.min(FADE, Math.min(now - start, end - now)));
        if (now + duration <= end) return;
        start = now - ramp;
        end = now + duration;
    }

    public boolean enterDusk(long dayTime) {
        long day = Math.floorDiv(dayTime, 24000L);
        int tick = Math.floorMod(dayTime, 24000);
        if (tick < 12000 || tick >= 13000 || day <= lastDusk) return false;
        lastDusk = day;
        return true;
    }

    public static float coverage(int stage, int points, int[] thresholds, int maximum) {
        if (stage < 0) return 0;
        if (stage >= 13) return 0.65f;
        int index = stage + 2;
        double fraction = 0;
        if (index < thresholds.length) {
            int lower = thresholds[index];
            int upper = index + 1 < thresholds.length ? thresholds[index + 1] : maximum;
            if (upper > lower) fraction = Math.max(0, Math.min(1, ((double)points - lower) / (upper - lower)));
        }
        double base = stage == 0 ? 0.0002 : stage * 0.05;
        return (float)(base + ((stage + 1) * 0.05 - base) * fraction);
    }

    public void save(CompoundTag tag) {
        tag.putLong("RiftStart", start);
        tag.putLong("RiftEnd", end);
        tag.putLong("RiftDusk", lastDusk);
    }

    public void load(CompoundTag tag) {
        start = tag.getLong("RiftStart");
        end = tag.getLong("RiftEnd");
        if (tag.contains("RiftDusk")) lastDusk = tag.getLong("RiftDusk");
    }
}
