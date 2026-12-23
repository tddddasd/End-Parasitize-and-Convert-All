package org.tdddd.yawning_neko_api.events;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;

public class AdaptationEffectEvent extends Event {
   private final LivingEntity entity;
   private final AdaptationEffectEvent.Type effectType;

   public AdaptationEffectEvent(LivingEntity entity, AdaptationEffectEvent.Type effectType) {
      this.entity = entity;
      this.effectType = effectType;
   }

   public LivingEntity getEntity() {
      return this.entity;
   }

   public AdaptationEffectEvent.Type getEffectType() {
      return this.effectType;
   }

   public boolean isCancelable() {
      return false;
   }

   public static enum Type {
      PARTIAL_ADAPTATION,
      FULL_ADAPTATION;
   }
}
