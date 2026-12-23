package org.tdddd.epca.impl.mixin.client;

import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(net.minecraft.client.gui.screens.options.OptionsSubScreen.class)
public interface VideoSettingsScreenAccessor {
    @Accessor("list")
    OptionsList epca$getOptionsList();
}
