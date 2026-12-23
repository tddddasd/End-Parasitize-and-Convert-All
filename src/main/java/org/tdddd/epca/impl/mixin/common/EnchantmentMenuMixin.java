package org.tdddd.epca.impl.mixin.common;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.tdddd.epca.impl.overworld.registry.items.item.InfestedLapisLazuli;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {
    private net.minecraft.world.Container epca$slots() {
        return ((EnchantmentMenuAccessor) (Object) this).epca$getEnchantSlots();
    }

    @org.spongepowered.asm.mixin.Unique
    private boolean epca$usingInfestedLapis;

    @Inject(method = "clickMenuButton", at = @At("HEAD"))
    private void rememberCatalyst(Player player, int button, CallbackInfoReturnable<Boolean> ci) {
        epca$usingInfestedLapis = !player.level().isClientSide
                && epca$slots().getItem(1).getItem() instanceof InfestedLapisLazuli;
    }

    @Inject(method = "clickMenuButton", at = @At("RETURN"))
    private void addCurses(Player player, int button, CallbackInfoReturnable<Boolean> ci) {
        if (!epca$usingInfestedLapis || !ci.getReturnValueZ()) return;
        ItemStack stack = epca$slots().getItem(0);
        if (stack.isEmpty()) return;
        var registry = player.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var curseTag = registry.getTag(net.minecraft.tags.EnchantmentTags.CURSE);
        if (curseTag.isEmpty()) return;
        var curses = new ArrayList<>(curseTag.get().stream().toList());
        EnchantmentHelper.updateEnchantments(stack, enchantments -> {
            for (int i = 0; i < 2 && !curses.isEmpty(); i++) {
                var curse = curses.remove(player.getRandom().nextInt(curses.size()));
                enchantments.upgrade(curse, 1);
            }
        });
    }
}
