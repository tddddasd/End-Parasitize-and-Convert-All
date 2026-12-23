package org.tdddd.epca.impl.overworld.registry.items;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.overworld.registry.ModItems;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
public final class VanillaTabInjector {

    private VanillaTabInjector() {}

    @SubscribeEvent
    public static void onBuildCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(CreativeModeTabs.INGREDIENTS)) return;

        ItemStack copper = new ItemStack(ModItems.COPPER_NUGGET.get());
        if (event.getParentEntries().contains(copper)) return;
        ItemStack iron = new ItemStack(Items.IRON_NUGGET);
        if (event.getParentEntries().contains(iron) && event.getSearchEntries().contains(iron)) {
            event.insertAfter(iron, copper, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        } else {
            event.accept(copper);
        }
    }
}
