package org.tdddd.epca.impl.overworld.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import org.tdddd.epca.impl.epca;

public class ModTags {
    public static final TagKey<Block> PARA_CURSE_BLOCK =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(epca.MODID, "para_curse_block"));

    public static final TagKey<EntityType<?>> PARASITE =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(epca.MODID, "parasite"));
    public static final TagKey<EntityType<?>> ONESENT =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(epca.MODID, "onesent"));
    public static final TagKey<EntityType<?>> POVERTY =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(epca.MODID, "poverty"));
    public static final TagKey<EntityType<?>> INFESTED =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(epca.MODID, "infested"));
    public static final TagKey<EntityType<?>> RESHAPE =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(epca.MODID, "reshape"));
    public static final TagKey<EntityType<?>> LINK =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(epca.MODID, "link"));

    private ModTags() {
    }
}
