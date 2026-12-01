package org.tdddd.epca.impl.mixin.common;

import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Mob.class)
public interface MobXpAccessor {
    @Accessor("xpReward")
    void setXpReward(int value);
}
