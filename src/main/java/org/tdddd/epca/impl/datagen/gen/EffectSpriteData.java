package org.tdddd.epca.impl.datagen.gen;

import net.minecraft.client.renderer.texture.atlas.sources.SingleFile;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.common.data.SpriteSourceProvider;
import org.tdddd.epca.impl.epca;

import java.util.Optional;

public class EffectSpriteData extends SpriteSourceProvider {

    public EffectSpriteData(PackOutput output, ExistingFileHelper fileHelper, java.util.concurrent.CompletableFuture<net.minecraft.core.HolderLookup.Provider> lookup) {
        super(output, lookup, epca.MODID, fileHelper);
    }

    @Override
    protected void gather() {

        ResourceLocation effectsAtlas = ResourceLocation.withDefaultNamespace("mob_effects");

        String[] effectTextures = {
                "bleeding", "viral", "fear", "para_curse",
                "contempt_inorganic", "corrosive", "rage", "soul_breaking_curse",
                "deep_sneak", "solidify", "ender_erosion",
                "camouflage", "spirit", "soul_protection"
        };

        for (String name : effectTextures) {
            ResourceLocation textureLoc = ResourceLocation.fromNamespaceAndPath(epca.MODID, "mob_effect/" + name);
            atlas(effectsAtlas).addSource(new SingleFile(textureLoc, Optional.empty()));
        }
    }
}
