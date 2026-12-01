package org.tdddd.epca.impl.overworld.registry.entities.entity.poverty;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public class LivingFleshSize2 extends LivingFleshEntity {
    public LivingFleshSize2(EntityType<? extends LivingFleshSize2> type, Level level) {
        super(type, level, 2);
    }

    public static AttributeSupplier setAttributes() {
        return attributes(25.0D);
    }
}
