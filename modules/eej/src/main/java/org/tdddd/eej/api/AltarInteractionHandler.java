package org.tdddd.eej.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;


@FunctionalInterface
public interface AltarInteractionHandler {
    InteractionResult onAltarUse(Level level, BlockPos pos, BlockState state,
                                 Player player, InteractionHand hand, ItemStack heldItem);

    /**
     * Hit-result aware variant. Dispatched by {@link AltarInteractionRegistry#dispatch(Level, BlockPos, BlockState,
     * Player, InteractionHand, ItemStack, BlockHitResult)} so a handler can tell the clicked face apart (the wand
     * uses it to distinguish "top face = put the wand down" from "side / bottom = core altar work").
     *
     * <p>The default implementation ignores the hit result and forwards to
     * {@link #onAltarUse(Level, BlockPos, BlockState, Player, InteractionHand, ItemStack)}, so existing handlers keep
     * working unchanged.</p>
     */
    default InteractionResult onAltarUse(Level level, BlockPos pos, BlockState state, Player player,
                                         InteractionHand hand, ItemStack heldItem, @Nullable BlockHitResult hit) {
        return onAltarUse(level, pos, state, player, hand, heldItem);
    }
}
