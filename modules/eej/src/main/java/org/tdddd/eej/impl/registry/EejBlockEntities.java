package org.tdddd.eej.impl.registry;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.tdddd.eej.impl.altar.blockentity.PackedMudPedestalBlockEntity;
import org.tdddd.eej.impl.eej;
import org.tdddd.eej.impl.element.plate.blockentity.ElementAggregationPlateBlockEntity;
import org.tdddd.eej.impl.mana.blockentity.CreativeManaSourceBlockEntity;

public class EejBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE, eej.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PackedMudPedestalBlockEntity>> PACKED_MUD_PEDESTAL =
            BLOCK_ENTITIES.register("packed_mud_pedestal", () ->
                    BlockEntityType.Builder.of(PackedMudPedestalBlockEntity::new, EejBlocks.PACKED_MUD_PEDESTAL.get())
                            .build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CreativeManaSourceBlockEntity>> CREATIVE_MANA_SOURCE =
            BLOCK_ENTITIES.register("creative_mana_source", () -> BlockEntityType.Builder
                    .of(CreativeManaSourceBlockEntity::new, EejBlocks.CREATIVE_MANA_SOURCE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElementAggregationPlateBlockEntity>> ELEMENT_AGGREGATION_PLATE =
            BLOCK_ENTITIES.register("element_aggregation_plate", () -> BlockEntityType.Builder
                    .of(ElementAggregationPlateBlockEntity::new, EejBlocks.ELEMENT_AGGREGATION_PLATE.get()).build(null));
}
