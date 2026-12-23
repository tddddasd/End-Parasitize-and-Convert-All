package org.tdddd.yawning_neko_api.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import org.tdddd.yawning_neko_api.data.AdaptationColorConfig;
import org.tdddd.yawning_neko_api.data.DamageAdaptation;

@OnlyIn(Dist.CLIENT)
public final class AdaptationHurtFlashSuppressor {
   private AdaptationHurtFlashSuppressor() {
   }

   @SubscribeEvent
   public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
      if (true) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof LivingEntity living
                  && living.hurtTime > 0
                  && AdaptationColorConfig.applies(living)
                  && DamageAdaptation.getActiveAdaptationEvent(living) >= 0) {
                  living.hurtTime = 0;
                  living.hurtDuration = 0;
               }
            }
         }
      }
   }
}
