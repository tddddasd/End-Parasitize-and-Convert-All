package me.ichun.mods.mobdismemberment.common;

import me.ichun.mods.mobdismemberment.client.ClientEvents;
import me.ichun.mods.mobdismemberment.common.core.Config;
import me.ichun.mods.mobdismemberment.common.entity.EntityGib;
import me.ichun.mods.mobdismemberment.common.network.DismemberPacket;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

@Mod("epca_dismemberment")
public class MobDismemberment {
   public static final String MOD_ID = "epca_dismemberment";
   public static final String MOD_NAME = "EPCA Dismemberment";
   public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE, "epca_dismemberment");
   public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE, "epca_dismemberment");
   public static final DeferredHolder<EntityType<?>, EntityType<EntityGib>> GIB_ENTITY = ENTITY_TYPES.register(
      "gib",
      () -> Builder.<EntityGib>of(EntityGib::new, MobCategory.MISC)
         .sized(0.5F, 0.5F)
         .clientTrackingRange(64)
         .updateInterval(1)
         .noSave()
         .noSummon()
         .build(ResourceLocation.fromNamespaceAndPath("epca_dismemberment", "gib").toString())
   );
   public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, SimpleParticleType> BLOOD_PARTICLE = PARTICLE_TYPES.register("blood", () -> new SimpleParticleType(false));
   public static int clientTicks = 0;

   public MobDismemberment(IEventBus modEventBus) {
      ENTITY_TYPES.register(modEventBus);
      PARTICLE_TYPES.register(modEventBus);
      ModLoadingContext.get().getActiveContainer().registerConfig(Type.CLIENT, Config.SPEC);
      modEventBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) ->
         event.registrar("2").playToClient(DismemberPacket.TYPE, DismemberPacket.CODEC, DismemberPacket::handle));
      if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) ClientEvents.init();
   }

   public static void trigger(LivingEntity entity) {
      if (entity != null && !entity.level().isClientSide) {
         PacketDistributor.sendToPlayersTrackingEntity(entity, new DismemberPacket(entity.getId()));
      }
   }

   public static void triggerClient(LivingEntity entity) {
      if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) ClientEvents.dismember(entity);
   }
}
