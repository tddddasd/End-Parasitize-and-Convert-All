package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;
import org.tdddd.epca.impl.client.ClientEvolutionData;

import java.util.function.Supplier;

public class SyncEvolutionStagePacket {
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

    public static void encode(SyncEvolutionStagePacket msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.dimension);
        buf.writeInt(msg.stage);
        buf.writeFloat(msg.coverage);
        buf.writeLong(msg.start);
        buf.writeLong(msg.end);
    }

    public static SyncEvolutionStagePacket decode(FriendlyByteBuf buf) {
        return new SyncEvolutionStagePacket(buf.readResourceLocation(), buf.readInt(), buf.readFloat(), buf.readLong(), buf.readLong());
    }

    public static void handle(SyncEvolutionStagePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientEvolutionData.updateStage(msg.dimension, msg.stage, msg.coverage, msg.start, msg.end));
        ctx.get().setPacketHandled(true);
    }
}
