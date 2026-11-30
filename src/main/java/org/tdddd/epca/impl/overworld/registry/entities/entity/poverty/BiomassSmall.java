package org.tdddd.epca.impl.overworld.registry.entities.entity.poverty;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public class BiomassSmall extends AbstractBiomassMob {
    public BiomassSmall(EntityType<? extends BiomassSmall> type, Level level) {
        super(type, level, false);
    }

    public static AttributeSupplier setAttributes() {
        return attributes();
    }
}
