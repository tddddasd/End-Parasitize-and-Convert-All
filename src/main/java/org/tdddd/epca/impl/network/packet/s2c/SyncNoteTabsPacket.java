package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.overworld.data.EPCANoteTabData;

import java.util.List;
import java.util.function.Supplier;

public class SyncNoteTabsPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncNoteTabsPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "sync_note_tabs_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncNoteTabsPacket> CODEC =
            StreamCodec.ofMember(SyncNoteTabsPacket::encode, SyncNoteTabsPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final List<EPCANoteTabData.ParentTab> tabs;

    public SyncNoteTabsPacket(List<EPCANoteTabData.ParentTab> tabs) {
        this.tabs = tabs;
    }

    public static void encode(SyncNoteTabsPacket msg, RegistryFriendlyByteBuf buf) {
        EPCANoteTabData.writeParentTabList(buf, msg.tabs);
    }

    public static SyncNoteTabsPacket decode(RegistryFriendlyByteBuf buf) {
        return new SyncNoteTabsPacket(EPCANoteTabData.readParentTabList(buf));
    }

    public static void handle(SyncNoteTabsPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {

            EPCANoteTabData.setClientTabs(msg.tabs);
        });

    }
}
