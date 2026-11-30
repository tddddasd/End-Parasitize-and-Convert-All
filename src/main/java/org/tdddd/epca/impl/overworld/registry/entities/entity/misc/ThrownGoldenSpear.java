package org.tdddd.epca.impl.overworld.registry.entities.entity.misc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import org.tdddd.epca.impl.overworld.registry.ModItems;

public class ThrownGoldenSpear extends AbstractThrownSpear {
    private static final float GRAVITY = 0.035f;
    private static final float BASE_DAMAGE = 6.0f;

    public ThrownGoldenSpear(EntityType<? extends ThrownGoldenSpear> type, Level level) {
        super(type, level, ModItems.GOLDEN_SPEAR.get(), GRAVITY, BASE_DAMAGE);
    }

    public ThrownGoldenSpear(Level level, LivingEntity shooter, ItemStack stack, boolean isCreative) {
        super(ModEntities.THROWN_GOLDEN_SPEAR.get(), level, shooter, stack, isCreative, GRAVITY, BASE_DAMAGE);
    }
}
