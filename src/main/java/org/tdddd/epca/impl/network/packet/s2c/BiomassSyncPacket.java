package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.overworld.data.BiomassClientData;

import java.util.function.Supplier;

public class BiomassSyncPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BiomassSyncPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "biomass_sync_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BiomassSyncPacket> CODEC =
            StreamCodec.ofMember(BiomassSyncPacket::encode, BiomassSyncPacket::new);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final boolean isHiveLeader;
    private final int points;

    public BiomassSyncPacket(boolean isHiveLeader, int points) {
        this.isHiveLeader = isHiveLeader;
        this.points = points;
    }

    public BiomassSyncPacket(RegistryFriendlyByteBuf buf) {
        this.isHiveLeader = buf.readBoolean();
        this.points = buf.readInt();
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(isHiveLeader);
        buf.writeInt(points);
    }

    public static void handle(BiomassSyncPacket packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> BiomassClientData.update(packet.isHiveLeader, packet.points));

    }
}
