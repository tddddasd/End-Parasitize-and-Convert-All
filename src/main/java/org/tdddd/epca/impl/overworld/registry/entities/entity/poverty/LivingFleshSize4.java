package org.tdddd.epca.impl.overworld.registry.entities.entity.poverty;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public class LivingFleshSize4 extends LivingFleshEntity {
    public LivingFleshSize4(EntityType<? extends LivingFleshSize4> type, Level level) {
        super(type, level, 4);
    }

    public static AttributeSupplier setAttributes() {
        return attributes(35.0D);
    }
}
