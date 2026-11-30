package org.tdddd.epca.impl.overworld.registry.entities.entity.misc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import org.tdddd.epca.impl.overworld.registry.ModItems;

public class ThrownWoodenSpear extends AbstractThrownSpear {
    private static final float GRAVITY = 0.0475f;
    private static final float BASE_DAMAGE = 5.0f;

    public ThrownWoodenSpear(EntityType<? extends ThrownWoodenSpear> type, Level level) {
        super(type, level, ModItems.WOODEN_SPEAR.get(), GRAVITY, BASE_DAMAGE);
    }

    public ThrownWoodenSpear(Level level, LivingEntity shooter, ItemStack stack, boolean isCreative) {
        super(ModEntities.THROWN_WOODEN_SPEAR.get(), level, shooter, stack, isCreative, GRAVITY, BASE_DAMAGE);
    }
}
