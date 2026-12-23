package org.tdddd.epca.impl.events;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.ModConfig;
import org.tdddd.epca.impl.network.ModNetwork;
import org.tdddd.epca.impl.network.packet.s2c.BiomassSyncPacket;
import org.tdddd.epca.impl.overworld.data.BeckonSpawnRules;
import org.tdddd.epca.impl.overworld.data.BiomassManager;
import org.tdddd.epca.impl.overworld.data.HiveLeaderManager;
import org.tdddd.epca.impl.overworld.registry.ModBlocks;
import org.tdddd.epca.impl.overworld.registry.blocks.block.BeckonCore;
import org.tdddd.epca.impl.overworld.registry.blocks.block.entity.BeckonCoreBlockEntity;
import org.tdddd.epca.impl.epca;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.GAME)
public class BeckonPlacementHandler {
    private static final long COOLDOWN_TICKS = 60 * 20;

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        Level level = player.level();
        if (level.isClientSide) return;

        if (!HiveLeaderManager.isHiveLeader(player.getUUID())) return;

        if (!player.getMainHandItem().isEmpty()) return;

        if (!player.getPersistentData().getBoolean("VKeyPressed")) return;

        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();

        if (!(block instanceof BeckonCore)) {
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness <= 0 || hardness > 4) return;
            if (!state.isCollisionShapeFullBlock(level, pos)) return;

            int points = BiomassManager.getBiomassPoints(player);
            int coreCost = ModConfig.BECKON_PLAYER_CORE_PLACEMENT_BIOMASS_COST.get();
            if (points < coreCost) {
                player.displayClientMessage(Component.translatable(
                        "epca.beckon.need_biomass", coreCost), true);
                return;
            }

            long lastPlace = player.getPersistentData().getLong("BeckonPlaceCooldown");
            long now = level.getGameTime();
            if (now - lastPlace < COOLDOWN_TICKS) {
                return;
            }

            if (!(level instanceof ServerLevel serverLevel)
                    || !BeckonSpawnRules.canPlaceCore(serverLevel, pos)) {
                player.displayClientMessage(Component.translatable("epca.message.beckon_spawn_blocked"), true);
                return;
            }

            level.setBlock(pos, ModBlocks.BECKON_CORE.get().defaultBlockState(), 3);

            BiomassManager.addBiomassPoints(player, -coreCost);
            ModNetwork.sendToPlayer((ServerPlayer) player,
                    new BiomassSyncPacket(true, BiomassManager.getBiomassPoints(player)));

            player.getPersistentData().putLong("BeckonPlaceCooldown", now);
            player.displayClientMessage(Component.translatable("epca.beckon.core_placed"), true);
            event.setCanceled(true);
            return;
        }

        if (block instanceof BeckonCore) {
            int points = BiomassManager.getBiomassPoints(player);
            int addCost = ModConfig.BECKON_PLAYER_CORE_ADD_BIOMASS_COST.get();
            if (points < addCost) {
                return;
            }

            if (level.getBlockEntity(pos) instanceof BeckonCoreBlockEntity be) {
                be.addBiomassCount(1);
                BiomassManager.addBiomassPoints(player, -addCost);
                ModNetwork.sendToPlayer((ServerPlayer) player,
                        new BiomassSyncPacket(true, BiomassManager.getBiomassPoints(player)));
                event.setCanceled(true);
            }
        }
    }
}