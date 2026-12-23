package org.tdddd.epca.impl.network.packet.c2s;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.function.Supplier;

public class HiveLeaderDecomposeParasitePacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<HiveLeaderDecomposeParasitePacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "hive_leader_decompose_parasite_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HiveLeaderDecomposeParasitePacket> CODEC =
            StreamCodec.ofMember(HiveLeaderDecomposeParasitePacket::encode, HiveLeaderDecomposeParasitePacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }


    public HiveLeaderDecomposeParasitePacket() {
    }

    public HiveLeaderDecomposeParasitePacket(RegistryFriendlyByteBuf buf) {
    }

    public static void encode(HiveLeaderDecomposeParasitePacket msg, RegistryFriendlyByteBuf buf) {
    }

    public static HiveLeaderDecomposeParasitePacket decode(RegistryFriendlyByteBuf buf) {
        return new HiveLeaderDecomposeParasitePacket();
    }

    public static void handle(HiveLeaderDecomposeParasitePacket msg, IPayloadContext ctx) {
        IPayloadContext context = ctx;
        context.enqueueWork(() -> {
            if (context.flow() != net.minecraft.network.protocol.PacketFlow.SERVERBOUND) {
                return;
            }
            ServerPlayer sender = ((net.minecraft.server.level.ServerPlayer) context.player());
            if (sender == null) {
                return;
            }
            HiveLeaderDecomposeParasiteHandler.handleRequest(sender);
        });

    }
}
