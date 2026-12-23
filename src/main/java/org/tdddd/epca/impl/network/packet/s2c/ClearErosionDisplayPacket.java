package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.client.ClientErosionData;

import java.util.UUID;
import java.util.function.Supplier;

public class ClearErosionDisplayPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ClearErosionDisplayPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "clear_erosion_display_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClearErosionDisplayPacket> CODEC =
            StreamCodec.ofMember(ClearErosionDisplayPacket::encode, ClearErosionDisplayPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final UUID playerUUID;

    public ClearErosionDisplayPacket(UUID playerUUID) {
        this.playerUUID = playerUUID;
    }

    public static void encode(ClearErosionDisplayPacket packet, RegistryFriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerUUID);
    }

    public static ClearErosionDisplayPacket decode(RegistryFriendlyByteBuf buffer) {
        UUID playerUUID = buffer.readUUID();
        return new ClearErosionDisplayPacket(playerUUID);
    }

    public static void handle(ClearErosionDisplayPacket packet, IPayloadContext contextSupplier) {
        IPayloadContext context = contextSupplier;
        context.enqueueWork(() -> {

            if (context.flow() == net.minecraft.network.protocol.PacketFlow.CLIENTBOUND) {
                ClientErosionData.clearErosionData(packet.playerUUID);
            }
        });

    }

    public UUID getPlayerUUID() { return playerUUID; }
}
