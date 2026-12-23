package org.tdddd.epca.impl;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.fml.ModLoadingContext;

public final class ExperimentalConfig {
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue DISABLE_PARASITE_OCCLUSION;
    public static final ModConfigSpec.BooleanValue SHOW_STUCK_ARROWS_ON_MOBS;

    public static final ModConfigSpec.BooleanValue WEAPON_PLAYER_ANIMATIONS;

    static {
        BUILDER.comment(ConfigLayout.section("experimental", "Experimental",
                "Client-side rendering switches."))
                .push("experimental");

        DISABLE_PARASITE_OCCLUSION = BUILDER
                .comment(ConfigLayout.value("Set to false to restore line-of-sight culling for parasites. [default: true]"))
                .define("disableParasiteOcclusion", true);

        SHOW_STUCK_ARROWS_ON_MOBS = BUILDER
                .comment(ConfigLayout.value("Show bone arrows stuck in living mobs, not just players. [default: true]"))
                .define("showStuckArrowsOnMobs", true);

        WEAPON_PLAYER_ANIMATIONS = BUILDER
                .comment(ConfigLayout.value("Play Player Animator animations for spears and the Kill Stick. [default: true]"))
                .define("enableWeaponPlayerAnimations", true);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    private ExperimentalConfig() {
    }

    public static void register() {
        ModLoadingContext.get().getActiveContainer().registerConfig(
                net.neoforged.fml.config.ModConfig.Type.CLIENT,
                SPEC,
                "E-PCA/epca_client_config.toml");
    }
}
