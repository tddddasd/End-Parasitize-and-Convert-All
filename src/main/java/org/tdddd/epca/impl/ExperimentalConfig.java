package org.tdddd.epca.impl;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;

public final class ExperimentalConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue DISABLE_PARASITE_OCCLUSION;
    public static final ForgeConfigSpec.BooleanValue SHOW_STUCK_ARROWS_ON_MOBS;

    public static final ForgeConfigSpec.BooleanValue WEAPON_PLAYER_ANIMATIONS;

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
        ModLoadingContext.get().registerConfig(
                net.minecraftforge.fml.config.ModConfig.Type.CLIENT,
                SPEC,
                "E-PCA/epca_client_config.toml");
    }
}
