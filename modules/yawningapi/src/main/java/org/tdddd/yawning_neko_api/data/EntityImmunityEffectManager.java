package org.tdddd.yawning_neko_api.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public class EntityImmunityEffectManager implements ResourceManagerReloadListener {
   private static final Gson GSON = new GsonBuilder().create();
   private static final Map<String, List<String>> ENTITY_IMMUNITIES = new HashMap<>();
   private static final Map<TagKey<EntityType<?>>, List<String>> TAG_IMMUNITIES = new LinkedHashMap<>();

   public void onResourceManagerReload(ResourceManager resourceManager) {
      ENTITY_IMMUNITIES.clear();
      TAG_IMMUNITIES.clear();
      resourceManager.listResources("entity_immunity_effects", file -> file.getPath().endsWith(".json")).forEach((resourceLocation, resource) -> {
         try (InputStream stream = resource.open()) {
            JsonElement element = (JsonElement)GSON.fromJson(new InputStreamReader(stream), JsonElement.class);
            this.parseImmunities(element);
         } catch (Exception var8) {
            System.err.println("Failed to load entity immunity data: " + resourceLocation);
            var8.printStackTrace();
         }
      });
   }

   private void parseImmunities(JsonElement element) {
      if (element.isJsonObject()) {
         JsonObject root = element.getAsJsonObject();

         for (Entry<String, JsonElement> entry : root.entrySet()) {
            String entityId = entry.getKey();
            JsonElement value = entry.getValue();
            List<String> immunities = new ArrayList<>();
            if (value.isJsonArray()) {
               for (JsonElement e : value.getAsJsonArray()) {
                  if (e.isJsonPrimitive()) {
                     immunities.add(e.getAsString());
                  }
               }
            } else if (value.isJsonObject()) {
               JsonObject configObj = value.getAsJsonObject();
               if (configObj.has("immunities") && configObj.get("immunities").isJsonArray()) {
                  for (JsonElement ex : configObj.get("immunities").getAsJsonArray()) {
                     if (ex.isJsonPrimitive()) {
                        immunities.add(ex.getAsString());
                     }
                  }
               } else if (configObj.has("base_effects") && configObj.get("base_effects").isJsonArray()) {
                  for (JsonElement exx : configObj.get("base_effects").getAsJsonArray()) {
                     if (exx.isJsonObject()) {
                        JsonObject effectObj = exx.getAsJsonObject();
                        if (effectObj.has("effect") && effectObj.get("effect").isJsonPrimitive()) {
                           immunities.add(effectObj.get("effect").getAsString());
                        }
                     } else if (exx.isJsonPrimitive()) {
                        immunities.add(exx.getAsString());
                     } else if (exx.isJsonArray()) {
                        JsonArray arr = exx.getAsJsonArray();
                        if (arr.size() > 0 && arr.get(0).isJsonPrimitive()) {
                           immunities.add(arr.get(0).getAsString());
                        }
                     }
                  }
               }
            }

            if (!immunities.isEmpty()) {
               if (EntityKeyTagSupport.isTagKey(entityId)) {
                  TagKey<EntityType<?>> tag = EntityKeyTagSupport.parseTag(entityId);
                  if (tag != null) {
                     TAG_IMMUNITIES.put(tag, immunities);
                  }
               } else {
                  ENTITY_IMMUNITIES.put(entityId, immunities);
               }
            }
         }
      }
   }

   public static boolean isImmune(LivingEntity entity, String effectId) {
      if (entity == null) {
         return false;
      } else {
         String entityId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
         List<String> immunities = ENTITY_IMMUNITIES.get(entityId);
         if (immunities != null && immunities.contains(effectId)) {
            return true;
         } else {
            for (Entry<TagKey<EntityType<?>>, List<String>> entry : TAG_IMMUNITIES.entrySet()) {
               if (EntityKeyTagSupport.matches(entity, entry.getKey()) && entry.getValue().contains(effectId)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   public static List<String> getImmunities(Mob entity) {
      if (entity == null) {
         return Collections.emptyList();
      } else {
         String entityId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
         List<String> immunities = ENTITY_IMMUNITIES.get(entityId);
         List<String> merged = immunities == null ? new ArrayList<>() : new ArrayList<>(immunities);

         for (Entry<TagKey<EntityType<?>>, List<String>> entry : TAG_IMMUNITIES.entrySet()) {
            if (EntityKeyTagSupport.matches(entity, entry.getKey())) {
               for (String effect : entry.getValue()) {
                  if (!merged.contains(effect)) {
                     merged.add(effect);
                  }
               }
            }
         }

         return merged;
      }
   }

   public static boolean hasImmunities(Mob entity) {
      return !getImmunities(entity).isEmpty();
   }

   public static Map<String, List<String>> getAllImmunities() {
      Map<String, List<String>> all = new LinkedHashMap<>(ENTITY_IMMUNITIES);

      for (Entry<TagKey<EntityType<?>>, List<String>> entry : TAG_IMMUNITIES.entrySet()) {
         all.put("#" + entry.getKey().location(), entry.getValue());
      }

      return Collections.unmodifiableMap(all);
   }
}
