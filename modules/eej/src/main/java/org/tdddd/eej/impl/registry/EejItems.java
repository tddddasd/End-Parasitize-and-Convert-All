package org.tdddd.eej.impl.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.tdddd.eej.impl.altar.item.SmallItemFrame;
import org.tdddd.eej.impl.element.ElementItem;
import org.tdddd.eej.impl.eej;
import org.tdddd.eej.impl.wand.WandItem;
import org.tdddd.eej.impl.compat.geckolib.WandGeoItem;
import net.neoforged.fml.ModList;

public class EejItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.ITEM, eej.MODID);

    public static final DeferredHolder<Item, Item> PACKED_MUD_PEDESTAL = ITEMS.register(
            "packed_mud_pedestal",
            () -> new BlockItem(EejBlocks.PACKED_MUD_PEDESTAL.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> PACKED_MUD_ALTAR_STONE = ITEMS.register(
            "packed_mud_altar_stone",
            () -> new BlockItem(EejBlocks.PACKED_MUD_ALTAR_STONE.get(), new Item.Properties()));

    
    public static final DeferredHolder<Item, Item> SMALL_ITEM_FRAME = ITEMS.register(
            "small_item_frame",
            () -> new SmallItemFrame(new Item.Properties()));

    public static final DeferredHolder<Item, Item> ELEMENT = ITEMS.register(
            "element",
            () -> new ElementItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> CREATIVE_MANA_SOURCE = ITEMS.register(
            "creative_mana_source", () -> new BlockItem(EejBlocks.CREATIVE_MANA_SOURCE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> ELEMENT_AGGREGATION_PLATE = ITEMS.register(
            "element_aggregation_plate", () -> new BlockItem(EejBlocks.ELEMENT_AGGREGATION_PLATE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, WandItem> WAND = ITEMS.register(
            "wand", () -> {
                Item.Properties properties = new Item.Properties().stacksTo(1);
                return ModList.get().isLoaded("geckolib") ? WandGeoItem.create(properties) : new WandItem(properties);
            });
}
