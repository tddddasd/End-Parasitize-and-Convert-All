package org.tdddd.epca.impl.overworld.registry.entities.entity.poverty;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public class MediumIncompleteForm extends IncompleteFormEntity {
    public MediumIncompleteForm(EntityType<? extends MediumIncompleteForm> type, Level level) {
        super(type, level, 5);
    }

    public static AttributeSupplier setAttributes() {
        return attributes(14.0D, 0.16D, 7.5D, 16.0D);
    }
}
