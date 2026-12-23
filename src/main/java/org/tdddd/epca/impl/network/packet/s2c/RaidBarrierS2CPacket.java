package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.tdddd.epca.impl.client.render.ClientRaidBarriers;
import org.tdddd.epca.impl.network.ModNetwork;
import org.tdddd.epca.impl.overworld.raid.InfestedRaidBarrierData;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class RaidBarrierS2CPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RaidBarrierS2CPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "raid_barrier_s2_cpacket"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RaidBarrierS2CPacket> CODEC =
            StreamCodec.ofMember(RaidBarrierS2CPacket::encode, RaidBarrierS2CPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final List<InfestedRaidBarrierData.Barrier> barriers;

    public RaidBarrierS2CPacket(List<InfestedRaidBarrierData.Barrier> barriers) {
        this.barriers = List.copyOf(barriers);
    }

    public static void sendAll(ServerLevel level, InfestedRaidBarrierData data) {
        ModNetwork.sendToDimension(level, new RaidBarrierS2CPacket(data.all()));
    }

    public static void sendTo(ServerPlayer player, InfestedRaidBarrierData data) {
        ModNetwork.sendToPlayer(player, new RaidBarrierS2CPacket(data.all()));
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(this.barriers.size());
        for (InfestedRaidBarrierData.Barrier b : this.barriers) {
            buf.writeResourceLocation(b.dimension());
            buf.writeBlockPos(b.center());
            buf.writeDouble(b.radius());
            buf.writeLong(b.startMillis());
            buf.writeLong(b.endMillis());
        }
    }

    public static RaidBarrierS2CPacket decode(RegistryFriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<InfestedRaidBarrierData.Barrier> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            ResourceLocation dim = buf.readResourceLocation();
            BlockPos center = buf.readBlockPos();
            double radius = buf.readDouble();
            long start = buf.readLong();
            long end = buf.readLong();
            list.add(new InfestedRaidBarrierData.Barrier(dim, center, radius, start, end));
        }
        return new RaidBarrierS2CPacket(list);
    }

    public void handle(IPayloadContext ctx) {
        ctx.enqueueWork(() -> ClientRaidBarriers.replace(this.barriers));

    }
}
