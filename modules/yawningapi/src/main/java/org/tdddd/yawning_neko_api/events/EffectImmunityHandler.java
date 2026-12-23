package org.tdddd.yawning_neko_api.events;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result;
import net.neoforged.fml.common.EventBusSubscriber;
import org.tdddd.yawning_neko_api.data.EntityImmunityEffectManager;

@EventBusSubscriber(modid = "yawning_neko_api")
public class EffectImmunityHandler {
   @SubscribeEvent
   public static void onEffectApplicable(Applicable event) {
      LivingEntity entity = event.getEntity();
      if (!entity.level().isClientSide) {
         MobEffectInstance effectInstance = event.getEffectInstance();
         if (effectInstance != null) {
            String effectId = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(effectInstance.getEffect().value()).toString();
            if (EntityImmunityEffectManager.isImmune(entity, effectId)) {
               event.setResult(Result.DO_NOT_APPLY);
            }
         }
      }
   }
}
