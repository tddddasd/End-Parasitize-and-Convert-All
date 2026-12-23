package org.tdddd.epca.impl.mixin.client;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CreativeModeInventoryScreen.class)
public interface CreativeTabsAccessor {
    @Accessor("selectedTab")
    static CreativeModeTab epca$selectedTab() { throw new AssertionError(); }
}
