package org.tdddd.eej.impl.datagen.gen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.tdddd.eej.impl.eej;
import org.tdddd.eej.impl.registry.EejItems;


public class EejItemModelData extends ItemModelProvider {

    public EejItemModelData(PackOutput output, ExistingFileHelper efh) {
        super(output, eej.MODID, efh);
    }

    @Override
    protected void registerModels() {
        basicItem(EejItems.SMALL_ITEM_FRAME.get());
    }
}
