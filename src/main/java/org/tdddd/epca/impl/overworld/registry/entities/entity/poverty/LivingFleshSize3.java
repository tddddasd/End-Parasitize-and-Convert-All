package org.tdddd.epca.impl.overworld.registry.entities.entity.poverty;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public class LivingFleshSize3 extends LivingFleshEntity {
    public LivingFleshSize3(EntityType<? extends LivingFleshSize3> type, Level level) {
        super(type, level, 3);
    }

    public static AttributeSupplier setAttributes() {
        return attributes(30.0D);
    }
}
