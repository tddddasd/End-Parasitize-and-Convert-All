package org.tdddd.eej.impl.wand;

import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The anti-misclick state machine for "请再次右键更换核心祭台".
 *
 * <p>When a structure already owns a core altar and the player tries to designate a <b>different</b> one, the first
 * click only arms a confirmation for that player + that exact position. A second click on the same block inside
 * {@link #CONFIRM_WINDOW_TICKS} ticks confirms the change; anything else re-arms. Deliberately transient: the state
 * only has to survive between two consecutive clicks.</p>
 */
public final class WandPendingSelection {

    /** How long an armed confirmation stays valid (10 s at 20 tps). */
    public static final int CONFIRM_WINDOW_TICKS = 200;

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private WandPendingSelection() {
    }

    private record Pending(BlockPos pos, long expiresAt) {
    }

    /** @return {@code true} when this click confirms a previously armed change to {@code pos} */
    public static boolean confirm(UUID player, BlockPos pos, long gameTime) {
        Pending pending = PENDING.get(player);
        if (pending == null) {
            return false;
        }
        if (gameTime > pending.expiresAt()) {
            PENDING.remove(player);
            return false;
        }
        if (!pending.pos().equals(pos)) {
            return false;
        }
        PENDING.remove(player);
        return true;
    }

    /** Arms (or re-arms) the confirmation for this player and position. */
    public static void arm(UUID player, BlockPos pos, long gameTime) {
        PENDING.put(player, new Pending(pos.immutable(), gameTime + CONFIRM_WINDOW_TICKS));
    }

    public static void clear(UUID player) {
        PENDING.remove(player);
    }
}
