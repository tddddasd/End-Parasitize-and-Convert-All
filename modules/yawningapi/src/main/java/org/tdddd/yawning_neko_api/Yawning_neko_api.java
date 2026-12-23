package org.tdddd.yawning_neko_api;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import org.tdddd.yawning_neko_api.client.AdaptationColorRenderer;
import org.tdddd.yawning_neko_api.client.AdaptationHurtFlashSuppressor;
import org.tdddd.yawning_neko_api.data.EntityAttackEffectManager;
import org.tdddd.yawning_neko_api.data.EntityImmunityEffectManager;
import org.tdddd.yawning_neko_api.data.EntityUpgradeManager;
import org.tdddd.yawning_neko_api.data.MinimumDamageManager;
import org.tdddd.yawning_neko_api.events.EntityAttackEffectHandler;
import org.tdddd.yawning_neko_api.network.ModNetwork;

@Mod("yawning_neko_api")
public class Yawning_neko_api {
   public static final String MODID = "yawning_neko_api";
   private static final MinimumDamageManager MIN_DAMAGE_MANAGER = new MinimumDamageManager();

   public Yawning_neko_api(IEventBus modEventBus) {
      IEventBus forgeBus = NeoForge.EVENT_BUS;
      org.tdddd.yawning_neko_api.data.YawningAttachments.register(modEventBus);
      modEventBus.addListener(ModNetwork::register);
      NeoForge.EVENT_BUS.register(this);
      if (FMLEnvironment.dist.isClient()) {
         forgeBus.addListener(AdaptationHurtFlashSuppressor::onClientTick);
      }

      if (FMLEnvironment.dist.isClient()) {
         forgeBus.addListener(AdaptationColorRenderer::onRenderPre);
         forgeBus.addListener(AdaptationColorRenderer::onRenderPost);
      }

      NeoForge.EVENT_BUS.register(new EntityAttackEffectHandler());
   }



   @SubscribeEvent
   public void onAddReloadListeners(AddReloadListenerEvent event) {
      event.addListener(MIN_DAMAGE_MANAGER);
      event.addListener(new EntityAttackEffectManager());
      event.addListener(new EntityUpgradeManager());
      event.addListener(new EntityImmunityEffectManager());
   }
}
