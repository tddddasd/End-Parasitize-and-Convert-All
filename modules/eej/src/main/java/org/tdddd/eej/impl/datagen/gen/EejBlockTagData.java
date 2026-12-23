package org.tdddd.eej.impl.datagen.gen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;
import org.tdddd.eej.api.AltarBlockTags;
import org.tdddd.eej.impl.eej;
import org.tdddd.eej.impl.registry.EejBlocks;

import java.util.concurrent.CompletableFuture;


public class EejBlockTagData extends BlockTagsProvider {

    public EejBlockTagData(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                           @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, eej.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(
                EejBlocks.PACKED_MUD_PEDESTAL.get(),
                EejBlocks.PACKED_MUD_ALTAR_STONE.get(),
                EejBlocks.CREATIVE_MANA_SOURCE.get(),
                EejBlocks.ELEMENT_AGGREGATION_PLATE.get());

        
        tag(AltarBlockTags.PEDESTAL_TAG).add(EejBlocks.PACKED_MUD_PEDESTAL.get());
        tag(AltarBlockTags.ALTAR_STONE_TAG).add(EejBlocks.PACKED_MUD_ALTAR_STONE.get());
    }
}
