package org.tdddd.yawning_neko_api.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderLivingEvent.Post;
import net.neoforged.neoforge.client.event.RenderLivingEvent.Pre;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import org.tdddd.yawning_neko_api.data.AdaptationColorConfig;
import org.tdddd.yawning_neko_api.data.DamageAdaptation;

@EventBusSubscriber(modid = "yawning_neko_api", value = Dist.CLIENT, bus = Bus.GAME)
public final class AdaptationColorRenderer {
   private static long renderCalls = 0L;

   private AdaptationColorRenderer() {
   }

   @SubscribeEvent
   public static void onRenderPre(Pre<?, ?> event) {
      LivingEntity entity = event.getEntity();
      if (++renderCalls % 200L == 0L) {
      }

      int eventType = DamageAdaptation.getActiveAdaptationEvent(entity);
      if (eventType >= 0 && AdaptationColorConfig.applies(entity)) {
         int argb = AdaptationColorConfig.colorFor(eventType);
         if (argb != -1) {
            float alpha = (argb >> 24 & 0xFF) / 255.0F;
            RenderSystem.setShaderColor((argb >> 16 & 0xFF) / 255.0F, (argb >> 8 & 0xFF) / 255.0F, (argb & 0xFF) / 255.0F, alpha);
         }
      }
   }

   @SubscribeEvent
   public static void onRenderPost(Post<?, ?> event) {
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }
}
