package org.tdddd.epca.impl;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.tdddd.epca.impl.compat.EejCompat;
import org.spongepowered.asm.mixin.Mixins;
import org.tdddd.epca.impl.overworld.data.*;
import org.tdddd.epca.impl.overworld.registry.blocks.ModBlockEntities;
import org.tdddd.epca.impl.overworld.registry.blocks.InfestedPumpkinMotion;
import org.tdddd.epca.impl.overworld.registry.ModBlocks;
import org.tdddd.epca.impl.overworld.registry.capability.ILifetimeCapability;
import org.tdddd.epca.impl.client.ClientSetup;
import org.tdddd.epca.impl.commands.*;
import org.tdddd.epca.impl.overworld.registry.ModEffects;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import org.tdddd.epca.impl.events.EvolutionStageEvents;
import org.tdddd.epca.impl.fluid.ModFluids;
import org.tdddd.epca.impl.overworld.registry.ModMenus;
import org.tdddd.epca.impl.overworld.registry.items.ModCreativeTabs;
import org.tdddd.epca.impl.overworld.registry.ModItems;
import org.tdddd.epca.impl.overworld.registry.items.item.LivingArmorBox;
import org.tdddd.epca.impl.overworld.registry.items.item.WingChestManager;
import org.tdddd.epca.impl.network.ModNetwork;
import org.tdddd.epca.impl.overworld.registry.ModParticles;
import org.tdddd.epca.impl.overworld.registry.ModSoundEvents;

@Mod(epca.MODID)
public class epca {
    public static final String MODID = "epca";
    public static final Logger LOGGER = LogManager.getLogger(MODID);
    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    };

    public epca(IEventBus modEventBus) {
        IEventBus forgeBus = NeoForge.EVENT_BUS;
        modEventBus.addListener(ModNetwork::register);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);
        ModParticles.REGISTRY.register(modEventBus);
        ModFluids.FLUID_TYPES.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        org.tdddd.epca.impl.overworld.registry.items.item.LivingArmorMaterial.MATERIALS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModEffects.register(modEventBus);
        ModSoundEvents.SOUNDS.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);

        ModConfig.register();
        MobStatsConfig.register();
        ExperimentalConfig.register();
        WingChestManager.init();

        EejCompat.registerAltarInteraction();
        InfestedPumpkinMotion.register();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            org.tdddd.epca.impl.client.render.EpcaRenderClient.init(modEventBus);
        }

        org.tdddd.epca.impl.events.ShieldCapabilityHandler.init();
        org.tdddd.epca.impl.overworld.registry.capability.EpcaAttachments.register(modEventBus);
        modEventBus.addListener(this::registerInventoryCapabilities);
        modEventBus.addListener(this::clientSetup);
        modEventBus.addListener(this::onModConfigChanged);
        forgeBus.addListener(this::onRegisterCommands);
        forgeBus.addListener(this::onServerStarted);
        forgeBus.addListener(this::onAddReloadListeners);
        forgeBus.addListener(this::onPlayerTick);
    }

    private void registerInventoryCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        var inventories = net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.ENTITY;
        event.registerEntity(inventories, ModEntities.RESHAPE_LONGARMS.get(), (entity, ignored) -> entity.getInventory());
        event.registerEntity(inventories, ModEntities.RESHAPE_YELLOWEYE.get(), (entity, ignored) -> entity.getInventory());
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.SWALLOW_CYST.get(), (blockEntity, side) -> blockEntity.getInventory());
    }

    private void clientSetup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("jade")) {
        }
    }

    private void onModConfigChanged(final ModConfigEvent event) {
        if (event.getConfig().getSpec() == ModConfig.SPEC) {
            ModConfig.refreshInfectableMobs();
            ModConfig.refreshCurseImmuneEntities();
        }
        if (event.getConfig().getSpec() == MobStatsConfig.SPEC) {
            MobStatsConfig.refresh();
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        org.tdddd.epca.impl.commands.BiomassCountCommand.register(event.getDispatcher());
        EvolutionCommand.register(event.getDispatcher());
        NegativeDamageCommand.register(event.getDispatcher());
        event.getDispatcher().register(ParasiteSummonCommand.register());
        event.getDispatcher().register(ParasiteSummonCommand.registerSetParasite());
        HiveLeaderCommand.register(event);
        org.tdddd.epca.impl.commands.LikeBiomeCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        ServerLevel overworld = event.getServer().overworld();
        EvolutionDataStorage.get(overworld);
    }

    @SubscribeEvent
    public void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        if (true) {
            LivingArmorBox.applyBiomassEffects(event.getEntity());
        }
    }

    @SubscribeEvent
    public void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new EntityConversionManager());
        event.addListener(new EntityIntegrationManager());
        event.addListener(new EntityBiomassCountManager());
        event.addListener(CarryConfigManager.INSTANCE);
        event.addListener(new BiomassSpawnManager());
    }

    public static final GameRules.Key<GameRules.BooleanValue> DO_INFESTED_FALLBACK =
            GameRules.register("epca_hardnessConversionBlock", GameRules.Category.MISC,
                    GameRules.BooleanValue.create(true));
}
