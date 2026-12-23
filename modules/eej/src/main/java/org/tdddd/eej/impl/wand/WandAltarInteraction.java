package org.tdddd.eej.impl.wand;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.tdddd.eej.api.AltarInteractionHandler;
import org.tdddd.eej.api.AltarStructure;
import org.tdddd.eej.impl.altar.AbstractAltarBlock;

import javax.annotation.Nullable;

/**
 * The single entry point for every wand / empty hand altar interaction.
 *
 * <h2>Decision order</h2>
 * <ol>
 *     <li><b>held item</b>: the wand, an empty hand, or anything else (anything else is left to the stock altar).</li>
 *     <li><b>sneaking</b>: "designate / change the core altar" wins, regardless of the clicked face.</li>
 *     <li><b>face</b>: the top face places the wand on the altar, side / bottom faces do core-altar work.</li>
 *     <li><b>has a core altar?</b>: no core -> designate this altar as the core; core exists -> craft.</li>
 * </ol>
 *
 * <table border="1">
 *     <caption>Interaction matrix</caption>
 *     <tr><th>held</th><th>target</th><th>shift</th><th>result</th></tr>
 *     <tr><td>wand</td><td>side / bottom, no core</td><td>no</td><td>designate as core altar (white outline, 5 s)</td></tr>
 *     <tr><td>wand</td><td>side / bottom, core exists</td><td>no</td><td>trigger altar crafting</td></tr>
 *     <tr><td>wand</td><td>top face</td><td>no</td><td>put the wand on the altar</td></tr>
 *     <tr><td>wand</td><td>any face</td><td>yes</td><td>designate / change the core altar (two clicks to change)</td></tr>
 *     <tr><td>wand</td><td>non altar / air, within 5 blocks of the core</td><td>yes</td><td>make the core altar glow</td></tr>
 *     <tr><td>empty hand</td><td>any face</td><td>no</td><td>take the displayed item back</td></tr>
 *     <tr><td>other item</td><td>any face</td><td>any</td><td>not intercepted (stock altar behaviour)</td></tr>
 * </table>
 */
public final class WandAltarInteraction implements AltarInteractionHandler {

    /** How long the white outline stays visible (readme: 5 s). */
    public static final int GLOW_MS = 5000;

    /** "Within five blocks of the altar structure" - measured to the core altar, which belongs to the structure. */
    public static final double CORE_RANGE = 5.0D;

    @Override
    public InteractionResult onAltarUse(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand,
                                       ItemStack heldItem) {
        return onAltarUse(level, pos, state, player, hand, heldItem, null);
    }

    @Override
    public InteractionResult onAltarUse(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand,
                                       ItemStack heldItem, @Nullable BlockHitResult hit) {
        if (!(state.getBlock() instanceof AbstractAltarBlock altar)) {
            return InteractionResult.PASS;
        }
        boolean wand = heldItem.getItem() instanceof WandItem;
        if (!wand && !heldItem.isEmpty()) {
            // Every other item keeps the stock altar behaviour (insert, filter frame, ...).
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            // The server is authoritative; claiming the click on the client avoids client-side ghost insertion.
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }

        // ---- empty hand: take the item off the altar ----
        if (!wand) {
            return altar.takeStoredItem(level, pos, player);
        }

        // ---- sneaking: designate / change the core altar, face ignored ----
        if (player.isShiftKeyDown()) {
            return designateCore(serverLevel, altar, pos, player);
        }

        // ---- not sneaking: the clicked face decides ----
        Direction face = hit == null ? Direction.UP : hit.getDirection();
        if (face == Direction.UP) {
            return altar.storeItemOnAltar(level, pos, player, heldItem);
        }

        // side / bottom: designate when the structure has no core yet, craft when it has one
        AltarStructure structure = altar.findAltarStructure(level, pos);
        if (structure == null) {
            // not a pedestal of a valid structure (e.g. a lone altar stone) - nothing to designate
            return InteractionResult.PASS;
        }
        BlockPos core = WandAltarData.get(serverLevel).findCore(serverLevel, structure.allPositions);
        if (core == null) {
            return designateCore(serverLevel, altar, pos, player);
        }
        BlockPos craftPos = core.equals(pos) ? pos : core;
        return altar.activateAltarCraft(level, craftPos, player);
    }

    // ------------------------------------------------------------------
    // Entry points used by {@link WandItem} (sneaking bypasses the block interaction)
    // ------------------------------------------------------------------

    /** Shift + right click on a block. */
    public static InteractionResult handleShiftClick(Level level, BlockPos pos, Player player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof AbstractAltarBlock altar) {
            return designateCore(serverLevel, altar, pos, player);
        }
        // shift + right click on a non altar block counts as "not an altar"
        return glowNearestCore(serverLevel, player);
    }

    /** Shift + right click air. */
    public static InteractionResult handleShiftAir(Level level, Player player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        return glowNearestCore(serverLevel, player);
    }

    // ------------------------------------------------------------------
    // Core altar designation (with the anti-misclick confirmation)
    // ------------------------------------------------------------------

    private static InteractionResult designateCore(ServerLevel level, AbstractAltarBlock altar, BlockPos pos,
                                                   Player player) {
        AltarStructure structure = altar.findAltarStructure(level, pos);
        if (structure == null || !structure.isValid) {
            return InteractionResult.PASS;
        }
        WandAltarData data = WandAltarData.get(level);
        BlockPos current = data.findCore(level, structure.allPositions);
        long gameTime = level.getGameTime();

        if (current != null && !current.equals(pos)) {
            // A core altar already exists: the first click only asks for confirmation. That prompt is the only
            // runtime text the wand shows - designating / re-designating / glowing are silent on purpose.
            if (!WandPendingSelection.confirm(player.getUUID(), pos, gameTime)) {
                WandPendingSelection.arm(player.getUUID(), pos, gameTime);
                sendMessage(player, Component.translatable("wand.eej.confirm_replace"));
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.6F, 0.8F);
                return InteractionResult.SUCCESS;
            }
        } else {
            WandPendingSelection.clear(player.getUUID());
        }

        data.setCore(pos, structure.allPositions);
        altar.setMainAltar(level, pos);
        WandGlow.glow(level, pos, GLOW_MS);
        level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.9F, 1.4F);
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------
    // "Make the core altar glow" (shift + right click non altar / air)
    // ------------------------------------------------------------------

    private static InteractionResult glowNearestCore(ServerLevel level, Player player) {
        WandAltarData data = WandAltarData.get(level);
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos core : data.validCores(level)) {
            double distance = player.distanceToSqr(core.getX() + 0.5D, core.getY() + 0.5D, core.getZ() + 0.5D);
            if (distance <= CORE_RANGE * CORE_RANGE && distance < bestDistance) {
                best = core;
                bestDistance = distance;
            }
        }
        if (best == null) {
            return InteractionResult.SUCCESS;
        }
        WandGlow.glow(level, best, GLOW_MS);
        level.playSound(null, best, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.4F);
        return InteractionResult.SUCCESS;
    }

    private static void sendMessage(Player player, Component message) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(message.copy().withStyle(ChatFormatting.WHITE), true);
        }
    }
}
