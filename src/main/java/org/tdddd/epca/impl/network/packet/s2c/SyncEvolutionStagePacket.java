package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.client.ClientEvolutionData;

import java.util.function.Supplier;

public class SyncEvolutionStagePacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncEvolutionStagePacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "sync_evolution_stage_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncEvolutionStagePacket> CODEC =
            StreamCodec.ofMember(SyncEvolutionStagePacket::encode, SyncEvolutionStagePacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final ResourceLocation dimension;
    private final int stage;

    private final float coverage;
    private final long start, end;

    public SyncEvolutionStagePacket(ResourceLocation dimension, int stage, float coverage, long start, long end) {
        this.coverage = coverage;
        this.start = start;
        this.end = end;
        this.dimension = dimension;
        this.stage = stage;
    }

    public static void encode(SyncEvolutionStagePacket msg, RegistryFriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.dimension);
        buf.writeInt(msg.stage);
        buf.writeFloat(msg.coverage);
        buf.writeLong(msg.start);
        buf.writeLong(msg.end);
    }

    public static SyncEvolutionStagePacket decode(RegistryFriendlyByteBuf buf) {
        return new SyncEvolutionStagePacket(buf.readResourceLocation(), buf.readInt(), buf.readFloat(), buf.readLong(), buf.readLong());
    }

    public static void handle(SyncEvolutionStagePacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> ClientEvolutionData.updateStage(msg.dimension, msg.stage, msg.coverage, msg.start, msg.end));

    }
}
