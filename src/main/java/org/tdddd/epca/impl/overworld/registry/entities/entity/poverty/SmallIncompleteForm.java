package org.tdddd.epca.impl.overworld.registry.entities.entity.poverty;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public class SmallIncompleteForm extends IncompleteFormEntity {
    public SmallIncompleteForm(EntityType<? extends SmallIncompleteForm> type, Level level) {
        super(type, level, 5);
    }

    public static AttributeSupplier setAttributes() {
        return attributes(9.0D, 0.15D, 5.0D, 16.0D);
    }
}
