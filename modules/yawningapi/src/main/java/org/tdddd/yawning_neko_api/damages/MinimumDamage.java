package org.tdddd.yawning_neko_api.damages;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import org.tdddd.yawning_neko_api.data.MinDamageResistanceLoader;
import org.tdddd.yawning_neko_api.events.MinimumDamageEvent;

public final class MinimumDamage {
   private MinimumDamage() {
   }

   public static boolean apply(LivingEntity entity, DamageSource source, float rawAmount) {
      if (entity == null || source == null) {
         return false;
      } else if (entity.level().isClientSide()) {
         return false;
      } else if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
         return false;
      } else if (entity.isDeadOrDying()) {
         return false;
      } else {
         float scaled = Math.max(0.0F, rawAmount) * MinDamageResistanceLoader.multiplierFor(entity);
         MinimumDamageEvent event = new MinimumDamageEvent(entity, source, scaled);
         NeoForge.EVENT_BUS.post(event);
         if (event.isCanceled()) {
            return false;
         } else {
            float loss = Math.max(0.0F, event.getAmount());
            if (loss <= 0.0F) {
               return false;
            } else {
               float next = Math.max(0.0F, entity.getHealth() - loss);
               ((HealthDataWriter)entity).yna$setHealthData(next);
               entity.hurtDuration = 10;
               entity.hurtTime = entity.hurtDuration;
               entity.invulnerableTime = 10;
               if (next <= 0.0F) {
                  entity.die(source);
               }

               return true;
            }
         }
      }
   }
}
