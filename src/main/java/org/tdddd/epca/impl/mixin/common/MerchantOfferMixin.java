package org.tdddd.epca.impl.mixin.common;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.tdddd.epca.impl.overworld.registry.items.item.InfestedEmerald;
import org.tdddd.epca.impl.utils.MerchantOfferMixinAccess;

@Mixin(MerchantOffer.class)
public abstract class MerchantOfferMixin implements MerchantOfferMixinAccess {

    @Unique
    private boolean epca$usedInfestedEmerald = false;

    @Redirect(method = "satisfiedBy", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/trading/ItemCost;test(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean acceptsInfestedEmerald(net.minecraft.world.item.trading.ItemCost cost, ItemStack offered) {
        if (cost.item().is(net.minecraft.core.registries.BuiltInRegistries.ITEM.getResourceKey(Items.EMERALD).orElseThrow())
                && offered.getItem() instanceof InfestedEmerald) {
            return cost.test(offered.transmuteCopy(Items.EMERALD));
        }
        return cost.test(offered);
    }

    @Inject(method = "take", at = @At("HEAD"))
    private void rememberPayment(ItemStack first, ItemStack second, CallbackInfoReturnable<Boolean> ci) {
        epca$usedInfestedEmerald = first.getItem() instanceof InfestedEmerald || second.getItem() instanceof InfestedEmerald;
    }

    @Inject(method = "take", at = @At("RETURN"))
    private void onTakeSuccess(ItemStack firstPayment, ItemStack secondPayment, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) epca$usedInfestedEmerald = false;

    }

    @Unique
    public boolean epca$hasUsedInfestedEmerald() {
        return epca$usedInfestedEmerald;
    }

    @Unique
    public void epca$clearInfestedEmeraldFlag() {
        epca$usedInfestedEmerald = false;
    }
}
