package org.tdddd.eej.impl.registry;

import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.tdddd.eej.impl.command.EntityTargetArgument;
import org.tdddd.eej.impl.eej;


public class EejArgumentTypes {
    public static final DeferredRegister<ArgumentTypeInfo<?, ?>> ARGUMENT_TYPES =
            DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.COMMAND_ARGUMENT_TYPE, eej.MODID);

    public static final DeferredHolder<net.minecraft.commands.synchronization.ArgumentTypeInfo<?, ?>, ArgumentTypeInfo<?, ?>> ENTITY_TARGET =
            ARGUMENT_TYPES.register("entity_target", () -> ArgumentTypeInfos.registerByClass(
                    EntityTargetArgument.class,
                    SingletonArgumentInfo.contextFree(EntityTargetArgument::new)));

    public static void register(IEventBus eventBus) {
        ARGUMENT_TYPES.register(eventBus);
    }

    private EejArgumentTypes() {
    }
}
