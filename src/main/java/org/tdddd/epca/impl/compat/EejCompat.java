package org.tdddd.epca.impl.compat;

import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

public final class EejCompat {

    public static final String MOD_ID = "eej";

    private static final boolean LOADED = ModList.get().isLoaded(MOD_ID);

    private EejCompat() {
    }

    public static void registerAltarInteraction() {
        if (LOADED) {
            EejAltarCompat.registerInteraction();
        }
    }

    public static boolean isAltarBlock(BlockState state) {
        return LOADED && EejAltarCompat.isAltarBlock(state);
    }
}
