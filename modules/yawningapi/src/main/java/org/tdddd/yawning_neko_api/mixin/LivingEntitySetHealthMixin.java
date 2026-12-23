package org.tdddd.yawning_neko_api.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.tdddd.yawning_neko_api.data.MinDamageResistanceLoader;

@Mixin(LivingEntity.class)
public abstract class LivingEntitySetHealthMixin {
   @ModifyVariable(method = "setHealth", at = @At("HEAD"), argsOnly = true)
   private float yna$scaleSetHealthLoss(float health) {
      LivingEntity self = (LivingEntity)(Object)this;
      float current = self.getHealth();
      if (health >= current) {
         return health;
      } else {
         float multiplier = MinDamageResistanceLoader.multiplierFor(self);
         if (multiplier == 1.0F) {
            return health;
         } else {
            float loss = current - health;
            return current - loss * multiplier;
         }
      }
   }
}
