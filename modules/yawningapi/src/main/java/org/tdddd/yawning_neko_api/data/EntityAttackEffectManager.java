package org.tdddd.yawning_neko_api.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

public class EntityAttackEffectManager implements ResourceManagerReloadListener {
   private static final Gson GSON = new GsonBuilder().create();
   private static final Map<String, EntityAttackEffectManager.EntityAttackConfig> ENTITY_ATTACK_CONFIGS = new HashMap<>();
   private static final Map<TagKey<EntityType<?>>, EntityAttackEffectManager.EntityAttackConfig> TAG_ATTACK_CONFIGS = new LinkedHashMap<>();
   private static final Map<String, Map<String, Integer>> EFFECT_LEVEL_CACHE = new HashMap<>();

   public void onResourceManagerReload(ResourceManager resourceManager) {
      ENTITY_ATTACK_CONFIGS.clear();
      TAG_ATTACK_CONFIGS.clear();
      EFFECT_LEVEL_CACHE.clear();
      resourceManager.listResources("entity_attack_effects", file -> file.getPath().endsWith(".json")).forEach((resourceLocation, resource) -> {
         try (InputStream stream = resource.open()) {
            JsonObject json = (JsonObject)GSON.fromJson(new InputStreamReader(stream), JsonObject.class);
            this.parseAttackConfig(json);
         } catch (Exception var8) {
            System.err.println("Failed to load entity attack effect data: " + resourceLocation);
            var8.printStackTrace();
         }
      });
   }

   private void parseAttackConfig(JsonObject json) {
      for (Entry<String, JsonElement> entry : json.entrySet()) {
         String entityId = entry.getKey();
         JsonElement configElement = entry.getValue();
         if (configElement.isJsonObject()) {
            JsonObject configObj = configElement.getAsJsonObject();
            List<EntityAttackEffectManager.AttackEffect> baseEffects = new ArrayList<>();
            if (configObj.has("base_effects") && configObj.get("base_effects").isJsonArray()) {
               for (JsonElement effectElement : configObj.get("base_effects").getAsJsonArray()) {
                  if (effectElement.isJsonObject()) {
                     JsonObject effectObj = effectElement.getAsJsonObject();
                     EntityAttackEffectManager.AttackEffect effect = new EntityAttackEffectManager.AttackEffect(
                        effectObj.get("effect").getAsString(),
                        effectObj.get("duration").getAsInt(),
                        effectObj.get("amplifier").getAsInt(),
                        effectObj.get("ambient").getAsBoolean(),
                        effectObj.has("visibleParticles") ? effectObj.get("visibleParticles").getAsBoolean() : true,
                        effectObj.has("showIcon") ? effectObj.get("showIcon").getAsBoolean() : true,
                        effectObj.has("probability") ? effectObj.get("probability").getAsFloat() : 1.0F
                     );
                     baseEffects.add(effect);
                  } else if (effectElement.isJsonArray()) {
                     JsonArray effectArray = effectElement.getAsJsonArray();
                     if (effectArray.size() >= 6) {
                        EntityAttackEffectManager.AttackEffect effect = new EntityAttackEffectManager.AttackEffect(
                           effectArray.get(0).getAsString(),
                           effectArray.get(1).getAsInt(),
                           effectArray.get(2).getAsInt(),
                           effectArray.get(3).getAsBoolean(),
                           effectArray.get(4).getAsBoolean(),
                           effectArray.get(5).getAsBoolean(),
                           effectArray.size() > 6 ? effectArray.get(6).getAsFloat() : 1.0F
                        );
                        baseEffects.add(effect);
                     }
                  }
               }
            }

            List<EntityAttackEffectManager.EffectUpgrade> upgrades = new ArrayList<>();
            if (configObj.has("upgrades") && configObj.get("upgrades").isJsonArray()) {
               for (JsonElement upgradeElement : configObj.get("upgrades").getAsJsonArray()) {
                  if (upgradeElement.isJsonObject()) {
                     JsonObject upgradeObj = upgradeElement.getAsJsonObject();
                     String effectFilter = upgradeObj.has("effect_filter") ? upgradeObj.get("effect_filter").getAsString() : null;
                     Integer maxLevel = upgradeObj.has("max_level") ? upgradeObj.get("max_level").getAsInt() : null;
                     EntityAttackEffectManager.EffectUpgrade upgrade = new EntityAttackEffectManager.EffectUpgrade(
                        upgradeObj.get("level").getAsInt(),
                        upgradeObj.has("probability_multiplier") ? upgradeObj.get("probability_multiplier").getAsFloat() : 1.0F,
                        upgradeObj.has("level_adjust") ? upgradeObj.get("level_adjust").getAsInt() : 0,
                        upgradeObj.has("duration_multiplier") ? upgradeObj.get("duration_multiplier").getAsFloat() : 1.0F,
                        effectFilter,
                        maxLevel
                     );
                     upgrades.add(upgrade);
                  }
               }
            }

            EntityAttackEffectManager.EntityAttackConfig config = new EntityAttackEffectManager.EntityAttackConfig(baseEffects, upgrades);
            if (EntityKeyTagSupport.isTagKey(entityId)) {
               TagKey<EntityType<?>> tag = EntityKeyTagSupport.parseTag(entityId);
               if (tag != null) {
                  TAG_ATTACK_CONFIGS.put(tag, config);
               }
            } else {
               ENTITY_ATTACK_CONFIGS.put(entityId, config);
            }
         }
      }
   }

   public static int getCachedEffectLevel(String entityId, String effectId) {
      return EFFECT_LEVEL_CACHE.getOrDefault(entityId, new HashMap<>()).getOrDefault(effectId, 0);
   }

   public static void setCachedEffectLevel(String entityId, String effectId, int level) {
      EFFECT_LEVEL_CACHE.computeIfAbsent(entityId, k -> new HashMap<>()).put(effectId, level);
   }

   public static void clearEntityCache(String entityId) {
      EFFECT_LEVEL_CACHE.remove(entityId);
   }

   private static EntityAttackEffectManager.EntityAttackConfig configFor(EntityType<?> type) {
      if (type == null) {
         return null;
      } else {
         String entityId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
         EntityAttackEffectManager.EntityAttackConfig exact = ENTITY_ATTACK_CONFIGS.get(entityId);
         if (exact != null) {
            return exact;
         } else {
            for (Entry<TagKey<EntityType<?>>, EntityAttackEffectManager.EntityAttackConfig> entry : TAG_ATTACK_CONFIGS.entrySet()) {
               if (type.is(entry.getKey())) {
                  return entry.getValue();
               }
            }

            return null;
         }
      }
   }

   public static int getMaxUpgradeLevel(Mob entity) {
      EntityAttackEffectManager.EntityAttackConfig config = configFor(entity.getType());
      return config != null ? config.getMaxUpgradeLevel() : 0;
   }

   public static int getMaxEffectLevel(Mob entity, String effectId) {
      EntityAttackEffectManager.EntityAttackConfig config = configFor(entity.getType());
      return config != null ? config.getMaxEffectLevel(effectId) : 0;
   }

   public static List<EntityAttackEffectManager.AttackEffect> getAttackEffects(Mob entity, int upgradeLevel) {
      String entityId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
      EntityAttackEffectManager.EntityAttackConfig config = configFor(entity.getType());
      return (List<EntityAttackEffectManager.AttackEffect>)(config == null ? new ArrayList<>() : config.getEffectsForLevel(upgradeLevel, entityId));
   }

   public static List<EntityAttackEffectManager.AttackEffect> getAttackEffects(String entityId, int upgradeLevel) {
      EntityAttackEffectManager.EntityAttackConfig config = ENTITY_ATTACK_CONFIGS.get(entityId);
      return (List<EntityAttackEffectManager.AttackEffect>)(config == null ? new ArrayList<>() : config.getEffectsForLevel(upgradeLevel, entityId));
   }

   public static List<EntityAttackEffectManager.AttackEffect> getBaseAttackEffects(Mob entity) {
      EntityAttackEffectManager.EntityAttackConfig config = configFor(entity.getType());
      return (List<EntityAttackEffectManager.AttackEffect>)(config != null ? config.getBaseEffects() : new ArrayList<>());
   }

   public static boolean hasAttackEffects(Mob entity) {
      return configFor(entity.getType()) != null;
   }

   public static Map<String, EntityAttackEffectManager.EntityAttackConfig> getAllAttackConfigs() {
      Map<String, EntityAttackEffectManager.EntityAttackConfig> all = new LinkedHashMap<>(ENTITY_ATTACK_CONFIGS);

      for (Entry<TagKey<EntityType<?>>, EntityAttackEffectManager.EntityAttackConfig> entry : TAG_ATTACK_CONFIGS.entrySet()) {
         all.put("#" + entry.getKey().location(), entry.getValue());
      }

      return all;
   }

   public static class AttackEffect {
      private final String effectId;
      private final int duration;
      private final int amplifier;
      private final boolean ambient;
      private final boolean visibleParticles;
      private final boolean showIcon;
      private final float probability;

      public AttackEffect(String effectId, int duration, int amplifier, boolean ambient, boolean visibleParticles, boolean showIcon) {
         this(effectId, duration, amplifier, ambient, visibleParticles, showIcon, 1.0F);
      }

      public AttackEffect(String effectId, int duration, int amplifier, boolean ambient, boolean visibleParticles, boolean showIcon, float probability) {
         this.effectId = effectId;
         this.duration = duration;
         this.amplifier = amplifier;
         this.ambient = ambient;
         this.visibleParticles = visibleParticles;
         this.showIcon = showIcon;
         this.probability = probability;
      }

      public String getEffectId() {
         return this.effectId;
      }

      public int getDuration() {
         return this.duration;
      }

      public int getAmplifier() {
         return this.amplifier;
      }

      public boolean isAmbient() {
         return this.ambient;
      }

      public boolean hasVisibleParticles() {
         return this.visibleParticles;
      }

      public boolean shouldShowIcon() {
         return this.showIcon;
      }

      public float getProbability() {
         return this.probability;
      }

      public EntityAttackEffectManager.AttackEffect applyUpgrade(EntityAttackEffectManager.EffectUpgrade upgrade) {
         if (!upgrade.appliesToEffect(this.effectId)) {
            return this;
         } else {
            int newDuration = (int)(this.duration * upgrade.durationMultiplier);
            int newAmplifier = this.amplifier + upgrade.levelAdjust;
            if (upgrade.maxLevel != null && newAmplifier > upgrade.maxLevel) {
               newAmplifier = upgrade.maxLevel;
            }

            float newProbability = this.probability * upgrade.probabilityMultiplier;
            return new EntityAttackEffectManager.AttackEffect(
               this.effectId, newDuration, newAmplifier, this.ambient, this.visibleParticles, this.showIcon, Math.min(newProbability, 1.0F)
            );
         }
      }
   }

   public static class EffectUpgrade {
      public final int level;
      public final float probabilityMultiplier;
      public final int levelAdjust;
      public final float durationMultiplier;
      public final String effectFilter;
      public final Integer maxLevel;

      public EffectUpgrade(int level, float probabilityMultiplier, int levelAdjust, float durationMultiplier, String effectFilter, Integer maxLevel) {
         this.level = level;
         this.probabilityMultiplier = probabilityMultiplier;
         this.levelAdjust = levelAdjust;
         this.durationMultiplier = durationMultiplier;
         this.effectFilter = effectFilter;
         this.maxLevel = maxLevel;
      }

      public boolean appliesToEffect(String effectId) {
         return this.effectFilter == null || this.effectFilter.equals(effectId);
      }
   }

   public static class EntityAttackConfig {
      private final List<EntityAttackEffectManager.AttackEffect> baseEffects;
      private final List<EntityAttackEffectManager.EffectUpgrade> upgrades;

      public EntityAttackConfig(List<EntityAttackEffectManager.AttackEffect> baseEffects, List<EntityAttackEffectManager.EffectUpgrade> upgrades) {
         this.baseEffects = baseEffects;
         this.upgrades = upgrades;
      }

      public List<EntityAttackEffectManager.AttackEffect> getEffectsForLevel(int upgradeLevel, String entityId) {
         List<EntityAttackEffectManager.AttackEffect> result = new ArrayList<>();

         for (EntityAttackEffectManager.AttackEffect baseEffect : this.baseEffects) {
            EntityAttackEffectManager.AttackEffect upgradedEffect = baseEffect;
            String effectId = baseEffect.getEffectId();
            int effectiveLevel = EntityAttackEffectManager.getCachedEffectLevel(entityId, effectId);
            if (effectiveLevel == 0) {
               effectiveLevel = upgradeLevel;
               EntityAttackEffectManager.setCachedEffectLevel(entityId, effectId, upgradeLevel);
            }

            for (EntityAttackEffectManager.EffectUpgrade upgrade : this.upgrades) {
               if (upgrade.level <= effectiveLevel && upgrade.appliesToEffect(effectId)) {
                  upgradedEffect = upgradedEffect.applyUpgrade(upgrade);
               }
            }

            result.add(upgradedEffect);
         }

         return result;
      }

      public static List<EntityAttackEffectManager.AttackEffect> getAttackEffects(Mob entity, int upgradeLevel) {
         String entityId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
         EntityAttackEffectManager.EntityAttackConfig config = EntityAttackEffectManager.ENTITY_ATTACK_CONFIGS.get(entityId);
         return (List<EntityAttackEffectManager.AttackEffect>)(config == null ? new ArrayList<>() : config.getEffectsForLevel(upgradeLevel, entityId));
      }

      public List<EntityAttackEffectManager.AttackEffect> getBaseEffects() {
         return new ArrayList<>(this.baseEffects);
      }

      public int getMaxUpgradeLevel() {
         return this.upgrades.stream().mapToInt(upgrade -> upgrade.level).max().orElse(0);
      }

      public int getMaxEffectLevel(String effectId) {
         return this.upgrades
            .stream()
            .filter(upgrade -> upgrade.appliesToEffect(effectId) && upgrade.maxLevel != null)
            .mapToInt(upgrade -> upgrade.maxLevel)
            .max()
            .orElse(0);
      }
   }
}
