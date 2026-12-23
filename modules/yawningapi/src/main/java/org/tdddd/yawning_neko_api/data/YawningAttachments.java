package org.tdddd.yawning_neko_api.data;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class YawningAttachments {
    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "yawning_neko_api");
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<AdaptationDataCapability>> ADAPTATION =
            TYPES.register("adaptation_data", () -> AttachmentType.serializable(AdaptationDataCapability::new).build());

    public static void register(IEventBus bus) { TYPES.register(bus); }

    private YawningAttachments() {}
}
