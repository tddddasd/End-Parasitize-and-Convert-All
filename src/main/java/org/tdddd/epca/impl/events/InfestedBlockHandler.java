package org.tdddd.epca.impl.events;

import net.minecraft.core.BlockPos;
import org.tdddd.epca.impl.events.ParasiteEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.overworld.registry.ModEffects;
import org.tdddd.epca.impl.overworld.registry.blocks.InfestedBlockInterface;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.GAME)
public class InfestedBlockHandler {
    @SubscribeEvent
    public static void onLivingTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity)) return;
        LivingEntity entity = (LivingEntity) event.getEntity();
        if (entity == null || !entity.isAlive()) return;

        if (ParasiteEvents.isParasiteByTagOrInterface(entity)) return;

        BlockPos pos = entity.getOnPos();
        BlockState state = entity.level().getBlockState(pos);
        Block block = state.getBlock();
        if (!(block instanceof InfestedBlockInterface)) return;

        if (entity.hasEffect(ModEffects.PARA_CURSE)) return;
        entity.addEffect(new MobEffectInstance(ModEffects.PARA_CURSE, 1200, 0));
    }
}
