package org.tdddd.yawning_neko_api.events;

import java.util.List;
import java.util.Random;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import org.tdddd.yawning_neko_api.data.EntityAttackEffectManager;
import org.tdddd.yawning_neko_api.data.EntityUpgradeManager;

public class EntityAttackEffectHandler {
   private static final Random RANDOM = new Random();

   @SubscribeEvent
   public void onEntitySpawn(EntityJoinLevelEvent event) {
      if (event.getEntity() instanceof Mob mob) {
         EntityUpgradeManager.setupEntityUpgradeLevel(mob);
      }
   }

   @SubscribeEvent
   public void onEntityAttack(LivingDamageEvent.Pre event) {
      if (event.getSource().getDirectEntity() instanceof Mob attacker) {
         LivingEntity target = event.getEntity();
         int currentLevel = EntityUpgradeManager.getEntityUpgradeLevel(attacker);
         List<EntityAttackEffectManager.AttackEffect> effects = EntityAttackEffectManager.getAttackEffects(attacker, currentLevel);
         boolean upgraded = this.attemptPreAttackLevelUp(attacker, effects);
         if (upgraded) {
            int newLevel = EntityUpgradeManager.getEntityUpgradeLevel(attacker);
            effects = EntityAttackEffectManager.getAttackEffects(attacker, newLevel);
         }

         for (EntityAttackEffectManager.AttackEffect effect : effects) {
            float roll = RANDOM.nextFloat();
            if (roll <= effect.getProbability()) {
               this.applyEffect(target, effect);
            }
         }
      }
   }

   private void applyEffect(LivingEntity target, EntityAttackEffectManager.AttackEffect effectConfig) {
      var mobEffect = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(effectConfig.getEffectId()));
      if (mobEffect.isPresent()) {
         int duration = effectConfig.getDuration();
         if (duration == -1) {
            duration = Integer.MAX_VALUE;
         }

         MobEffectInstance effectInstance = new MobEffectInstance(
            mobEffect.get(), duration, effectConfig.getAmplifier(), effectConfig.isAmbient(), effectConfig.hasVisibleParticles(), effectConfig.shouldShowIcon()
         );
         target.addEffect(effectInstance);
      }
   }

   private boolean attemptPreAttackLevelUp(Mob attacker, List<EntityAttackEffectManager.AttackEffect> effects) {
      boolean upgraded = false;
      String entityId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(attacker.getType()).toString();
      EntityUpgradeManager.UpgradeConfig config = EntityUpgradeManager.getUpgradeConfig(entityId);
      if (config == null) {
         return false;
      } else {
         for (EntityAttackEffectManager.AttackEffect effect : effects) {
            String effectId = effect.getEffectId();
            if (config.levelUpChances.containsKey(effectId)) {
               float upgradeChance = config.levelUpChances.get(effectId);
               float roll = RANDOM.nextFloat();
               if (roll <= upgradeChance) {
                  int currentEffectLevel = EntityUpgradeManager.getEffectSpecificLevel(attacker, effectId);
                  int maxEffectLevel = EntityAttackEffectManager.getMaxEffectLevel(attacker, effectId);
                  if (currentEffectLevel < maxEffectLevel) {
                     EntityUpgradeManager.increaseEffectSpecificLevel(attacker, effectId, maxEffectLevel);
                     upgraded = true;
                  }
               }
            }
         }

         return upgraded;
      }
   }
}
