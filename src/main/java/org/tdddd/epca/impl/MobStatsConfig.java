package org.tdddd.epca.impl;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import org.tdddd.epca.impl.mixin.common.MobXpAccessor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MobStatsConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;
    private static final Map<String, Attribute> ATTRIBUTES = new LinkedHashMap<>();
    private static final Map<String, Double> BASE_ATTRIBUTE_DEFAULTS = new LinkedHashMap<>();
    private static final Map<String, Map<String, Double>> DEFAULT_ATTRIBUTES = new LinkedHashMap<>();
    private static final Map<String, Integer> DEFAULT_XP = new LinkedHashMap<>();
    private static final Map<String, Map<String, ForgeConfigSpec.DoubleValue>> ATTRIBUTE_VALUES = new LinkedHashMap<>();
    private static final Map<String, ForgeConfigSpec.IntValue> XP_VALUES = new LinkedHashMap<>();
    private static final Map<String, ForgeConfigSpec.IntValue> BIOMASS_VALUES = new LinkedHashMap<>();
    private static final Map<String, ForgeConfigSpec.IntValue> LIFETIME_VALUES = new LinkedHashMap<>();
    private static final Map<String, ForgeConfigSpec.BooleanValue> CAN_CONVERT_VALUES = new LinkedHashMap<>();
    private static final Map<String, ForgeConfigSpec.BooleanValue> BURN_IMMUNITY_VALUES = new LinkedHashMap<>();
    private static final Map<String, ForgeConfigSpec.BooleanValue> DROWN_IMMUNITY_VALUES = new LinkedHashMap<>();
    private static final Map<String, ForgeConfigSpec.BooleanValue> FALL_DAMAGE_IMMUNITY_VALUES = new LinkedHashMap<>();
    private static final Map<String, ForgeConfigSpec.BooleanValue> PARA_CURSE_IMMUNITY_VALUES = new LinkedHashMap<>();
    private static final Map<String, ForgeConfigSpec.ConfigValue<String>> GRIEFING_VALUES = new LinkedHashMap<>();
    private static ForgeConfigSpec.BooleanValue GRIEFING_ENABLED;
    private static ForgeConfigSpec.DoubleValue HEALTH_MULTIPLIER;
    private static ForgeConfigSpec.DoubleValue ARMOR_MULTIPLIER;
    private static ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER;
    private static ForgeConfigSpec.DoubleValue SPEED_MULTIPLIER;
    private static ForgeConfigSpec.ConfigValue<List<? extends String>> BREAKABLE_BLOCKS;
    private static volatile boolean GRIEFING_ENABLED_SNAPSHOT = true;
    private static volatile Set<ResourceLocation> BREAKABLE_BLOCK_SNAPSHOT = Set.of();
    private static final List<String> DEFAULT_BREAKABLE_BLOCKS = List.of(
            "minecraft:torch",
            "minecraft:wall_torch",
            "minecraft:soul_torch",
            "minecraft:soul_wall_torch",
            "minecraft:redstone_torch",
            "minecraft:redstone_wall_torch",
            "minecraft:lantern",
            "minecraft:soul_lantern",
            "minecraft:sea_lantern",
            "minecraft:glowstone",
            "minecraft:shroomlight",
            "minecraft:jack_o_lantern",
            "minecraft:fire",
            "minecraft:soul_fire",
            "minecraft:black_bed",
            "minecraft:blue_bed",
            "minecraft:brown_bed",
            "minecraft:cyan_bed",
            "minecraft:gray_bed",
            "minecraft:green_bed",
            "minecraft:light_blue_bed",
            "minecraft:light_gray_bed",
            "minecraft:lime_bed",
            "minecraft:magenta_bed",
            "minecraft:orange_bed",
            "minecraft:pink_bed",
            "minecraft:purple_bed",
            "minecraft:red_bed",
            "minecraft:white_bed",
            "minecraft:yellow_bed",
            "minecraft:glass_pane",
            "minecraft:white_stained_glass_pane",
            "minecraft:orange_stained_glass_pane",
            "minecraft:magenta_stained_glass_pane",
            "minecraft:light_blue_stained_glass_pane",
            "minecraft:yellow_stained_glass_pane",
            "minecraft:lime_stained_glass_pane",
            "minecraft:pink_stained_glass_pane",
            "minecraft:gray_stained_glass_pane",
            "minecraft:light_gray_stained_glass_pane",
            "minecraft:cyan_stained_glass_pane",
            "minecraft:purple_stained_glass_pane",
            "minecraft:blue_stained_glass_pane",
            "minecraft:brown_stained_glass_pane",
            "minecraft:green_stained_glass_pane",
            "minecraft:red_stained_glass_pane",
            "minecraft:black_stained_glass_pane",
            "minecraft:oak_leaves",
            "minecraft:spruce_leaves",
            "minecraft:birch_leaves",
            "minecraft:jungle_leaves",
            "minecraft:acacia_leaves",
            "minecraft:dark_oak_leaves",
            "minecraft:oak_door",
            "minecraft:dark_oak_door",
            "minecraft:acacia_door",
            "minecraft:crimson_door",
            "minecraft:warped_door",
            "minecraft:mangrove_door",
            "minecraft:cherry_door",
            "minecraft:bamboo_door");
    private static final Set<String> PARASITE_MOBS = Set.of(
            "biomass_medium",
            "biomass_small",
            "curbug",
            "fins",
            "flying_carrier",
            "infested_bat",
            "infested_chicken",
            "infested_cow",
            "infested_drowned",
            "infested_enderman",
            "infested_endermite",
            "infested_fox",
            "infested_husk",
            "infested_pig",
            "infested_pillager",
            "infested_sheep",
            "infested_silverfish",
            "infested_skeleton",
            "infested_slime",
            "infested_spider",
            "infested_villager",
            "infested_vindicator",
            "infested_wolf",
            "infested_zombie",
            "infested_zombie_villager",
            "large_incomplete_form",
            "light_carrier",
            "living_flesh_size0",
            "living_flesh_size1",
            "living_flesh_size2",
            "living_flesh_size3",
            "living_flesh_size4",
            "medium_incomplete_form",
            "mozzie",
            "reshape_longarms",
            "reshape_yelloweye",
            "ripper",
            "small_incomplete_form",
            "stage_i_beckon",
            "stage_ii_beckon",
            "walking_chicken_head",
            "walking_cow_head",
            "walking_drowned_head",
            "walking_enderman_head",
            "walking_fox_head",
            "walking_husk_head",
            "walking_pig_head",
            "walking_pillager_head",
            "walking_sheep_head",
            "walking_skeleton_head",
            "walking_spider_head",
            "walking_villager_head",
            "walking_vindicator_head",
            "walking_wolf_head",
            "walking_zombie_head",
            "walking_zombie_villager_head");
    private static final Set<String> GRIEFING_MOBS = Set.of(
            "curbug",
            "infested_chicken",
            "infested_cow",
            "infested_drowned",
            "infested_enderman",
            "infested_husk",
            "infested_pig",
            "infested_pillager",
            "infested_sheep",
            "infested_skeleton",
            "infested_villager",
            "infested_vindicator",
            "infested_wolf",
            "infested_zombie",
            "infested_zombie_villager",
            "walking_zombie_head");
    private static volatile Map<String, StatOverride> SNAPSHOT = Map.of();

    static {
        ATTRIBUTES.put("max_health", Attributes.MAX_HEALTH);
        ATTRIBUTES.put("attack_damage", Attributes.ATTACK_DAMAGE);
        ATTRIBUTES.put("movement_speed", Attributes.MOVEMENT_SPEED);
        ATTRIBUTES.put("armor", Attributes.ARMOR);
        ATTRIBUTES.put("armor_toughness", Attributes.ARMOR_TOUGHNESS);
        ATTRIBUTES.put("knockback_resistance", Attributes.KNOCKBACK_RESISTANCE);
        ATTRIBUTES.put("follow_range", Attributes.FOLLOW_RANGE);
        ATTRIBUTES.put("attack_knockback", Attributes.ATTACK_KNOCKBACK);
        ATTRIBUTES.put("attack_speed", Attributes.ATTACK_SPEED);
        ATTRIBUTES.put("flying_speed", Attributes.FLYING_SPEED);
        ATTRIBUTES.put("jump_strength", Attributes.JUMP_STRENGTH);

        BASE_ATTRIBUTE_DEFAULTS.put("max_health", 20.0D);
        BASE_ATTRIBUTE_DEFAULTS.put("attack_damage", 2.0D);
        BASE_ATTRIBUTE_DEFAULTS.put("movement_speed", 0.1D);
        BASE_ATTRIBUTE_DEFAULTS.put("armor", 0.0D);
        BASE_ATTRIBUTE_DEFAULTS.put("armor_toughness", 0.0D);
        BASE_ATTRIBUTE_DEFAULTS.put("knockback_resistance", 0.0D);
        BASE_ATTRIBUTE_DEFAULTS.put("follow_range", 32.0D);
        BASE_ATTRIBUTE_DEFAULTS.put("attack_knockback", 0.0D);
        BASE_ATTRIBUTE_DEFAULTS.put("attack_speed", 4.0D);

        DEFAULT_XP.put("curbug", 2);
        DEFAULT_XP.put("ripper", 5);
        DEFAULT_XP.put("fins", 5);
        DEFAULT_XP.put("mozzie", 0);
        DEFAULT_XP.put("flying_carrier", 15);
        DEFAULT_XP.put("light_carrier", 15);
        DEFAULT_XP.put("small_incomplete_form", 5);
        DEFAULT_XP.put("medium_incomplete_form", 5);
        DEFAULT_XP.put("large_incomplete_form", 10);
        DEFAULT_XP.put("biomass_small", 0);
        DEFAULT_XP.put("biomass_medium", 0);
        DEFAULT_XP.put("living_flesh_size0", 0);
        DEFAULT_XP.put("living_flesh_size1", 0);
        DEFAULT_XP.put("living_flesh_size2", 0);
        DEFAULT_XP.put("living_flesh_size3", 0);
        DEFAULT_XP.put("living_flesh_size4", 0);
        DEFAULT_XP.put("stage_i_beckon", 25);
        DEFAULT_XP.put("stage_ii_beckon", 60);
        DEFAULT_XP.put("reshape_longarms", 45);
        DEFAULT_XP.put("reshape_yelloweye", 15);
        DEFAULT_XP.put("infested_zombie", 8);
        DEFAULT_XP.put("walking_zombie_head", 8);
        DEFAULT_XP.put("infested_husk", 8);
        DEFAULT_XP.put("walking_husk_head", 8);
        DEFAULT_XP.put("infested_drowned", 8);
        DEFAULT_XP.put("walking_drowned_head", 8);
        DEFAULT_XP.put("infested_pillager", 8);
        DEFAULT_XP.put("walking_pillager_head", 8);
        DEFAULT_XP.put("infested_vindicator", 8);
        DEFAULT_XP.put("walking_vindicator_head", 8);
        DEFAULT_XP.put("walking_villager_head", 8);
        DEFAULT_XP.put("walking_zombie_villager_head", 8);
        DEFAULT_XP.put("infested_pig", 8);
        DEFAULT_XP.put("walking_pig_head", 8);
        DEFAULT_XP.put("infested_sheep", 8);
        DEFAULT_XP.put("walking_sheep_head", 8);
        DEFAULT_XP.put("infested_cow", 8);
        DEFAULT_XP.put("walking_cow_head", 8);
        DEFAULT_XP.put("infested_chicken", 8);
        DEFAULT_XP.put("walking_chicken_head", 8);
        DEFAULT_XP.put("walking_wolf_head", 8);
        DEFAULT_XP.put("infested_endermite", 8);
        DEFAULT_XP.put("infested_silverfish", 8);
        DEFAULT_XP.put("infested_skeleton", 8);
        DEFAULT_XP.put("walking_skeleton_head", 8);
        DEFAULT_XP.put("infested_fox", 8);
        DEFAULT_XP.put("walking_fox_head", 8);
        DEFAULT_XP.put("infested_slime", 8);
        DEFAULT_XP.put("infested_bat", 4);
        DEFAULT_XP.put("infested_spider", 5);
        DEFAULT_XP.put("walking_spider_head", 3);
        DEFAULT_XP.put("infested_villager", 8);
        DEFAULT_XP.put("infested_zombie_villager", 8);
        DEFAULT_XP.put("infested_wolf", 8);
        DEFAULT_XP.put("infested_enderman", 12);
        DEFAULT_XP.put("walking_enderman_head", 8);

        defineDefaults("curbug", "armor", 1.5D, "max_health", 7.0D, "knockback_resistance", 0.05D, "movement_speed", 0.2D);
        defineDefaults("ripper", "armor", 5.0D, "max_health", 10.0D, "follow_range", 16.0D, "knockback_resistance", 0.2D, "movement_speed", 0.3D, "attack_damage", 5.0D);
        defineDefaults("fins", "armor", 5.0D, "max_health", 10.0D, "follow_range", 32.0D, "attack_speed", 1.0D, "movement_speed", 0.3D, "attack_damage", 3.0D);
        defineDefaults("mozzie", "armor", 2.0D, "max_health", 5.0D, "flying_speed", 0.28D, "follow_range", 32.0D, "knockback_resistance", 0.6D, "movement_speed", 0.38D, "attack_damage", 5.0D);
        defineDefaults("flying_carrier", "armor", 2.5D, "max_health", 16.0D, "flying_speed", 0.35D, "follow_range", 32.0D, "knockback_resistance", 0.15D, "movement_speed", 0.38D, "attack_damage", 0.0D);
        defineDefaults("light_carrier", "armor", 3.0D, "max_health", 12.0D, "follow_range", 32.0D, "knockback_resistance", 0.15D, "movement_speed", 0.25D, "attack_damage", 0.0D);
        defineDefaults("small_incomplete_form", "max_health", 9.0D, "follow_range", 16.0D, "attack_damage", 5.0D, "movement_speed", 0.15D);
        defineDefaults("medium_incomplete_form", "max_health", 14.0D, "follow_range", 16.0D, "attack_damage", 7.5D, "movement_speed", 0.16D);
        defineDefaults("large_incomplete_form", "armor", 8.0D, "max_health", 68.0D, "jump_strength", 1.5D, "follow_range", 24.0D, "knockback_resistance", 0.8D, "movement_speed", 0.33D, "attack_damage", 17.0D);
        defineDefaults("biomass_small", "armor", 0.0D, "knockback_resistance", 0.0D, "max_health", 15.0D, "attack_damage", 0.0D, "movement_speed", 0.0D);
        defineDefaults("biomass_medium", "armor", 0.0D, "knockback_resistance", 0.0D, "max_health", 15.0D, "attack_damage", 0.0D, "movement_speed", 0.0D);
        defineDefaults("living_flesh_size0", "armor", 0.0D, "max_health", 15.0D, "knockback_resistance", 0.0D, "movement_speed", 0.4D);
        defineDefaults("living_flesh_size1", "armor", 0.0D, "max_health", 20.0D, "knockback_resistance", 0.0D, "movement_speed", 0.4D);
        defineDefaults("living_flesh_size2", "armor", 0.0D, "max_health", 25.0D, "knockback_resistance", 0.0D, "movement_speed", 0.4D);
        defineDefaults("living_flesh_size3", "armor", 0.0D, "max_health", 30.0D, "knockback_resistance", 0.0D, "movement_speed", 0.4D);
        defineDefaults("living_flesh_size4", "armor", 0.0D, "max_health", 35.0D, "knockback_resistance", 0.0D, "movement_speed", 0.4D);
        defineDefaults("stage_i_beckon", "armor", 7.0D, "max_health", 80.0D, "follow_range", 32.0D, "knockback_resistance", 1.0D, "movement_speed", 0.0D, "attack_damage", 0.0D);
        defineDefaults("stage_ii_beckon", "armor", 14.0D, "max_health", 140.0D, "follow_range", 32.0D, "knockback_resistance", 1.0D, "movement_speed", 0.0D, "attack_damage", 0.0D);
        defineDefaults("reshape_longarms", "armor", 10.0D, "max_health", 100.0D, "jump_strength", 1.5D, "follow_range", 32.0D, "knockback_resistance", 0.8D, "movement_speed", 0.3D, "attack_damage", 20.0D);
        defineDefaults("reshape_yelloweye", "armor", 5.0D, "max_health", 40.0D, "flying_speed", 0.6D, "follow_range", 48.0D, "knockback_resistance", 0.0D, "movement_speed", 0.4D, "attack_damage", 0.0D);
        defineDefaults("infested_zombie", "armor", 6.0D, "max_health", 15.0D, "follow_range", 16.0D, "knockback_resistance", 0.1D, "movement_speed", 0.25D, "attack_damage", 4.0D);
        defineDefaults("walking_zombie_head", "max_health", 4.8D, "follow_range", 16.0D, "attack_damage", 3.5D, "movement_speed", 0.28D);
        defineDefaults("infested_husk", "armor", 6.0D, "max_health", 15.0D, "follow_range", 16.0D, "knockback_resistance", 0.1D, "movement_speed", 0.25D, "attack_damage", 5.0D);
        defineDefaults("walking_husk_head", "max_health", 5.2D, "follow_range", 16.0D, "attack_damage", 3.5D, "movement_speed", 0.28D);
        defineDefaults("infested_drowned", "armor", 4.0D, "max_health", 15.0D, "follow_range", 24.0D, "knockback_resistance", 0.1D, "movement_speed", 0.29D, "attack_damage", 5.0D);
        defineDefaults("walking_drowned_head", "max_health", 4.8D, "follow_range", 16.0D, "attack_damage", 3.5D, "movement_speed", 0.28D);
        defineDefaults("infested_pillager", "armor", 5.0D, "max_health", 16.0D, "follow_range", 16.0D, "knockback_resistance", 0.2D, "movement_speed", 0.25D, "attack_damage", 4.5D);
        defineDefaults("walking_pillager_head", "knockback_resistance", 0.1D, "max_health", 4.8D, "follow_range", 16.0D, "attack_damage", 3.0D, "movement_speed", 0.28D);
        defineDefaults("infested_vindicator", "armor", 5.0D, "max_health", 16.0D, "follow_range", 16.0D, "knockback_resistance", 0.2D, "movement_speed", 0.25D, "attack_damage", 5.0D);
        defineDefaults("walking_vindicator_head", "knockback_resistance", 0.1D, "max_health", 4.8D, "follow_range", 16.0D, "attack_damage", 3.0D, "movement_speed", 0.28D);
        defineDefaults("walking_villager_head", "knockback_resistance", 0.1D, "max_health", 4.8D, "follow_range", 16.0D, "attack_damage", 3.0D, "movement_speed", 0.28D);
        defineDefaults("walking_zombie_villager_head", "knockback_resistance", 0.1D, "max_health", 4.8D, "follow_range", 16.0D, "attack_damage", 3.0D, "movement_speed", 0.28D);
        defineDefaults("infested_pig", "armor", 1.0D, "max_health", 9.0D, "follow_range", 16.0D, "knockback_resistance", 0.1D, "movement_speed", 0.27D, "attack_damage", 3.5D);
        defineDefaults("walking_pig_head", "knockback_resistance", 0.1D, "max_health", 2.7D, "follow_range", 16.0D, "attack_damage", 1.05D, "movement_speed", 0.28D);
        defineDefaults("infested_sheep", "armor", 1.3D, "max_health", 13.0D, "follow_range", 16.0D, "knockback_resistance", 0.3D, "movement_speed", 0.27D, "attack_damage", 3.5D);
        defineDefaults("walking_sheep_head", "knockback_resistance", 0.1D, "max_health", 3.9D, "follow_range", 16.0D, "attack_damage", 1.8D, "movement_speed", 0.28D);
        defineDefaults("infested_cow", "armor", 5.0D, "max_health", 18.0D, "follow_range", 16.0D, "knockback_resistance", 0.4D, "movement_speed", 0.27D, "attack_damage", 4.0D);
        defineDefaults("walking_cow_head", "knockback_resistance", 0.1D, "max_health", 5.4D, "follow_range", 16.0D, "attack_damage", 2.1D, "movement_speed", 0.28D);
        defineDefaults("infested_chicken", "armor", 1.0D, "max_health", 5.0D, "follow_range", 16.0D, "knockback_resistance", 0.1D, "movement_speed", 0.21D, "attack_damage", 1.0D);
        defineDefaults("walking_chicken_head", "knockback_resistance", 0.1D, "max_health", 2.0D, "follow_range", 16.0D, "attack_damage", 2.0D, "movement_speed", 0.21D);
        defineDefaults("walking_wolf_head", "knockback_resistance", 0.1D, "max_health", 1.2D, "follow_range", 16.0D, "attack_damage", 1.1D, "movement_speed", 0.28D);
        defineDefaults("infested_endermite", "knockback_resistance", 0.1D, "max_health", 6.0D, "follow_range", 16.0D, "attack_damage", 3.0D, "movement_speed", 0.28D);
        defineDefaults("infested_silverfish", "knockback_resistance", 0.1D, "max_health", 6.0D, "follow_range", 16.0D, "attack_damage", 3.0D, "movement_speed", 0.28D);
        defineDefaults("infested_skeleton", "armor", 2.0D, "max_health", 16.0D, "follow_range", 48.0D, "knockback_resistance", 0.05D, "movement_speed", 0.18D, "attack_damage", 0.0D);
        defineDefaults("walking_skeleton_head", "max_health", 6.0D, "follow_range", 16.0D, "attack_damage", 2.0D, "movement_speed", 0.28D);
        defineDefaults("infested_fox", "armor", 2.0D, "max_health", 8.0D, "follow_range", 16.0D, "knockback_resistance", 0.1D, "movement_speed", 0.28D, "attack_damage", 4.0D);
        defineDefaults("walking_fox_head", "knockback_resistance", 0.1D, "max_health", 1.3D, "follow_range", 16.0D, "attack_damage", 1.2D, "movement_speed", 0.28D);
        defineDefaults("infested_slime", "max_health", 6.0D, "follow_range", 24.0D, "movement_speed", 0.4D);
        defineDefaults("infested_bat", "armor", 0.0D, "max_health", 6.0D, "follow_range", 24.0D, "flying_speed", 0.4D, "attack_damage", 0.0D);
        defineDefaults("infested_spider", "armor", 2.0D, "max_health", 12.0D, "follow_range", 24.0D, "knockback_resistance", 0.0D, "movement_speed", 0.15D, "attack_damage", 4.0D);
        defineDefaults("walking_spider_head", "armor", 0.0D, "max_health", 4.0D, "follow_range", 16.0D, "knockback_resistance", 0.0D, "movement_speed", 0.15D, "attack_damage", 0.0D);
        defineDefaults("infested_villager", "armor", 5.0D, "max_health", 16.0D, "follow_range", 16.0D, "knockback_resistance", 0.2D, "movement_speed", 0.25D, "attack_damage", 4.5D);
        defineDefaults("infested_zombie_villager", "armor", 5.0D, "max_health", 16.0D, "follow_range", 16.0D, "knockback_resistance", 0.2D, "movement_speed", 0.25D, "attack_damage", 4.0D);
        defineDefaults("infested_wolf", "armor", 2.0D, "max_health", 10.0D, "follow_range", 16.0D, "knockback_resistance", 0.3D, "movement_speed", 0.28D, "attack_damage", 4.0D);
        defineDefaults("infested_enderman", "armor", 4.0D, "max_health", 32.0D, "follow_range", 32.0D, "knockback_resistance", 0.1D, "attack_speed", 1.0D, "movement_speed", 0.3D, "attack_damage", 12.0D);
        defineDefaults("walking_enderman_head", "knockback_resistance", 0.1D, "max_health", 8.0D, "follow_range", 32.0D, "attack_damage", 3.0D, "movement_speed", 0.35D);
    }

    static {
        build(BUILDER);
        SPEC = BUILDER.build();
    }

    private MobStatsConfig() {
    }

    public static void register() {
        ModLoadingContext.get().registerConfig(
                net.minecraftforge.fml.config.ModConfig.Type.COMMON,
                SPEC,
                "E-PCA/epca_mob_config.toml");
    }

    private static void defineDefaults(String name, Object... pairs) {
        Map<String, Double> values = new LinkedHashMap<>(BASE_ATTRIBUTE_DEFAULTS);
        for (int i = 0; i < pairs.length; i += 2) {
            values.put((String) pairs[i], (Double) pairs[i + 1]);
        }
        DEFAULT_ATTRIBUTES.put(name, values);
    }

    public static void build(ForgeConfigSpec.Builder builder) {
        if (MobStatRegistry.entries().isEmpty()) {
            Object ignored = org.tdddd.epca.impl.overworld.registry.ModEntities.ENTITIES;
        }
        builder.comment(ConfigLayout.section("mob_general", "Mob General")).push("mob_general");
        GRIEFING_ENABLED = builder
                .comment(ConfigLayout.value(
                        "Set to false to disable block griefing for all parasites.",
                        "  Only mobs that can break blocks have a griefing value.",
                        "  default follows this switch; true and false override it.",
                        "  breakableBlocks lists every block parasites can break. [default: true]"))
                .define("griefingEnabled", true);
        HEALTH_MULTIPLIER = builder.defineInRange("healthMultiplier", 1.0D, 0.0D, 1.0E6D);
        ARMOR_MULTIPLIER = builder.defineInRange("armorMultiplier", 1.0D, 0.0D, 1.0E6D);
        DAMAGE_MULTIPLIER = builder.defineInRange("damageMultiplier", 1.0D, 0.0D, 1.0E6D);
        SPEED_MULTIPLIER = builder.defineInRange("speedMultiplier", 1.0D, 0.0D, 1.0E6D);
        BREAKABLE_BLOCKS = builder.defineListAllowEmpty(
                "breakableBlocks", DEFAULT_BREAKABLE_BLOCKS, entry -> entry instanceof String);
        builder.pop();

        List<String> names = new ArrayList<>(MobStatRegistry.entries().keySet());
        names.sort(Comparator.comparing(ConfigLayout::displayName));
        builder.comment(ConfigLayout.section("mobStats", "Mob configuration",
                "Per-mob stats are generated for every registered EPCA living entity.",
                "  Attribute values are applied at startup; other values are read after a config reload."))
                .push("mobStats");
        for (String name : names) {
            Map<String, Double> defaults = DEFAULT_ATTRIBUTES.get(name);
            boolean parasite = PARASITE_MOBS.contains(name);
            builder.comment(ConfigLayout.mobSection(name, defaults)).push(name);

            Map<String, ForgeConfigSpec.DoubleValue> values = new LinkedHashMap<>();
            for (Map.Entry<String, Attribute> stat : ATTRIBUTES.entrySet()) {
                Double baseValue = defaults == null ? null : defaults.get(stat.getKey());
                if (baseValue == null) {
                    continue;
                }
                values.put(stat.getKey(), builder
                        .comment(ConfigLayout.value(attributeLabel(stat.getKey()) + " for "
                                + ConfigLayout.displayName(name) + ". [default: " + baseValue + "]"))
                        .defineInRange(stat.getKey(), baseValue, 0.0D, 1.0E6D));
            }

            int xp = DEFAULT_XP.getOrDefault(name, 0);
            XP_VALUES.put(name, builder
                    .comment(ConfigLayout.value("XP value. [default: " + xp + "]"))
                    .defineInRange("xpReward", xp, 0, 1000000));
            BIOMASS_VALUES.put(name, builder
                    .comment(ConfigLayout.value(
                            "Kill count required before this mob's biomass integration rule can trigger.",
                            "  -1 uses the data pack value. [default: -1]"))
                    .defineInRange("biomassValue", -1, -1, 1000000));
            LIFETIME_VALUES.put(name, builder
                    .comment(ConfigLayout.value(
                            "Fixed lifetime in ticks for biomass-spawned mobs.",
                            "  -1 keeps the current lifetime behavior. [default: -1]"))
                    .defineInRange("lifetimeTicks", -1, -1, 1000000));
            if (GRIEFING_MOBS.contains(name)) {
                GRIEFING_VALUES.put(name, builder.define("griefing", "default",
                        value -> value instanceof String state && List.of("default", "true", "false").contains(state)));
            }
            if (!parasite) {
                CAN_CONVERT_VALUES.put(name, builder
                        .comment(ConfigLayout.value("Set to false if the parasite curse cannot convert this mob. [default: true]"))
                        .define("canBeConverted", true));
            }
            BURN_IMMUNITY_VALUES.put(name, builder
                    .comment(ConfigLayout.value("Set to true if this mob ignores fire damage. [default: false]"))
                    .define("burnImmunity", false));
            DROWN_IMMUNITY_VALUES.put(name, builder
                    .comment(ConfigLayout.value("Set to true if this mob ignores drowning damage. [default: false]"))
                    .define("drownImmunity", false));
            FALL_DAMAGE_IMMUNITY_VALUES.put(name, builder
                    .comment(ConfigLayout.value("Set to true if this mob ignores fall damage. [default: false]"))
                    .define("fallDamageImmunity", false));
            if (!parasite) {
                PARA_CURSE_IMMUNITY_VALUES.put(name, builder
                        .comment(ConfigLayout.value("Set to true if this mob cannot receive the parasite curse. [default: false]"))
                        .define("paraCurseImmunity", false));
            }
            ATTRIBUTE_VALUES.put(name, values);
            builder.pop();
        }
        builder.pop();
        loadDefaults();
    }

    private static String attributeLabel(String key) {
        return switch (key) {
            case "max_health" -> "Health";
            case "attack_damage" -> "Damage";
            case "movement_speed" -> "Movement Speed";
            case "armor_toughness" -> "Armor Toughness";
            case "knockback_resistance" -> "Knockback Resistance";
            case "follow_range" -> "Follow Range";
            case "attack_knockback" -> "Attack Knockback";
            case "attack_speed" -> "Attack Speed";
            case "flying_speed" -> "Flying Speed";
            case "jump_strength" -> "Jump Strength";
            default -> ConfigLayout.displayName(key);
        };
    }

    private static synchronized void loadDefaults() {
        Map<String, StatOverride> next = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, Double>> entry : DEFAULT_ATTRIBUTES.entrySet()) {
            next.put(entry.getKey(), new StatOverride(
                    Map.copyOf(entry.getValue()),
                    DEFAULT_XP.getOrDefault(entry.getKey(), 0),
                    -1, -1, true, false, false, false, false, null));
        }
        SNAPSHOT = Map.copyOf(next);
        GRIEFING_ENABLED_SNAPSHOT = true;
        BREAKABLE_BLOCK_SNAPSHOT = defaultBreakableBlocks();
    }

    public static synchronized void refresh() {
        // Forge loads the spec only after the registry stage, but createAttributes() already calls
        // refresh() while entities are being registered. Reading values that early works in
        // production (the defaults are returned) and throws IllegalStateException in the dev
        // environment, which aborted runData/runClient/runServer. Keep the snapshot seeded by
        // loadDefaults() until ModConfigEvent arrives; epca#onModConfigChanged refreshes it then.
        if (!SPEC.isLoaded()) {
            return;
        }
        double healthMultiplier = HEALTH_MULTIPLIER == null ? 1.0D : HEALTH_MULTIPLIER.get();
        double armorMultiplier = ARMOR_MULTIPLIER == null ? 1.0D : ARMOR_MULTIPLIER.get();
        double damageMultiplier = DAMAGE_MULTIPLIER == null ? 1.0D : DAMAGE_MULTIPLIER.get();
        double speedMultiplier = SPEED_MULTIPLIER == null ? 1.0D : SPEED_MULTIPLIER.get();
        Map<String, StatOverride> next = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, ForgeConfigSpec.DoubleValue>> entry : ATTRIBUTE_VALUES.entrySet()) {
            Map<String, Double> values = new LinkedHashMap<>();
            for (Map.Entry<String, ForgeConfigSpec.DoubleValue> stat : entry.getValue().entrySet()) {
                values.put(stat.getKey(), scaledStatValue(
                        stat.getKey(), stat.getValue().get(),
                        healthMultiplier, armorMultiplier, damageMultiplier, speedMultiplier));
            }
            String name = entry.getKey();
            ForgeConfigSpec.IntValue xp = XP_VALUES.get(name);
            ForgeConfigSpec.IntValue biomass = BIOMASS_VALUES.get(name);
            ForgeConfigSpec.IntValue lifetime = LIFETIME_VALUES.get(name);
            ForgeConfigSpec.BooleanValue canConvert = CAN_CONVERT_VALUES.get(name);
            ForgeConfigSpec.BooleanValue burnImmunity = BURN_IMMUNITY_VALUES.get(name);
            ForgeConfigSpec.BooleanValue drownImmunity = DROWN_IMMUNITY_VALUES.get(name);
            ForgeConfigSpec.BooleanValue fallDamageImmunity = FALL_DAMAGE_IMMUNITY_VALUES.get(name);
            ForgeConfigSpec.BooleanValue paraCurseImmunity = PARA_CURSE_IMMUNITY_VALUES.get(name);
            ForgeConfigSpec.ConfigValue<String> griefing = GRIEFING_VALUES.get(name);
            next.put(name, new StatOverride(
                    Map.copyOf(values),
                    xp == null ? 0 : xp.get(),
                    biomass == null ? -1 : biomass.get(),
                    lifetime == null ? -1 : lifetime.get(),
                    canConvert == null || canConvert.get(),
                    burnImmunity != null && burnImmunity.get(),
                    drownImmunity != null && drownImmunity.get(),
                    fallDamageImmunity != null && fallDamageImmunity.get(),
                    paraCurseImmunity != null && paraCurseImmunity.get(),
                    parseGriefing(griefing == null ? null : griefing.get())));
        }
        SNAPSHOT = Map.copyOf(next);
        GRIEFING_ENABLED_SNAPSHOT = GRIEFING_ENABLED == null || GRIEFING_ENABLED.get();
        Set<ResourceLocation> breakable = new LinkedHashSet<>();
        for (String entry : BREAKABLE_BLOCKS == null ? DEFAULT_BREAKABLE_BLOCKS : BREAKABLE_BLOCKS.get()) {
            ResourceLocation id = ResourceLocation.tryParse(entry);
            if (id != null) {
                breakable.add(id);
            }
        }
        BREAKABLE_BLOCK_SNAPSHOT = Set.copyOf(breakable);
    }

    private static double scaledStatValue(String key, double value, double healthMultiplier,
                                          double armorMultiplier, double damageMultiplier,
                                          double speedMultiplier) {
        return switch (key) {
            case "max_health" -> value * healthMultiplier;
            case "armor" -> value * armorMultiplier;
            case "attack_damage" -> value * damageMultiplier;
            case "movement_speed", "flying_speed" -> value * speedMultiplier;
            default -> value;
        };
    }

    private static Boolean parseGriefing(String value) {
        if ("true".equalsIgnoreCase(value)) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(value)) {
            return Boolean.FALSE;
        }
        return null;
    }

    private static Set<ResourceLocation> defaultBreakableBlocks() {
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        for (String entry : DEFAULT_BREAKABLE_BLOCKS) {
            ResourceLocation id = ResourceLocation.tryParse(entry);
            if (id != null) {
                ids.add(id);
            }
        }
        return Set.copyOf(ids);
    }

    public static AttributeSupplier applyAttributes(ResourceLocation id, AttributeSupplier supplier) {
        if (id == null || !epca.MODID.equals(id.getNamespace())) {
            return supplier;
        }
        StatOverride override = SNAPSHOT.get(id.getPath());
        if (override == null || override.attributes.isEmpty()) {
            return supplier;
        }
        AttributeSupplier.Builder builder = new AttributeSupplier.Builder(supplier);
        for (Map.Entry<String, Double> stat : override.attributes.entrySet()) {
            Attribute attribute = ATTRIBUTES.get(stat.getKey());
            if (attribute != null) {
                builder.add(attribute, stat.getValue());
            }
        }
        return builder.build();
    }

    public static double getAttributeValue(Entity entity, String key, double fallback) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (id == null || !epca.MODID.equals(id.getNamespace())) {
            return fallback;
        }
        StatOverride override = SNAPSHOT.get(id.getPath());
        if (override == null) {
            return fallback;
        }
        Double value = override.attributes.get(key);
        return value == null ? fallback : value;
    }

    public static double getAttributeScale(Entity entity, String key, double fallback) {
        StatOverride override = getOverride(entity);
        if (override == null) {
            return fallback;
        }
        Double configured = override.attributes.get(key);
        if (configured == null) {
            return fallback;
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (id == null) {
            return fallback;
        }
        Map<String, Double> defaults = DEFAULT_ATTRIBUTES.get(id.getPath());
        if (defaults == null) {
            return fallback;
        }
        Double base = defaults.get(key);
        if (base == null || base == 0.0D) {
            return fallback;
        }
        return configured / base;
    }

    public static void applyXp(Entity entity) {
        if (!(entity instanceof Mob mob)) {
            return;
        }
        StatOverride override = getOverride(entity);
        if (override != null) {
            ((MobXpAccessor) mob).setXpReward(override.xpReward);
        }
    }

    public static int getBiomassValue(Entity entity) {
        StatOverride override = getOverride(entity);
        return override == null ? -1 : override.biomassValue;
    }

    public static int getBiomassValue(String entityId) {
        StatOverride override = getOverride(entityId);
        return override == null ? -1 : override.biomassValue;
    }

    public static int getLifetimeTicks(Entity entity, int fallback) {
        StatOverride override = getOverride(entity);
        if (override == null || override.lifetimeTicks < 0) {
            return fallback;
        }
        return override.lifetimeTicks;
    }

    public static boolean canConvert(Entity entity) {
        StatOverride override = getOverride(entity);
        return override == null || override.canBeConverted;
    }

    public static boolean hasDamageImmunity(Entity entity, DamageSource source) {
        StatOverride override = getOverride(entity);
        if (override == null || source == null) {
            return false;
        }
        if (override.burnImmunity && source.is(DamageTypeTags.IS_FIRE)) {
            return true;
        }
        if (override.drownImmunity && source.is(DamageTypeTags.IS_DROWNING)) {
            return true;
        }
        return override.fallDamageImmunity && source.is(DamageTypeTags.IS_FALL);
    }

    public static boolean isParaCurseImmune(Entity entity) {
        StatOverride override = getOverride(entity);
        return override != null && override.paraCurseImmunity;
    }

    public static boolean canGrief(Entity entity) {
        StatOverride override = getOverride(entity);
        if (override == null || override.griefing == null) {
            return GRIEFING_ENABLED_SNAPSHOT;
        }
        return override.griefing;
    }

    public static boolean isBreakableBlock(BlockState state) {
        if (state == null) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id != null && BREAKABLE_BLOCK_SNAPSHOT.contains(id);
    }

    private static StatOverride getOverride(Entity entity) {
        if (entity == null) {
            return null;
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (id == null || !epca.MODID.equals(id.getNamespace())) {
            return null;
        }
        return SNAPSHOT.get(id.getPath());
    }

    private static StatOverride getOverride(String entityId) {
        if (entityId == null) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(entityId);
        if (id == null || !epca.MODID.equals(id.getNamespace())) {
            return null;
        }
        return SNAPSHOT.get(id.getPath());
    }

    private static final class StatOverride {
        private final Map<String, Double> attributes;
        private final int xpReward;
        private final int biomassValue;
        private final int lifetimeTicks;
        private final boolean canBeConverted;
        private final boolean burnImmunity;
        private final boolean drownImmunity;
        private final boolean fallDamageImmunity;
        private final boolean paraCurseImmunity;
        private final Boolean griefing;

        private StatOverride(Map<String, Double> attributes, int xpReward, int biomassValue, int lifetimeTicks,
                             boolean canBeConverted, boolean burnImmunity, boolean drownImmunity,
                             boolean fallDamageImmunity, boolean paraCurseImmunity, Boolean griefing) {
            this.attributes = attributes;
            this.xpReward = xpReward;
            this.biomassValue = biomassValue;
            this.lifetimeTicks = lifetimeTicks;
            this.canBeConverted = canBeConverted;
            this.burnImmunity = burnImmunity;
            this.drownImmunity = drownImmunity;
            this.fallDamageImmunity = fallDamageImmunity;
            this.paraCurseImmunity = paraCurseImmunity;
            this.griefing = griefing;
        }
    }
}
