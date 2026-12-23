package org.tdddd.yawning_neko_api.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class MinDamageResistanceLoader implements ResourceManagerReloadListener {
   public static final float DEFAULT_MULTIPLIER = 1.0F;
   private static final Logger LOGGER = LogManager.getLogger("yawning_neko_api/min_damage_resistance");
   private static final String DIRECTORY = "min_damage_resistance";
   private static final Gson GSON = new Gson();
   private static volatile Map<ResourceLocation, Float> multipliers = Map.of();

   public void onResourceManagerReload(ResourceManager resourceManager) {
      Map<ResourceLocation, Float> loaded = new HashMap<>();
      Map<ResourceLocation, Resource> files = resourceManager.listResources("min_damage_resistance", path -> path.getPath().endsWith(".json"));

      for (Entry<ResourceLocation, Resource> entry : files.entrySet()) {
         try (Reader reader = entry.getValue().openAsReader()) {
            JsonElement root = (JsonElement)GSON.fromJson(reader, JsonElement.class);
            if (root != null && root.isJsonObject()) {
               JsonObject object = root.getAsJsonObject();

               for (Entry<String, JsonElement> pair : object.entrySet()) {
                  ResourceLocation entityId = ResourceLocation.tryParse(pair.getKey());
                  if (entityId != null && pair.getValue().isJsonPrimitive() && pair.getValue().getAsJsonPrimitive().isNumber()) {
                     float value = Mth.clamp(pair.getValue().getAsFloat(), 0.0F, Float.MAX_VALUE);
                     loaded.put(entityId, value);
                  }
               }
            }
         } catch (Exception var15) {
            LOGGER.warn("Failed to read min_damage_resistance file {}: {}", entry.getKey(), var15.toString());
         }
      }

      multipliers = Map.copyOf(loaded);
      LOGGER.info("Loaded {} min damage resistance entries", loaded.size());
   }

   public static float multiplierFor(LivingEntity entity) {
      if (entity == null) {
         return 1.0F;
      } else {
         ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
         if (id == null) {
            return 1.0F;
         } else {
            Float value = multipliers.get(id);
            return value == null ? 1.0F : value;
         }
      }
   }

   public static void setMultipliers(Map<ResourceLocation, Float> values) {
      multipliers = Map.copyOf(values);
   }

   public static Optional<Float> configured(ResourceLocation entityId) {
      return Optional.ofNullable(multipliers.get(entityId));
   }
}
