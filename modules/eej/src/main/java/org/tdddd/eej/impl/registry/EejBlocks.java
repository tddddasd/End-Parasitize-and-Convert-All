package org.tdddd.eej.impl.registry;

import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.tdddd.eej.impl.altar.PackedMudAltarStone;
import org.tdddd.eej.impl.altar.PackedMudPedestal;
import org.tdddd.eej.impl.eej;
import org.tdddd.eej.impl.element.plate.ElementAggregationPlate;
import org.tdddd.eej.impl.mana.CreativeManaSourceBlock;

public class EejBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.BLOCK, eej.MODID);

    
    public static final DeferredHolder<Block, Block> PACKED_MUD_PEDESTAL = BLOCKS.register(
            "packed_mud_pedestal",
            PackedMudPedestal::new
    );

    
    public static final DeferredHolder<Block, Block> PACKED_MUD_ALTAR_STONE = BLOCKS.register(
            "packed_mud_altar_stone",
            PackedMudAltarStone::new
    );
    public static final DeferredHolder<Block, CreativeManaSourceBlock> CREATIVE_MANA_SOURCE =
            BLOCKS.register("creative_mana_source", () -> new CreativeManaSourceBlock());

    public static final DeferredHolder<Block, ElementAggregationPlate> ELEMENT_AGGREGATION_PLATE =
            BLOCKS.register("element_aggregation_plate", () -> new ElementAggregationPlate());
}
