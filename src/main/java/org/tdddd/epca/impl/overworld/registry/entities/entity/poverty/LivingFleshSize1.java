package org.tdddd.epca.impl.overworld.registry.entities.entity.poverty;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public class LivingFleshSize1 extends LivingFleshEntity {
    public LivingFleshSize1(EntityType<? extends LivingFleshSize1> type, Level level) {
        super(type, level, 1);
    }

    public static AttributeSupplier setAttributes() {
        return attributes(20.0D);
    }
}
