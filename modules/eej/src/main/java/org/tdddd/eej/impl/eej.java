package org.tdddd.eej.impl;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.tdddd.eej.impl.altar.AltarPointManager;
import org.tdddd.eej.impl.command.EejEnchantmentCommand;
import org.tdddd.eej.impl.command.EejIslandCommand;
import org.tdddd.eej.impl.compat.geckolib.GeckoLibGlintCompat;
import org.tdddd.eej.impl.element.EejElements;
import org.tdddd.eej.impl.element.ElementEvents;
import org.tdddd.eej.impl.island.IslandEvents;
import org.tdddd.eej.impl.network.EejNetwork;
import org.tdddd.eej.impl.registry.EejArgumentTypes;
import org.tdddd.eej.impl.registry.EejBlockEntities;
import org.tdddd.eej.impl.registry.EejBlocks;
import org.tdddd.eej.impl.registry.EejCreativeTabs;
import org.tdddd.eej.impl.registry.EejItems;
import org.tdddd.eej.impl.registry.EejRecipes;


@Mod(eej.MODID)
public class eej {
    public static final String MODID = "eej";
    public static final String MOD_NAME = "End:Element Journey";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public eej(IEventBus modEventBus) {

        modEventBus.addListener(EejNetwork::register);
        org.tdddd.eej.impl.capability.EejCapabilities.register(modEventBus);
        modEventBus.addListener(org.tdddd.eej.impl.capability.EejCapabilities::registerManaProviders);
        org.tdddd.eej.impl.registry.EejDataComponents.register(modEventBus);
        EejArgumentTypes.register(modEventBus);
        EejBlocks.BLOCKS.register(modEventBus);
        EejBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        EejItems.ITEMS.register(modEventBus);
        EejCreativeTabs.CREATIVE_TABS.register(modEventBus);
        EejRecipes.register(modEventBus);

        modEventBus.addListener(this::onNewDataPackRegistry);
        ElementEvents.register(modEventBus, NeoForge.EVENT_BUS);

        NeoForge.EVENT_BUS.addListener(this::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        
        NeoForge.EVENT_BUS.register(new IslandEvents());

        
        if (FMLEnvironment.dist == Dist.CLIENT && ModList.get().isLoaded("geckolib")) {
            GeckoLibGlintCompat.register();
        }
    }

    private void onNewDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        EejElements.register(event);
    }

    private void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new AltarPointManager());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        EejEnchantmentCommand.register(event.getDispatcher());
        EejIslandCommand.register(event.getDispatcher());
    }
}
