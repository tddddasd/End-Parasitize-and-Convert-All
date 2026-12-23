package org.tdddd.eej.impl.capability;

import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.eej.api.mob.IMobEnchantments;
import org.tdddd.eej.impl.eej;


@net.neoforged.fml.common.EventBusSubscriber(modid = eej.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
public class EejCapabilityEvents {

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                org.tdddd.eej.impl.registry.EejBlockEntities.PACKED_MUD_PEDESTAL.get(),
                (pedestal, side) -> pedestal.getSidedInventory(side));
    }
}
