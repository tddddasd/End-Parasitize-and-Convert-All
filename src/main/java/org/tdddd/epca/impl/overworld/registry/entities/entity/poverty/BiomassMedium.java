package org.tdddd.epca.impl.overworld.registry.entities.entity.poverty;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public class BiomassMedium extends AbstractBiomassMob {
    public BiomassMedium(EntityType<? extends BiomassMedium> type, Level level) {
        super(type, level, true);
    }

    public static AttributeSupplier setAttributes() {
        return attributes();
    }
}
