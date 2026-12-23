package org.tdddd.epca.impl;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.fml.ModLoadingContext;
import org.tdddd.epca.impl.overworld.difficulty.DifficultyLevel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ModConfig {
    public static final ModConfigSpec.IntValue PARASITE_SPAWN_CAP;
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ALLOW_PARA_CURSE_LEVEL_4;
    public static final ModConfigSpec.BooleanValue PARASITE_PEACEFUL;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> PARASITE_TARGET_WHITELIST;
    private static final Set<ResourceLocation> TARGET_WHITELIST = ConcurrentHashMap.newKeySet();
    public static final ModConfigSpec.ConfigValue<List<? extends String>> PARASITE_TARGET_EXCLUSIONS;
    private static final Set<ResourceLocation> TARGET_EXCLUSIONS = ConcurrentHashMap.newKeySet();
    public static final ModConfigSpec.ConfigValue<List<? extends String>> CURSE_IMMUNE_ENTITIES;
    private static volatile Set<ResourceLocation> CURSE_IMMUNE_ENTITY_SET = Set.of();
    private static final List<String> DEFAULT_CURSE_IMMUNE_ENTITIES = List.of(
            "minecraft:area_effect_cloud",
            "minecraft:armor_stand",
            "minecraft:arrow",
            "minecraft:block_display",
            "minecraft:boat",
            "minecraft:chest_boat",
            "minecraft:chest_minecart",
            "minecraft:command_block_minecart",
            "minecraft:dragon_fireball",
            "minecraft:egg",
            "minecraft:end_crystal",
            "minecraft:ender_pearl",
            "minecraft:evoker_fangs",
            "minecraft:experience_bottle",
            "minecraft:experience_orb",
            "minecraft:eye_of_ender",
            "minecraft:falling_block",
            "minecraft:fireball",
            "minecraft:firework_rocket",
            "minecraft:fishing_bobber",
            "minecraft:furnace_minecart",
            "minecraft:glow_item_frame",
            "minecraft:hopper_minecart",
            "minecraft:interaction",
            "minecraft:item",
            "minecraft:item_display",
            "minecraft:item_frame",
            "minecraft:leash_knot",
            "minecraft:lightning_bolt",
            "minecraft:llama_spit",
            "minecraft:marker",
            "minecraft:minecart",
            "minecraft:painting",
            "minecraft:potion",
            "minecraft:shulker_bullet",
            "minecraft:small_fireball",
            "minecraft:snowball",
            "minecraft:spawner_minecart",
            "minecraft:spectral_arrow",
            "minecraft:text_display",
            "minecraft:tnt",
            "minecraft:tnt_minecart",
            "minecraft:trident",
            "minecraft:wither_skull");
    public static final ModConfigSpec.ConfigValue<List<? extends String>> PARASITE_CONVERSION_MOD_IMMUNITY_WHITELIST;
    private static final Set<String> CONVERSION_MOD_IMMUNITY_WHITELIST = ConcurrentHashMap.newKeySet();
    public static final ModConfigSpec.ConfigValue<List<? extends String>> PARASITE_MOD_PEACEFUL_PAIRS;
    private static final Map<String, Set<String>> MOD_PEACEFUL_MAP = new ConcurrentHashMap<>();
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_ENTITIES_WHITELIST;
    private static final Set<ResourceLocation> DISABLED_ENTITIES = ConcurrentHashMap.newKeySet();

    public static final ModConfigSpec.ConfigValue<List<? extends String>> INFECTABLE_MOBS_ADD;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> INFECTABLE_MOBS_REMOVE;
    private static volatile Map<ResourceLocation, String> CUSTOM_INFECTABLE_TARGETS = Map.of();
    private static volatile Set<ResourceLocation> DISABLED_INFECTABLE_MOBS = Set.of();
    private static volatile Set<String> DISABLED_INFECTABLE_NAMESPACES = Set.of();

    public static final ModConfigSpec.ConfigValue<String> DEFAULT_EXTRA_DIFFICULTY;
    public static final ModConfigSpec.BooleanValue SAFETY_DAY_ENABLED;
    public static final ModConfigSpec.BooleanValue BECKON_CORE_DEGRADE;
    public static final ModConfigSpec.IntValue SAFETY_DAY_DURATION_TICKS;

    public static final ModConfigSpec.BooleanValue BECKONS_ENABLED;
    public static final ModConfigSpec.BooleanValue BECKON_SURFACE_ONLY;
    public static final ModConfigSpec.BooleanValue BECKON_LOAD_CHUNKS;
    public static final ModConfigSpec.IntValue BECKON_CORE_STAGE_I_THRESHOLD;
    public static final ModConfigSpec.IntValue BECKON_CORE_STAGE_II_MIN_BIOMASS;
    public static final ModConfigSpec.IntValue BECKON_CORE_PLACEMENT_BIOMASS_COST;
    public static final ModConfigSpec.IntValue BECKON_PLAYER_CORE_PLACEMENT_BIOMASS_COST;
    public static final ModConfigSpec.IntValue BECKON_PLAYER_CORE_ADD_BIOMASS_COST;
    public static final ModConfigSpec.IntValue BECKON_MAX_PER_DIMENSION;
    public static final ModConfigSpec.IntValue BECKON_MAX_PER_CHUNK;
    public static final ModConfigSpec.IntValue BECKON_STAGE_I_SUMMON_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue BECKON_STAGE_I_SUMMON_LIMIT;
    public static final ModConfigSpec.IntValue BECKON_STAGE_I_SUMMON_BIOMASS_COST;
    public static final ModConfigSpec.IntValue BECKON_STAGE_I_MAX_ACTIVE_MOBS;
    public static final ModConfigSpec.IntValue BECKON_STAGE_II_SUMMON_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue BECKON_STAGE_II_SUMMON_LIMIT;
    public static final ModConfigSpec.IntValue BECKON_STAGE_II_SUMMON_BIOMASS_COST;
    public static final ModConfigSpec.IntValue BECKON_STAGE_II_MAX_ACTIVE_MOBS;
    static {
        BUILDER.comment(ConfigLayout.section("configuration_general", "General configuration",
                        "Difficulty, extra effects, and Safe Day options."))
                .push("configuration_general");

        ALLOW_PARA_CURSE_LEVEL_4 = BUILDER
                .comment(ConfigLayout.value("Allow the Para Curse to be upgraded to level IV. [default: false]"))
                .define("allowParaCurseLevel4", false);

        DEFAULT_EXTRA_DIFFICULTY = BUILDER
                .comment(ConfigLayout.value("The default extra difficulty for new worlds. Options: easy, normal, expert, master, legendary, custom. [default: normal]"))
                .define("defaultExtraDifficulty", "normal");

        SAFETY_DAY_ENABLED = BUILDER
                .comment(ConfigLayout.value("Enable Safe Day. [default: false]"))
                .define("safetyDayEnabled", false);

        SAFETY_DAY_DURATION_TICKS = BUILDER
                .comment(ConfigLayout.value("Safe day duration in game ticks. [default: 60000]"))
                .defineInRange("safetyDayDurationTicks", 60000, 1, Integer.MAX_VALUE);

        BUILDER.pop();

        BUILDER.comment(ConfigLayout.section("parasite_properties", "Parasite Properties",
                        "Whitelists and rules that control which creatures parasites attack or convert."))
                .push("parasite_properties");

        PARASITE_SPAWN_CAP = BUILDER
                .comment(ConfigLayout.value("Independent parasite natural spawn cap per 289 eligible chunks. Zero disables natural spawning. [default: 70]"))
                .defineInRange("parasiteSpawnCap", 70, 0, 1024);

        PARASITE_PEACEFUL = BUILDER
                .comment(ConfigLayout.value("Set to true if parasites should not attack or convert creatures, except entries on the target whitelist. [default: false]"))
                .define("parasitePeaceful", false);

        PARASITE_TARGET_WHITELIST = BUILDER
                .comment(ConfigLayout.value(
                        "Creatures parasites may attack while parasitePeaceful is enabled.",
                        "  Ex: \"minecraft:zombie\". [default: ]"))
                .defineList("parasiteTargetWhitelist", Collections.emptyList(),
                        entry -> entry instanceof String);

        PARASITE_TARGET_EXCLUSIONS = BUILDER
                .comment(ConfigLayout.value(
                        "Creatures parasites will never target or attack. This has the highest priority.",
                        "  Ex: \"minecraft:villager\". [default: ]"))
                .defineList("parasiteTargetExclusions", Collections.emptyList(),
                        entry -> entry instanceof String);

        CURSE_IMMUNE_ENTITIES = BUILDER
                .comment(ConfigLayout.value(
                        "Entities that cannot receive the Para Curse effect or spread it.",
                        "  This only blocks the effect; it does not change conversion rules.",
                        "  Ex: \"minecraft:boat\". [default: boats, minecarts, armor stands, projectiles, and other non-mob entities]"))
                .defineList("curseImmuneEntities", DEFAULT_CURSE_IMMUNE_ENTITIES,
                        entry -> entry instanceof String);

        PARASITE_CONVERSION_MOD_IMMUNITY_WHITELIST = BUILDER
                .comment(ConfigLayout.value(
                        "Creatures from these mod IDs are immune to parasite conversion.",
                        "  Ex: \"minecraft\". [default: ]"))
                .defineList("parasiteConversionModImmunityWhitelist", Collections.emptyList(),
                        entry -> entry instanceof String);

        PARASITE_MOD_PEACEFUL_PAIRS = BUILDER
                .comment(ConfigLayout.value(
                        "Mod IDs whose creatures do not attack each other.",
                        "  Ex: \"mod_a:mod_b\". [default: ]"))
                .defineList("parasiteModPeacefulPairs", Collections.emptyList(),
                        entry -> entry instanceof String);

        DISABLED_ENTITIES_WHITELIST = BUILDER
                .comment(ConfigLayout.value(
                        "Registered entity names whose loaded entities are removed.",
                        "  Ex: \"minecraft:zombie\". [default: ]"))
                .defineList("disabledEntitiesWhitelist", Collections.emptyList(),
                        entry -> entry instanceof String);

        INFECTABLE_MOBS_ADD = BUILDER
                .comment(ConfigLayout.value(
                        "Extra infectable mobs. Ex: \"minecraft:cow\" or",
                        "  \"minecraft:cow=epca:small_incomplete_form\".",
                        "  The first form picks a target by entity size; the second chooses one explicitly.",
                        "  Built-in infectable mobs can also be overridden here. [default: ]"))
                .defineList("infectableMobsAdd", Collections.emptyList(),
                        entry -> entry instanceof String);

        INFECTABLE_MOBS_REMOVE = BUILDER
                .comment(ConfigLayout.value(
                        "Mobs that can never be infected or converted, even with a built-in rule.",
                        "  Ex: \"minecraft:cow\", \"minecraft:*\", or just \"minecraft\" for a whole mod.",
                        "  Removal entries take priority over infectableMobsAdd. [default: ]"))
                .defineList("infectableMobsRemove", Collections.emptyList(),
                        entry -> entry instanceof String);

        BUILDER.pop();

        BUILDER.comment(ConfigLayout.section("beckon_system", "Beckon System",
                        "Spawn gates and summon limits for beckons and beckon cores."))
                .push("beckon_system");

        BECKONS_ENABLED = BUILDER
                .comment(ConfigLayout.value("Set to false to stop new beckons and stop existing beckons from summoning. [default: true]"))
                .define("beckonsEnabled", true);

        BECKON_SURFACE_ONLY = BUILDER
                .comment(ConfigLayout.value("Set to true to only spawn beckons where the position can see the sky. [default: false]"))
                .define("beckonSurfaceOnly", false);

        BECKON_LOAD_CHUNKS = BUILDER
                .comment(ConfigLayout.value("Set to false to keep beckon block scans inside already loaded chunks. [default: false]"))
                .define("beckonLoadChunks", false);

        BECKON_CORE_DEGRADE = BUILDER
                .comment(ConfigLayout.value("Set to true to let a beckon core with no biomass gain for 5 minutes degrade into a hive node. [default: true]"))
                .define("beckonCoreDegrade", true);

        BECKON_CORE_STAGE_I_THRESHOLD = BUILDER
                .comment(ConfigLayout.value("Biomass required in a beckon core before it starts generating a beckon. [default: 30]"))
                .defineInRange("beckonCoreStageIThreshold", 30, 0, 128);

        BECKON_CORE_STAGE_II_MIN_BIOMASS = BUILDER
                .comment(ConfigLayout.value(
                        "Minimum biomass at generation completion to produce a Stage II beckon.",
                        "  Keep this above the Stage I threshold. [default: 56]"))
                .defineInRange("beckonCoreStageIIMinBiomass", 56, 1, 128);

        BECKON_CORE_PLACEMENT_BIOMASS_COST = BUILDER
                .comment(ConfigLayout.value("Biomass a beckon spends to place a new beckon core. [default: 15]"))
                .defineInRange("beckonCorePlacementBiomassCost", 15, 0, 1000);

        BECKON_PLAYER_CORE_PLACEMENT_BIOMASS_COST = BUILDER
                .comment(ConfigLayout.value("Player biomass points spent to place a beckon core. [default: 15]"))
                .defineInRange("beckonPlayerCorePlacementBiomassCost", 15, 0, 1000);

        BECKON_PLAYER_CORE_ADD_BIOMASS_COST = BUILDER
                .comment(ConfigLayout.value("Player biomass points spent to add 1 biomass to a beckon core. [default: 1]"))
                .defineInRange("beckonPlayerCoreAddBiomassCost", 1, 0, 1000);

        BECKON_MAX_PER_DIMENSION = BUILDER
                .comment(ConfigLayout.value("Maximum number of living beckons per dimension. [default: 100]"))
                .defineInRange("beckonMaxPerDimension", 100, 1, Integer.MAX_VALUE);

        BECKON_MAX_PER_CHUNK = BUILDER
                .comment(ConfigLayout.value("Maximum number of living beckons per chunk. [default: 2]"))
                .defineInRange("beckonMaxPerChunk", 2, 0, 50);

        BECKON_STAGE_I_SUMMON_COOLDOWN_SECONDS = BUILDER
                .comment(ConfigLayout.value("Summoning cooldown after a Stage I beckon reaches its summon limit, in seconds. [default: 10]"))
                .defineInRange("beckonStageISummonCooldownSeconds", 10, 0, 10000);

        BECKON_STAGE_I_SUMMON_LIMIT = BUILDER
                .comment(ConfigLayout.value("Summons before a Stage I beckon cools down. Set to 0 to disable summoning. [default: 4]"))
                .defineInRange("beckonStageISummonLimit", 4, 0, 10000);

        BECKON_STAGE_I_SUMMON_BIOMASS_COST = BUILDER
                .comment(ConfigLayout.value("Biomass consumed by each Stage I summon. [default: 1]"))
                .defineInRange("beckonStageISummonBiomassCost", 1, 0, 1000);

        BECKON_STAGE_I_MAX_ACTIVE_MOBS = BUILDER
                .comment(ConfigLayout.value("Maximum number of active summon groups near a Stage I beckon.",
                        "  Each biomass and every mob it transforms into counts as one group;",
                        "  only mobs spawned by this beckon are counted. [default: 4]"))
                .defineInRange("beckonStageIMaxActiveMobs", 4, 0, 100);

        BECKON_STAGE_II_SUMMON_COOLDOWN_SECONDS = BUILDER
                .comment(ConfigLayout.value("Summoning cooldown after a Stage II beckon reaches its summon limit, in seconds. [default: 12]"))
                .defineInRange("beckonStageIISummonCooldownSeconds", 12, 0, 10000);

        BECKON_STAGE_II_SUMMON_LIMIT = BUILDER
                .comment(ConfigLayout.value("Summons before a Stage II beckon cools down. Set to 0 to disable summoning. [default: 3]"))
                .defineInRange("beckonStageIISummonLimit", 3, 0, 10000);

        BECKON_STAGE_II_SUMMON_BIOMASS_COST = BUILDER
                .comment(ConfigLayout.value("Biomass consumed by each Stage II summon. [default: 3]"))
                .defineInRange("beckonStageIISummonBiomassCost", 3, 0, 1000);

        BECKON_STAGE_II_MAX_ACTIVE_MOBS = BUILDER
                .comment(ConfigLayout.value("Maximum number of active summon groups near a Stage II beckon.",
                        "  Each biomass and every mob it transforms into counts as one group;",
                        "  only mobs spawned by this beckon are counted. [default: 9]"))
                .defineInRange("beckonStageIIMaxActiveMobs", 9, 0, 100);

        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    public static void register() {

        Path configPath = Paths.get("E-PCA", "epca_main_config.toml");
        migrateLegacyTargetExclusionKey(configPath);

        ModLoadingContext.get().getActiveContainer().registerConfig(
                net.neoforged.fml.config.ModConfig.Type.COMMON,
                SPEC,
                configPath.toString()
        );
        try {
            if (SPEC.isLoaded()) {
                refreshInfectableMobs();
                refreshCurseImmuneEntities();
            }
        } catch (IllegalStateException configNotLoadedYet) {
            epca.LOGGER.debug("[epca] Config not loaded yet, deferring refresh to ModConfigEvent");
        }
    }

    private static void migrateLegacyTargetExclusionKey(Path configPath) {
        if (!Files.isRegularFile(configPath)) {
            return;
        }
        try {
            String content = Files.readString(configPath, StandardCharsets.UTF_8);
            if (!content.contains("parasiteImmunityWhitelist")
                    || content.contains("parasiteTargetExclusions")) {
                return;
            }
            Files.writeString(configPath,
                    content.replace("parasiteImmunityWhitelist", "parasiteTargetExclusions"),
                    StandardCharsets.UTF_8);
        } catch (IOException e) {
            epca.LOGGER.warn("[epca] Could not migrate parasiteTargetExclusions config key", e);
        }
    }

    public static synchronized void refreshCurseImmuneEntities() {
        Set<ResourceLocation> entries = new HashSet<>();
        for (Object raw : CURSE_IMMUNE_ENTITIES.get()) {
            if (!(raw instanceof String text)) {
                continue;
            }
            String entry = text.trim();
            if (entry.isEmpty() || entry.startsWith("#")) {
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(entry);
            if (id == null) {
                epca.LOGGER.warn("[epca] Ignoring invalid curseImmuneEntities entry: {}", raw);
                continue;
            }
            entries.add(id);
        }
        CURSE_IMMUNE_ENTITY_SET = Set.copyOf(entries);
    }

    public static boolean isCurseImmune(Entity entity) {
        return entity != null && isCurseImmune(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    public static boolean isCurseImmune(ResourceLocation entityId) {
        return entityId != null && CURSE_IMMUNE_ENTITY_SET.contains(entityId);
    }

    public static synchronized void refreshInfectableMobs() {
        Map<ResourceLocation, String> added = new HashMap<>();
        for (String raw : INFECTABLE_MOBS_ADD.get()) {
            if (raw == null) continue;
            String entry = raw.trim();
            if (entry.isEmpty() || entry.startsWith("#")) continue;

            int separator = entry.indexOf('=');
            String sourcePart = (separator >= 0 ? entry.substring(0, separator) : entry).trim();
            String targetPart = separator >= 0 ? entry.substring(separator + 1).trim() : "";
            ResourceLocation source = ResourceLocation.tryParse(sourcePart);
            if (source == null) {
                epca.LOGGER.warn("[epca] Ignoring invalid infectableMobsAdd source: {}", raw);
                continue;
            }
            if (!targetPart.isEmpty() && ResourceLocation.tryParse(targetPart) == null) {
                epca.LOGGER.warn("[epca] Ignoring invalid infectableMobsAdd target: {}", raw);
                continue;
            }
            added.put(source, targetPart);
        }

        Set<ResourceLocation> removed = new HashSet<>();
        Set<String> removedNamespaces = new HashSet<>();
        for (String raw : INFECTABLE_MOBS_REMOVE.get()) {
            if (raw == null) continue;
            String entry = raw.trim();
            if (entry.isEmpty() || entry.startsWith("#")) continue;

            int separator = entry.indexOf(':');
            if (separator < 0) {
                String namespace = normalizeNamespace(entry);
                if (namespace != null) {
                    removedNamespaces.add(namespace);
                } else {
                    epca.LOGGER.warn("[epca] Ignoring invalid infectableMobsRemove entry: {}", raw);
                }
                continue;
            }

            String namespacePart = entry.substring(0, separator).trim();
            String pathPart = entry.substring(separator + 1).trim();
            if (pathPart.equals("*")) {
                String namespace = normalizeNamespace(namespacePart);
                if (namespace != null) {
                    removedNamespaces.add(namespace);
                } else {
                    epca.LOGGER.warn("[epca] Ignoring invalid infectableMobsRemove entry: {}", raw);
                }
                continue;
            }

            ResourceLocation source = ResourceLocation.tryParse(entry);
            if (source == null) {
                epca.LOGGER.warn("[epca] Ignoring invalid infectableMobsRemove entry: {}", raw);
                continue;
            }
            removed.add(source);
        }

        CUSTOM_INFECTABLE_TARGETS = Map.copyOf(added);
        DISABLED_INFECTABLE_MOBS = Set.copyOf(removed);
        DISABLED_INFECTABLE_NAMESPACES = Set.copyOf(removedNamespaces);
    }

    private static String normalizeNamespace(String namespace) {
        ResourceLocation probe = ResourceLocation.tryParse(namespace + ":x");
        return probe == null ? null : probe.getNamespace();
    }

    public static boolean isInfectableMobDisabled(ResourceLocation entityId) {
        if (entityId == null) return false;
        return DISABLED_INFECTABLE_MOBS.contains(entityId)
                || DISABLED_INFECTABLE_NAMESPACES.contains(entityId.getNamespace());
    }

    public static boolean isInfectableMobDisabled(LivingEntity entity) {
        return isInfectableMobDisabled(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    public static boolean hasCustomInfectableRule(ResourceLocation entityId) {
        return entityId != null && !isInfectableMobDisabled(entityId)
                && CUSTOM_INFECTABLE_TARGETS.containsKey(entityId);
    }

    public static String getCustomInfectableTarget(ResourceLocation entityId) {
        return entityId == null ? null : CUSTOM_INFECTABLE_TARGETS.get(entityId);
    }

    public static boolean isParaCurseLevel4Allowed() {
        return ALLOW_PARA_CURSE_LEVEL_4.get();
    }

    public static boolean isParasitePeaceful() {
        return PARASITE_PEACEFUL.get();
    }


    public static boolean isInTargetWhitelist(ResourceLocation entityId) {

        if (TARGET_WHITELIST.isEmpty()) {
            for (String id : PARASITE_TARGET_WHITELIST.get()) {
                try {
                    TARGET_WHITELIST.add(ResourceLocation.parse(id));
                } catch (Exception e) {

                }
            }
        }
        return TARGET_WHITELIST.contains(entityId);
    }

    public static boolean isInTargetWhitelist(LivingEntity entity) {
        return isInTargetWhitelist(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    public static boolean isParasiteTargetExcluded(ResourceLocation entityId) {

        if (TARGET_EXCLUSIONS.isEmpty()) {
            for (String id : PARASITE_TARGET_EXCLUSIONS.get()) {
                try {
                    TARGET_EXCLUSIONS.add(ResourceLocation.parse(id));
                } catch (Exception e) {

                }
            }
        }
        return TARGET_EXCLUSIONS.contains(entityId);
    }

    public static boolean isParasiteTargetExcluded(LivingEntity entity) {
        return isParasiteTargetExcluded(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    public static boolean isInConversionModImmunityWhitelist(ResourceLocation entityId) {
        if (CONVERSION_MOD_IMMUNITY_WHITELIST.isEmpty()) {
            for (String modId : PARASITE_CONVERSION_MOD_IMMUNITY_WHITELIST.get()) {
                CONVERSION_MOD_IMMUNITY_WHITELIST.add(modId);
            }
        }
        return CONVERSION_MOD_IMMUNITY_WHITELIST.contains(entityId.getNamespace());
    }

    public static boolean isInConversionModImmunityWhitelist(LivingEntity entity) {
        ResourceLocation entityId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return entityId != null && isInConversionModImmunityWhitelist(entityId);
    }

    public static boolean areModsPeaceful(LivingEntity entity1, LivingEntity entity2) {

        if (MOD_PEACEFUL_MAP.isEmpty()) {
            initModPeacefulMap();
        }

        ResourceLocation key1 = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity1.getType());
        ResourceLocation key2 = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity2.getType());

        if (key1 == null || key2 == null) {
            return false;
        }

        String mod1 = key1.getNamespace();
        String mod2 = key2.getNamespace();


        if (mod1.equals(mod2)) return false;


        Set<String> peacefulMods1 = MOD_PEACEFUL_MAP.get(mod1);
        Set<String> peacefulMods2 = MOD_PEACEFUL_MAP.get(mod2);

        return (peacefulMods1 != null && peacefulMods1.contains(mod2)) ||
                (peacefulMods2 != null && peacefulMods2.contains(mod1));
    }


    public static boolean isInDisabledEntitiesWhitelist(ResourceLocation entityId) {
        if (DISABLED_ENTITIES.isEmpty()) {
            for (String id : DISABLED_ENTITIES_WHITELIST.get()) {
                try {
                    DISABLED_ENTITIES.add(ResourceLocation.parse(id));
                } catch (Exception e) {

                }
            }
        }
        return DISABLED_ENTITIES.contains(entityId);
    }

    public static boolean isInDisabledEntitiesWhitelist(LivingEntity entity) {
        ResourceLocation entityId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return entityId != null && isInDisabledEntitiesWhitelist(entityId);
    }

    private static synchronized void initModPeacefulMap() {

        if (!MOD_PEACEFUL_MAP.isEmpty()) return;

        for (String pair : PARASITE_MOD_PEACEFUL_PAIRS.get()) {
            String[] mods = pair.split(":");
            if (mods.length != 2) continue;

            String modA = mods[0];
            String modB = mods[1];


            MOD_PEACEFUL_MAP.computeIfAbsent(modA, k -> ConcurrentHashMap.newKeySet()).add(modB);
            MOD_PEACEFUL_MAP.computeIfAbsent(modB, k -> ConcurrentHashMap.newKeySet()).add(modA);
        }
    }

    public static boolean isSafetyDayEnabled() { return SAFETY_DAY_ENABLED.get(); }
    public static int getSafetyDayDurationTicks() { return SAFETY_DAY_DURATION_TICKS.get(); }


    public static DifficultyLevel getDefaultExtraDifficulty() {
        String val = DEFAULT_EXTRA_DIFFICULTY.get().toLowerCase();
        return switch (val) {
            case "easy" -> DifficultyLevel.EASY;
            case "normal" -> DifficultyLevel.NORMAL;
            case "expert" -> DifficultyLevel.EXPERT;
            case "master" -> DifficultyLevel.MASTER;
            case "legendary" -> DifficultyLevel.LEGENDARY;
            case "custom" -> DifficultyLevel.CUSTOM;
            default -> DifficultyLevel.NORMAL;
        };
    }
}