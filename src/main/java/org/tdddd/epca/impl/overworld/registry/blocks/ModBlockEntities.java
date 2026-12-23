package org.tdddd.epca.impl.overworld.registry.blocks;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.tdddd.epca.impl.overworld.registry.ModBlocks;
import org.tdddd.epca.impl.overworld.registry.blocks.block.entity.BeckonCoreBlockEntity;
import org.tdddd.epca.impl.overworld.registry.blocks.block.entity.HiveNodeBlockEntity;
import org.tdddd.epca.impl.overworld.registry.blocks.block.entity.InfestedSweetBerryBushBlockEntity;
import org.tdddd.epca.impl.overworld.registry.blocks.block.entity.InfestedWebBlockEntity;
import org.tdddd.epca.impl.overworld.registry.blocks.block.entity.SwallowCystBlockEntity;
import org.tdddd.epca.impl.epca;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE, epca.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SwallowCystBlockEntity>> SWALLOW_CYST =
            BLOCK_ENTITIES.register("swallow_cyst",
                    () -> BlockEntityType.Builder.of(SwallowCystBlockEntity::new, ModBlocks.SWALLOW_CYST.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BeckonCoreBlockEntity>> BECKON_CORE =
            BLOCK_ENTITIES.register("beckon_core",
                    () -> BlockEntityType.Builder.of(BeckonCoreBlockEntity::new,
                            ModBlocks.BECKON_CORE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HiveNodeBlockEntity>> HIVE_NODE =
            BLOCK_ENTITIES.register("hive_node",
                    () -> BlockEntityType.Builder.of(HiveNodeBlockEntity::new,
                            ModBlocks.HIVE_NODE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfestedSweetBerryBushBlockEntity>> INFESTED_SWEET_BERRY_BUSH =
            BLOCK_ENTITIES.register("infested_sweet_berry_bush",
                    () -> BlockEntityType.Builder.of(InfestedSweetBerryBushBlockEntity::new,
                            ModBlocks.INFESTED_SWEET_BERRY_BUSH.get()).build(null));

    // The three infested web blocks keep their decay deadline on a block entity instead of a 2048-value
    // "placed_at" block state property; see InfestedWebBlockEntity for why.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfestedWebBlockEntity>> INFESTED_SPIDER_WEB =
            BLOCK_ENTITIES.register("infested_spider_web",
                    () -> BlockEntityType.Builder.of(InfestedWebBlockEntity::spider,
                            ModBlocks.INFESTED_SPIDER_WEB.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfestedWebBlockEntity>> INFESTED_SPIDER_WEB_BLOOD =
            BLOCK_ENTITIES.register("infested_spider_web_blood",
                    () -> BlockEntityType.Builder.of(InfestedWebBlockEntity::blood,
                            ModBlocks.INFESTED_SPIDER_WEB_BLOOD.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfestedWebBlockEntity>> INFESTED_CAVE_SPIDER_WEB =
            BLOCK_ENTITIES.register("infested_cave_spider_web",
                    () -> BlockEntityType.Builder.of(InfestedWebBlockEntity::caveSpider,
                            ModBlocks.INFESTED_CAVE_SPIDER_WEB.get()).build(null));
}
