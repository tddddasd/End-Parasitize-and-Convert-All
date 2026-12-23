package org.tdddd.eej.impl.element.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.eej.impl.eej;

/**
 * Client side wiring of the element model.
 *
 * <p>Registers the {@code eej:element} model loader and drops the sprite and per-element model
 * caches whenever the block atlas has been stitched again, so a texture pack change is picked up
 * without restarting the game.</p>
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = eej.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ElementClientSetup {
    private ElementClientSetup() {
    }

    @SubscribeEvent
    public static void onRegisterGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(ElementGeometry.LOADER_ID, ElementGeometry.loader());
    }

    @SubscribeEvent
    public static void onTextureStitch(TextureAtlasStitchedEvent event) {
        ElementSprites.invalidate();
        ElementGeometry.invalidate();
    }
}
