package org.tdddd.yawning_neko_api.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.tdddd.yawning_neko_api.data.DamageAdaptation;

public final class AdaptationClientSync {
   private AdaptationClientSync() {
   }

   public static void apply(int entityId, int eventType) {
      Minecraft mc = Minecraft.getInstance();
      DamageAdaptation.updateClientAdaptationEventById(entityId, eventType, mc.level);
      if (mc.level != null) {
         if (mc.level.getEntity(entityId) instanceof LivingEntity living) {
            DamageAdaptation.updateClientAdaptationEvent(living, eventType);
         }
      }
   }
}
