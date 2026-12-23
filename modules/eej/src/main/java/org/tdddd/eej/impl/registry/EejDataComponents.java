package org.tdddd.eej.impl.registry;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.tdddd.eej.impl.eej;



public class EejDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, eej.MODID);

    
    /**
     * Element id of an {@code eej:element} stack, or absent for a plain element item.
     *
     * <p>The value is a plain {@link ResourceLocation}, so two element stacks with different ids carry different
     * components and are never merged. {@code cacheEncoding} is used because the encoding is hashed for every
     * stacking comparison.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> ELEMENT_ID =
            DATA_COMPONENTS.register("element", () -> DataComponentType.<ResourceLocation>builder()
                    .persistent(ResourceLocation.CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC)
                    .cacheEncoding()
                    .build());

    

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
    }

    private EejDataComponents() {
    }
}
