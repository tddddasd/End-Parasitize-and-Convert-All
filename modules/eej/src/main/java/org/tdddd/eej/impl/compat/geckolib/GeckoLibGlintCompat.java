package org.tdddd.eej.impl.compat.geckolib;

import net.neoforged.neoforge.common.NeoForge;


public final class GeckoLibGlintCompat {

    private GeckoLibGlintCompat() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.register(GeckoLibGlintEvents.class);
    }
}
