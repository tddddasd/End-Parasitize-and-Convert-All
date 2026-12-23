package org.tdddd.yawning_neko_api.data;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class EntityKeyTagSupport {
   private EntityKeyTagSupport() {
   }

   public static boolean isTagKey(String key) {
      return key != null && key.length() > 1 && key.charAt(0) == '#';
   }

   public static TagKey<EntityType<?>> parseTag(String key) {
      if (!isTagKey(key)) {
         return null;
      } else {
         ResourceLocation location = ResourceLocation.tryParse(key.substring(1));
         return location == null ? null : TagKey.create(Registries.ENTITY_TYPE, location);
      }
   }

   public static boolean matches(Entity entity, TagKey<EntityType<?>> tag) {
      return entity != null && tag != null && entity.getType().is(tag);
   }
}
