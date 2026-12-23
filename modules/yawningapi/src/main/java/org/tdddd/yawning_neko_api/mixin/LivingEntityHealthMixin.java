package org.tdddd.yawning_neko_api.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.tdddd.yawning_neko_api.damages.HealthDataWriter;

@Mixin(LivingEntity.class)
public abstract class LivingEntityHealthMixin implements HealthDataWriter {
   @Shadow
   private static EntityDataAccessor<Float> DATA_HEALTH_ID;

   @Override
   public void yna$setHealthData(float value) {
      LivingEntity self = (LivingEntity)(Object)this;
      float clamped = Mth.clamp(value, 0.0F, self.getMaxHealth());
      self.getEntityData().set(DATA_HEALTH_ID, clamped);
   }
}
