package org.tdddd.epca.impl.mixin.common;

import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.tdddd.epca.impl.ModConfig;

@Mixin(MobCategory.class)
public abstract class MobCategoryMixin {
    // Both the dimension budget and per-player budget read this value.
    // Avoid initializing the entity registry while the enum is being built.
    @Inject(method = "getMaxInstancesPerChunk", at = @At("HEAD"), cancellable = true)
    private void epca$parasiteCap(CallbackInfoReturnable<Integer> cir) {
        if ("EPCA_PARASITE".equals(((MobCategory) (Object) this).name())
                && ModConfig.SPEC != null && ModConfig.SPEC.isLoaded()) {
            cir.setReturnValue(ModConfig.PARASITE_SPAWN_CAP.get());
        }
    }
}
