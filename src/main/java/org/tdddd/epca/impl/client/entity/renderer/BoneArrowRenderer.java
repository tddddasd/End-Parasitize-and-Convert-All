package org.tdddd.epca.impl.client.entity.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.tdddd.epca.impl.client.entity.EpcaGeoRenderer;
import org.tdddd.epca.impl.overworld.registry.entities.entity.misc.BoneArrow;

public class BoneArrowRenderer extends EpcaGeoRenderer<BoneArrow> {

    public BoneArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }
}
