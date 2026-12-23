package org.tdddd.epca.impl.client.render.araya;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.epca;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID, value = Dist.CLIENT,
        bus = net.neoforged.fml.common.EventBusSubscriber.Bus.GAME)
public final class ArayaStageListener {

    private ArayaStageListener() {
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (org.tdddd.epca.impl.client.render.compat.IrisShaderCompat.shadowPass()) return;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        ArayaSlashRenderer.renderGeometry(event);
        ArayaFireRenderer.renderGeometry(event);
    }
}
