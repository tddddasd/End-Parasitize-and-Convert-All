package org.tdddd.eej.impl.wand;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The wand.
 *
 * <p>Behaviour lives in two places:</p>
 * <ul>
 *     <li>right clicking an altar <b>without</b> sneaking goes through {@code AbstractAltarBlock#useItemOn} and is
 *     handled by {@link WandAltarInteraction} (registered in {@code org.tdddd.eej.api.AltarInteractionRegistry});</li>
 *     <li><b>sneaking</b> right clicks never reach the block ({@code ServerPlayerGameMode#useItemOn} skips the block
 *     interaction while sneaking with a held item), so {@link #useOn(UseOnContext)} handles "designate / change the
 *     core altar" and {@link #use(Level, Player, InteractionHand)} handles "shift + right click air".</li>
 * </ul>
 *
 * <p>With GeckoLib installed, held and displayed wands use an animated model. The GUI, head slot and
 * installations without GeckoLib use the item sprite.</p>
 */
public class WandItem extends Item {

    public WandItem(Properties properties) {
        super(properties);
    }

    // ------------------------------------------------------------------
    // Shift + right click (the only paths that reach the item)
    // ------------------------------------------------------------------

    /**
     * Shift + right click on a block. Vanilla skips the block interaction in this case, so this is where
     * "designate / change the core altar" and "shift + right click a non altar -> make the core glow" live.
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (!player.isShiftKeyDown()) {
            // A normal right click on a block is handled by the block / registry handler.
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            // The server is authoritative; claim the click so the client does not try to use the item.
            return InteractionResult.SUCCESS;
        }
        return WandAltarInteraction.handleShiftClick(level, context.getClickedPos(), player);
    }

    /**
     * Right click air. Only {@code shift + right click} is ours: it makes the nearest core altar glow when the
     * player stands within five blocks of it.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack wand = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(wand);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(wand);
        }
        return new InteractionResultHolder<>(WandAltarInteraction.handleShiftAir(level, player), wand);
    }
}
