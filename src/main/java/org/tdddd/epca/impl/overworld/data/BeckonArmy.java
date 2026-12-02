package org.tdddd.epca.impl.overworld.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Links biomass and the mobs it transforms into back to the beckon that summoned them.
 *
 * <p>A summon group is one biomass entity plus every mob that biomass creates. The whole group
 * occupies one {@code MaxActiveMobs} slot until its last living member dies, so a biomass that
 * spawns four silverfish still only counts as one summon.</p>
 */
public final class BeckonArmy {
    private static final String OWNER_KEY = "epca_beckon_owner";
    private static final String GROUP_KEY = "epca_beckon_group";

    /**
     * The army-cap check only runs when a beckon is off summon cooldown, which is at least
     * 20 ticks. Rebuilding the snapshot once per 20 ticks keeps the cost negligible even
     * with many beckons, while a dead group can free its slot within the same cooldown.
     */
    private static final int SNAPSHOT_TICKS = 20;

    private static final Map<ServerLevel, Snapshot> SNAPSHOTS = new WeakHashMap<>();

    private BeckonArmy() {
    }

    public static void mark(Entity entity, UUID owner, UUID group) {
        if (entity == null || owner == null || group == null) {
            return;
        }
        CompoundTag tag = entity.getPersistentData();
        tag.putString(OWNER_KEY, owner.toString());
        tag.putString(GROUP_KEY, group.toString());
    }

    public static UUID ownerOf(Entity entity) {
        return uuid(entity, OWNER_KEY);
    }

    public static UUID groupOf(Entity entity) {
        return uuid(entity, GROUP_KEY);
    }

    public static int countActiveGroups(ServerLevel level, UUID owner) {
        long tick = level.getGameTime();
        Snapshot snapshot = SNAPSHOTS.get(level);
        long age = snapshot == null ? Long.MAX_VALUE : tick - snapshot.tick;
        if (snapshot == null || age < 0 || age >= SNAPSHOT_TICKS) {
            snapshot = buildSnapshot(level, tick);
            SNAPSHOTS.put(level, snapshot);
        }
        Set<UUID> groups = snapshot.groupsByOwner.get(owner);
        return groups == null ? 0 : groups.size();
    }

    private static Snapshot buildSnapshot(ServerLevel level, long tick) {
        Map<UUID, Set<UUID>> groupsByOwner = new HashMap<>();
        for (Entity entity : level.getAllEntities()) {
            if (!entity.isAlive()) {
                continue;
            }
            UUID owner = ownerOf(entity);
            UUID group = groupOf(entity);
            if (owner != null && group != null) {
                groupsByOwner.computeIfAbsent(owner, ignored -> new HashSet<>()).add(group);
            }
        }
        return new Snapshot(tick, groupsByOwner);
    }

    private static UUID uuid(Entity entity, String key) {
        if (entity == null) {
            return null;
        }
        String value = entity.getPersistentData().getString(key);
        if (value.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private record Snapshot(long tick, Map<UUID, Set<UUID>> groupsByOwner) {
    }
}
