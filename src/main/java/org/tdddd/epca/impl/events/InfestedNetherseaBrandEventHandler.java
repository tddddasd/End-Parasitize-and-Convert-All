package org.tdddd.epca.impl.events;

import net.minecraft.world.entity.Entity;
import org.tdddd.epca.impl.events.ParasiteEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.overworld.registry.blocks.block.InfestedNetherseaBrandGrown;
import org.tdddd.epca.impl.overworld.registry.blocks.block.InfestedNetherseaBrandSolid;
import org.tdddd.epca.impl.overworld.registry.ModItems;
import java.lang.reflect.Method;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.GAME)
public class InfestedNetherseaBrandEventHandler {
    private static boolean sanityAvailable = false;
    private static Method deductMethod = null;

    static {
        try {
            Class<?> clazz = Class.forName("net.mcreator.caerulaarbor.procedures.DeductPlayerSanityProcedure");
            deductMethod = clazz.getMethod("execute", Entity.class, double.class);
            sanityAvailable = true;
        } catch (Exception e) {}
    }

    private static void applySanityDamage(LivingEntity target, Level level, double amount) {
        if (!sanityAvailable || target == null || level == null) return;
        try {
            deductMethod.invoke(null, target, amount);
        } catch (Exception e) {

        }
    }

    private static void removeEffect(Player player, String modid, String path) {
        MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(ResourceLocation.fromNamespaceAndPath(modid, path));
        if (effect != null) {
            player.removeEffect(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect));
        }
    }

    private static void giveItem(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.spawnAtLocation(stack);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        BlockState state = event.getState();
        if (state.getBlock() instanceof InfestedNetherseaBrandGrown || state.getBlock() instanceof InfestedNetherseaBrandSolid) {
            LivingEntity livingEntity = event.getPlayer();
            if (livingEntity != null && !(ParasiteEvents.isParasiteByTagOrInterface(livingEntity))) {
                LevelAccessor levelAccessor = event.getLevel();
                if (levelAccessor instanceof Level level) {
                    applySanityDamage(livingEntity, level, 16 + level.random.nextInt(33));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerEat(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getEntity() instanceof Player player)) return;

        if (event.getItem().getItem() == ModItems.INFESTED_NETHERSEA_ICECREAM.get()) {
            if (sanityAvailable) {

                var data = player.getPersistentData();
                data.putInt("icecream_damage_remaining", 10);
                data.putInt("icecream_damage_cooldown", 5);
            }

            removeEffect(player, "caerula_arbor", "frozen");
            removeEffect(player, "caerula_arbor_reunite", "frozen");
            removeEffect(player, "epca", "deep_sneak");

            giveItem(player, new ItemStack(ModItems.RESHAPE_SHELL.get()));

            return;
        }

        if (event.getItem().getItem() == ModItems.INFESTED_NETHERSEA_BRAND_MOR.get() && sanityAvailable) {
            applySanityDamage(player, player.level(), 50.0);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity)) return;
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getEntity() instanceof Player player)) return;

        var data = player.getPersistentData();
        int remaining = data.getInt("icecream_damage_remaining");
        if (remaining <= 0) {

            if (data.contains("icecream_damage_remaining")) {
                data.remove("icecream_damage_remaining");
                data.remove("icecream_damage_cooldown");
            }
            return;
        }

        int cooldown = data.getInt("icecream_damage_cooldown");
        cooldown--;
        if (cooldown <= 0) {

            applySanityDamage(player, player.level(), 5.0);
            remaining--;

            cooldown = 5;
        }

        data.putInt("icecream_damage_remaining", remaining);
        data.putInt("icecream_damage_cooldown", cooldown);
    }
}
