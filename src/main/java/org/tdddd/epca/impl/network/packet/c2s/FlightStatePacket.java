package org.tdddd.epca.impl.network.packet.c2s;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.overworld.registry.items.item.WingChestManager;

import java.util.UUID;
import java.util.function.Supplier;

public class FlightStatePacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FlightStatePacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "flight_state_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FlightStatePacket> CODEC =
            StreamCodec.ofMember(FlightStatePacket::toBytes, FlightStatePacket::new);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final boolean flying;
    private final UUID playerId;

    public FlightStatePacket(UUID playerId, boolean flying) {
        this.playerId = playerId;
        this.flying = flying;
    }

    public FlightStatePacket(RegistryFriendlyByteBuf buf) {
        this.playerId = buf.readUUID();
        this.flying = buf.readBoolean();
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(playerId);
        buf.writeBoolean(flying);
    }

    public void handle(IPayloadContext supplier) {
        IPayloadContext ctx = supplier;
        ctx.enqueueWork(() -> {
            if (((net.minecraft.server.level.ServerPlayer) ctx.player()) != null) {
                ServerLevel level = ((net.minecraft.server.level.ServerPlayer) ctx.player()).serverLevel();
                ServerPlayer player = (ServerPlayer) level.getPlayerByUUID(playerId);

                if (player != null) {
                    WingChestManager.syncFlightState(player, flying);
                }
            }
        });

    }
}
