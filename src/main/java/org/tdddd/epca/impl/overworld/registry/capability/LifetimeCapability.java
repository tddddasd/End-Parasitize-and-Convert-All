package org.tdddd.epca.impl.overworld.registry.capability;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.epca;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID)
public class LifetimeCapability implements ILifetimeCapability, net.neoforged.neoforge.common.util.INBTSerializable<CompoundTag> {
    public static final net.neoforged.neoforge.registries.DeferredHolder<
            net.neoforged.neoforge.attachment.AttachmentType<?>,
            net.neoforged.neoforge.attachment.AttachmentType<LifetimeCapability>> LIFETIME = EpcaAttachments.LIFETIME;

    private int remainingTicks = -1;
    private LivingEntity entity;

    public LifetimeCapability(LivingEntity entity) {
        this.entity = entity;
    }

    @Override
    public void setRemainingTicks(int ticks) {
        this.remainingTicks = ticks;
    }

    @Override
    public int getRemainingTicks() {
        return remainingTicks;
    }

    @Override
    public void tick() {
        if (remainingTicks > 0) {
            remainingTicks--;
            if (remainingTicks == 0 && entity != null && !entity.level().isClientSide) {
                entity.discard();
            }
        }
    }

    @Override
    public CompoundTag serializeNBT(net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("RemainingTicks", remainingTicks);
        return tag;
    }

    @Override
    public void deserializeNBT(net.minecraft.core.HolderLookup.Provider registries, CompoundTag tag) {
        if (tag.contains("RemainingTicks")) remainingTicks = tag.getInt("RemainingTicks");
    }

    @SubscribeEvent
    public static void onLivingTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living) || living.level().isClientSide) return;
        LifetimeCapability lifetime = living.getExistingDataOrNull(LIFETIME);
        if (lifetime != null) lifetime.tick();
    }
}
