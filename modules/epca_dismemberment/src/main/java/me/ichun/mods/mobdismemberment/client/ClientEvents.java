package me.ichun.mods.mobdismemberment.client;

import me.ichun.mods.mobdismemberment.client.core.EventHandlerClient;
import me.ichun.mods.mobdismemberment.client.particle.BloodParticleProvider;
import me.ichun.mods.mobdismemberment.client.render.GibRenderer;
import me.ichun.mods.mobdismemberment.client.render.RenderGib;
import me.ichun.mods.mobdismemberment.common.MobDismemberment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "epca_dismemberment", value = Dist.CLIENT, bus = Bus.MOD)
public final class ClientEvents {
   private static EventHandlerClient handler;

   private ClientEvents() {
   }

   public static void init() {
   }

   @SubscribeEvent
   public static void clientSetup(FMLClientSetupEvent event) {
      handler = new EventHandlerClient();
      NeoForge.EVENT_BUS.register(handler);
      NeoForge.EVENT_BUS.register(GibRenderer.class);
   }

   @SubscribeEvent
   public static void registerRenderers(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)MobDismemberment.GIB_ENTITY.get(), RenderGib::new);
   }

   @SubscribeEvent
   public static void registerParticles(RegisterParticleProvidersEvent event) {
      event.registerSpriteSet((ParticleType)MobDismemberment.BLOOD_PARTICLE.get(), BloodParticleProvider::new);
   }

   public static void dismember(LivingEntity entity) {
      if (handler == null) {
         clientSetup(null);
      }

      handler.dismemberEntity(entity);
   }

   public static void dismemberById(int entityId) {
      if (Minecraft.getInstance().level != null) {
         if (Minecraft.getInstance().level.getEntity(entityId) instanceof LivingEntity living) {
            dismember(living);
         }
      }
   }
}
