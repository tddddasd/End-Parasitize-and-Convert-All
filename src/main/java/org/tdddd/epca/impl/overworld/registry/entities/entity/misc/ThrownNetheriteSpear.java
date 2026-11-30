package org.tdddd.epca.impl.overworld.registry.entities.entity.misc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import org.tdddd.epca.impl.overworld.registry.ModItems;

public class ThrownNetheriteSpear extends AbstractThrownSpear {
    private static final float GRAVITY = 0.03f;
    private static final float BASE_DAMAGE = 9.0f;

    public ThrownNetheriteSpear(EntityType<? extends ThrownNetheriteSpear> type, Level level) {
        super(type, level, ModItems.NETHERITE_SPEAR.get(), GRAVITY, BASE_DAMAGE);
    }

    public ThrownNetheriteSpear(Level level, LivingEntity shooter, ItemStack stack, boolean isCreative) {
        super(ModEntities.THROWN_NETHERITE_SPEAR.get(), level, shooter, stack, isCreative, GRAVITY, BASE_DAMAGE);
    }
}
