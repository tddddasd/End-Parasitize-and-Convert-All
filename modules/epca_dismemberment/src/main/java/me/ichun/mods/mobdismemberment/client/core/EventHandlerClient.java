package me.ichun.mods.mobdismemberment.client.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Random;
import me.ichun.mods.mobdismemberment.client.helper.ModelHelper;
import me.ichun.mods.mobdismemberment.client.render.GibRenderer;
import me.ichun.mods.mobdismemberment.common.MobDismemberment;
import me.ichun.mods.mobdismemberment.common.core.Config;
import me.ichun.mods.mobdismemberment.common.core.DismemberSettings;
import me.ichun.mods.mobdismemberment.common.entity.GibPart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.neoforged.bus.api.SubscribeEvent;

public class EventHandlerClient {
   public HashMap<LivingEntity, Integer> dismemberTimeout = new HashMap<>();
   public HashMap<Entity, Integer> exploTime = new HashMap<>();
   public ArrayList<Entity> explosionSources = new ArrayList<>();

   @SubscribeEvent
   public void onClientConnection(LoggingIn event) {
      this.exploTime.clear();
      this.dismemberTimeout.clear();
      this.explosionSources.clear();
   }

   @SubscribeEvent
   public void worldTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
      if (Minecraft.getInstance().level != null) {
         MobDismemberment.clientTicks++;
         if (!Minecraft.getInstance().isPaused()) {
         }
      }
   }

   public void dismemberEntity(LivingEntity entity) {
      if (entity.level() instanceof ClientLevel level) {
         this.dismember(level, entity, null);
      }
   }

   public boolean dismember(ClientLevel world, LivingEntity living, Entity explo) {
      if (living.isBaby()) {
         return false;
      } else {
         ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(living.getType());
         if (id != null && id.getPath().contains("infested_slime")) {
            return false;
         } else {
            List<GibPart> parts = ModelHelper.extractModelParts(living);
            if (parts.isEmpty()) {
               return false;
            } else {
               int pieceCount = DismemberSettings.resolvePieceCount(parts.size());
               if (pieceCount <= 0) {
                  return false;
               } else {
                  Collections.shuffle(parts, new Random(living.getRandom().nextLong()));
                  if (pieceCount != parts.size()) {
                     List<GibPart> burst = new ArrayList<>(pieceCount);

                     for (int i = 0; i < pieceCount; i++) {
                        burst.add(parts.get(i % parts.size()));
                     }

                     parts = burst;
                  }

                  GibRenderer.add(world, living, parts, explo);
                  if ((Boolean)Config.BLOOD.get()) {
                     int count = 8;
                     SimpleParticleType bleeding = epcaBleedingParticle();

                     for (int k = 0; k < count; k++) {
                        float spread = 0.12F;
                        double mX = -Mth.sin(living.getYRot() / 180.0F * (float) Math.PI)
                           * Mth.cos(living.getXRot() / 180.0F * (float) Math.PI)
                           * spread;
                        double mZ = Mth.cos(living.getYRot() / 180.0F * (float) Math.PI)
                           * Mth.cos(living.getXRot() / 180.0F * (float) Math.PI)
                           * spread;
                        double mY = -Mth.sin(living.getXRot() / 180.0F * (float) Math.PI) * spread + 0.08F;
                        float angle = living.getRandom().nextFloat() * (float) Math.PI * 2.0F;
                        float velocity = living.getRandom().nextFloat() * 0.02F;
                        mX += Math.cos(angle) * velocity;
                        mY += (living.getRandom().nextFloat() - living.getRandom().nextFloat()) * 0.08F;
                        mZ += Math.sin(angle) * velocity;
                        if (bleeding != null) {
                           world.addParticle(
                              bleeding,
                              living.getX(),
                              living.getY() + 0.5 + living.getRandom().nextDouble() * 0.7,
                              living.getZ(),
                              living.getDeltaMovement().x + mX,
                              living.getDeltaMovement().y + mY,
                              living.getDeltaMovement().z + mZ
                           );
                        } else {
                           world.addParticle(
                              (ParticleOptions)MobDismemberment.BLOOD_PARTICLE.get(), living.getX(), living.getY() + 0.5, living.getZ(), mX, mY, mZ
                           );
                        }
                     }
                  }

                  return true;
               }
            }
         }
      }
   }

   private static SimpleParticleType epcaBleedingParticle() {
      try {
         ParticleType<?> type = (ParticleType<?>)BuiltInRegistries.PARTICLE_TYPE.get(ResourceLocation.fromNamespaceAndPath("epca", "bleeding"));
         return type instanceof SimpleParticleType simple ? simple : null;
      } catch (Throwable var2) {
         return null;
      }
   }
}
