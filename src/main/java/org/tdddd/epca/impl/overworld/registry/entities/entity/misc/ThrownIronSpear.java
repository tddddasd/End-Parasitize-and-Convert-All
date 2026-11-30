package org.tdddd.epca.impl.overworld.registry.entities.entity.misc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import org.tdddd.epca.impl.overworld.registry.ModItems;

public class ThrownIronSpear extends AbstractThrownSpear {
    private static final float GRAVITY = 0.0375f;
    private static final float BASE_DAMAGE = 7.0f;

    public ThrownIronSpear(EntityType<? extends ThrownIronSpear> type, Level level) {
        super(type, level, ModItems.IRON_SPEAR.get(), GRAVITY, BASE_DAMAGE);
    }

    public ThrownIronSpear(Level level, LivingEntity shooter, ItemStack stack, boolean isCreative) {
        super(ModEntities.THROWN_IRON_SPEAR.get(), level, shooter, stack, isCreative, GRAVITY, BASE_DAMAGE);
    }
}
