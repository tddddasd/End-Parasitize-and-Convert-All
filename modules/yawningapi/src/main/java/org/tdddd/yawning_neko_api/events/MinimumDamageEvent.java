package org.tdddd.yawning_neko_api.events;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;

public class MinimumDamageEvent extends Event {
   private final LivingEntity entity;
   private final DamageSource source;
   private float amount;
   private boolean canceled;

   public MinimumDamageEvent(LivingEntity entity, DamageSource source, float amount) {
      this.entity = entity;
      this.source = source;
      this.amount = Math.max(0.0F, amount);
   }

   public LivingEntity getEntity() {
      return this.entity;
   }

   public DamageSource getSource() {
      return this.source;
   }

   public float getAmount() {
      return this.amount;
   }

   public void setAmount(float amount) {
      this.amount = Math.max(0.0F, amount);
   }

   public boolean isCanceled() {
      return this.canceled;
   }

   public void setCanceled(boolean canceled) {
      this.canceled = canceled;
   }
}
