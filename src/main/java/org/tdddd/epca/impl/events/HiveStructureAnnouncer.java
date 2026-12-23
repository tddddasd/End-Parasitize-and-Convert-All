package org.tdddd.epca.impl.events;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;
import org.tdddd.epca.impl.overworld.registry.ModSoundEvents;

public final class HiveStructureAnnouncer {

    private static final String DATA_NAME = "epca_first_hive_structure";

    private HiveStructureAnnouncer() {
    }

    public static void announceFirstStructure(ServerLevel level, BlockPos pos) {
        FirstStructureData data = level.getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(FirstStructureData::new, FirstStructureData::load, null), DATA_NAME);
        if (data.announced) {
            return;
        }
        data.announced = true;
        data.setDirty();

        SoundEvent sound = ModSoundEvents.NODE.get();
        for (ServerPlayer player : level.players()) {
            player.playNotifySound(sound, SoundSource.VOICE, 1.0F, 1.0F);
        }
    }

    public static final class FirstStructureData extends SavedData {

        private static final String KEY = "announced";

        private boolean announced;

        static FirstStructureData load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            FirstStructureData data = new FirstStructureData();
            data.announced = tag.getBoolean(KEY);
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            tag.putBoolean(KEY, announced);
            return tag;
        }
    }
}