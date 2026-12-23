package org.tdddd.epca.impl.overworld.difficulty;

import net.minecraft.world.entity.Entity;
import org.tdddd.epca.impl.events.ParasiteEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.overworld.data.HiveLeaderManager;
import org.tdddd.epca.impl.epca;
import net.minecraft.nbt.CompoundTag;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID)
public class DifficultyApplier {
    private static final String DIFFICULTY_APPLIED_TAG = "DifficultyApplied";

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();

        if (entity instanceof LivingEntity living && ParasiteEvents.isParasiteEntity(living) && !(entity instanceof Player)) {
            CompoundTag persistentData = entity.getPersistentData();

            if (!persistentData.getBoolean(DIFFICULTY_APPLIED_TAG)) {
                ParasiteEvents.applyDifficultyStatModifiers(living);
                persistentData.putBoolean(DIFFICULTY_APPLIED_TAG, true);
            }
        }
    }
}
