package org.tdddd.eej.impl.registry;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.tdddd.eej.impl.altar.client.PedestalItemRenderer;
import org.tdddd.eej.impl.eej;

@net.neoforged.fml.common.EventBusSubscriber(modid = eej.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class EejClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            net.minecraft.client.renderer.item.ItemProperties.register(EejItems.WAND.get(),
                    eej.asResource("animated_wand"), (stack, level, living, seed) ->
                            net.neoforged.fml.ModList.get().isLoaded("geckolib") ? 1.0F : 0.0F);
            BlockEntityRenderers.register(EejBlockEntities.PACKED_MUD_PEDESTAL.get(), PedestalItemRenderer::new);
            BlockEntityRenderers.register(EejBlockEntities.ELEMENT_AGGREGATION_PLATE.get(),
                    org.tdddd.eej.impl.element.plate.client.ElementAggregationPlateRenderer::new);
        });
    }
}
