package org.tdddd.epca.impl.client.render.ritual;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.epca;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID, value = Dist.CLIENT,
        bus = net.neoforged.fml.common.EventBusSubscriber.Bus.GAME)
public final class SacrificeRitualStageListener {

    private SacrificeRitualStageListener() {
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            SacrificeRitualRenderer.renderSky(event);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            SacrificeRitualRenderer.renderGeometry(event);
        }
    }
}
