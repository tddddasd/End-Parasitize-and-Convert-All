package org.tdddd.yawning_neko_api.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.tdddd.yawning_neko_api.damages.MinimumDamage;
import org.tdddd.yawning_neko_api.damages.ModDamageTypes;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
   @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
   private void onHurtMinimum(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
      if (source.is(ModDamageTypes.MINIMUM)) {
         cir.setReturnValue(MinimumDamage.apply((LivingEntity)(Object)this, source, amount));
      }
   }
}
