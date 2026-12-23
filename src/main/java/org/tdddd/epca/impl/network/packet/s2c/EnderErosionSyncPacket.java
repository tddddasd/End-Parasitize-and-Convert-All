package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.client.ClientErosionData;

import java.util.UUID;
import java.util.function.Supplier;

public class EnderErosionSyncPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<EnderErosionSyncPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "ender_erosion_sync_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EnderErosionSyncPacket> CODEC =
            StreamCodec.ofMember(EnderErosionSyncPacket::encode, EnderErosionSyncPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final UUID playerUUID;
    private final float erosionValue;
    private final int effectLevel;
    private final float maxHealth;
    private final float currentHealth;

    public EnderErosionSyncPacket(UUID playerUUID, float erosionValue, int effectLevel, float maxHealth, float currentHealth) {
        this.playerUUID = playerUUID;
        this.erosionValue = erosionValue;
        this.effectLevel = effectLevel;
        this.maxHealth = maxHealth;
        this.currentHealth = currentHealth;
    }

    public static void encode(EnderErosionSyncPacket packet, RegistryFriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerUUID);
        buffer.writeFloat(packet.erosionValue);
        buffer.writeInt(packet.effectLevel);
        buffer.writeFloat(packet.maxHealth);
        buffer.writeFloat(packet.currentHealth);
    }

    public static EnderErosionSyncPacket decode(RegistryFriendlyByteBuf buffer) {
        UUID playerUUID = buffer.readUUID();
        float erosionValue = buffer.readFloat();
        int effectLevel = buffer.readInt();
        float maxHealth = buffer.readFloat();
        float currentHealth = buffer.readFloat();
        return new EnderErosionSyncPacket(playerUUID, erosionValue, effectLevel, maxHealth, currentHealth);
    }

    public static void handle(EnderErosionSyncPacket packet, IPayloadContext contextSupplier) {
        IPayloadContext context = contextSupplier;
        context.enqueueWork(() -> {

            if (context.flow() == net.minecraft.network.protocol.PacketFlow.CLIENTBOUND) {
                ClientErosionData.setErosionData(
                        packet.playerUUID,
                        packet.erosionValue,
                        packet.effectLevel,
                        packet.maxHealth,
                        packet.currentHealth
                );
            }
        });

    }

    public UUID getPlayerUUID() { return playerUUID; }
    public float getErosionValue() { return erosionValue; }
    public int getEffectLevel() { return effectLevel; }
    public float getMaxHealth() { return maxHealth; }
    public float getCurrentHealth() { return currentHealth; }
}
