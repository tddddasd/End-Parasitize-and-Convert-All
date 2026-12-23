package org.tdddd.yawning_neko_api.events;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.tdddd.yawning_neko_api.damages.MinimumDamage;
import org.tdddd.yawning_neko_api.data.MinimumDamageManager;

@EventBusSubscriber
public class MinimumDamageEventHandler {
   @SubscribeEvent(priority = EventPriority.HIGH)
   public static void onLivingAttack(LivingIncomingDamageEvent event) {
      LivingEntity target = event.getEntity();
      DamageSource source = event.getSource();
      LivingEntity attacker = getAttacker(source.getEntity());
      if (attacker != null) {
         if (!(target instanceof Player player && (player.isCreative() || player.isSpectator()))) {
            MinimumDamageManager manager = MinimumDamageManager.getInstance();
            if (manager != null) {
               float minDamage = manager.getMinDamage(attacker);
               if (!(minDamage <= 0.0F)) {
                  MinimumDamage.apply(target, source, minDamage);
               }
            }
         }
      }
   }

   private static LivingEntity getAttacker(Entity entity) {
      if (entity instanceof LivingEntity living) {
         return living;
      } else {
         return entity instanceof Projectile projectile && projectile.getOwner() instanceof LivingEntity owner ? owner : null;
      }
   }
}
