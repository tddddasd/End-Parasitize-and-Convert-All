package org.tdddd.epca.impl.events;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.overworld.data.EPCANoteUnlocks;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.GAME)
public final class PlayerPersistentDataCloneHandler {
    private static final String[] CLONE_KEYS = {
            EPCANoteUnlocks.KEY_UNLOCKED,
            EPCANoteUnlocks.KEY_DETAIL,
    };

    private PlayerPersistentDataCloneHandler() {
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        Player replacement = event.getEntity();
        if (original == null || replacement == null) {
            return;
        }

        CompoundTag from = original.getPersistentData();
        CompoundTag to = replacement.getPersistentData();
        for (String key : CLONE_KEYS) {
            Tag value = from.get(key);
            if (value != null) {
                to.put(key, value.copy());
            }
        }

        if (!(replacement instanceof ServerPlayer serverPlayer)) {
            return;
        }

        try {
            NoteUnlockEvents.syncTo(serverPlayer);
        } catch (Throwable ignored) {
        }
    }
}
