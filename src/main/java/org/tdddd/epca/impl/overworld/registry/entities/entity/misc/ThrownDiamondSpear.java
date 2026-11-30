package org.tdddd.epca.impl.overworld.registry.entities.entity.misc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import org.tdddd.epca.impl.overworld.registry.ModItems;

public class ThrownDiamondSpear extends AbstractThrownSpear {
    private static final float GRAVITY = 0.0325f;
    private static final float BASE_DAMAGE = 8.0f;

    public ThrownDiamondSpear(EntityType<? extends ThrownDiamondSpear> type, Level level) {
        super(type, level, ModItems.DIAMOND_SPEAR.get(), GRAVITY, BASE_DAMAGE);
    }

    public ThrownDiamondSpear(Level level, LivingEntity shooter, ItemStack stack, boolean isCreative) {
        super(ModEntities.THROWN_DIAMOND_SPEAR.get(), level, shooter, stack, isCreative, GRAVITY, BASE_DAMAGE);
    }
}
