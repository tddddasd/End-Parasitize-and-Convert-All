package org.tdddd.epca.impl.overworld.registry.entities.entity.poverty;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public class LivingFleshSize0 extends LivingFleshEntity {
    public LivingFleshSize0(EntityType<? extends LivingFleshSize0> type, Level level) {
        super(type, level, 0);
    }

    public static AttributeSupplier setAttributes() {
        return attributes(15.0D);
    }
}
