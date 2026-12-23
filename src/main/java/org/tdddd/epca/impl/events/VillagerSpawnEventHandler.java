package org.tdddd.epca.impl.events;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.overworld.data.HiveLeaderManager;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID)
public class VillagerSpawnEventHandler {

    @SubscribeEvent
    public static void onVillagerSpawn(EntityJoinLevelEvent event) {

        if (event.getLevel().isClientSide()) {
            return;
        }

        if (event.getEntity() instanceof Villager villager) {

            villager.goalSelector.addGoal(1, new AvoidEntityGoal<>(
                    villager,
                    LivingEntity.class,
                    entity -> isScary(entity),
                    8.0F,
                    0.9F,
                    1.0F,
                    entity -> isScary(entity)
                            && villager.distanceToSqr(entity) < 64.0D
                            && villager.hasLineOfSight(entity)
            ));
        }
    }

    private static boolean isScary(LivingEntity entity) {
        if (entity == null || !entity.isAlive()) return false;
        if (!ParasiteEvents.isParasiteByTagOrInterface(entity)) return false;

        if (entity instanceof Player player && HiveLeaderManager.isHiveLeader(player.getUUID())) {
        }
        return true;
    }
}
