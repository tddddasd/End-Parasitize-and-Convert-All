package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.client.WaterColorEffectsManager;

import java.util.function.Supplier;

public class AcidWaterColorPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AcidWaterColorPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "acid_water_color_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AcidWaterColorPacket> CODEC =
            StreamCodec.ofMember(AcidWaterColorPacket::encode, AcidWaterColorPacket::new);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final BlockPos waterPos;
    private final BlockPos acidPos;
    private final int distance;
    private final boolean add;

    public AcidWaterColorPacket(BlockPos waterPos, BlockPos acidPos, int distance, boolean add) {
        this.waterPos = waterPos;
        this.acidPos = acidPos;
        this.distance = distance;
        this.add = add;
    }

    public AcidWaterColorPacket(RegistryFriendlyByteBuf buf) {
        this.waterPos = buf.readBlockPos();
        this.acidPos = buf.readBlockPos();
        this.distance = buf.readInt();
        this.add = buf.readBoolean();
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(waterPos);
        buf.writeBlockPos(acidPos);
        buf.writeInt(distance);
        buf.writeBoolean(add);
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            if (add) {
                WaterColorEffectsManager.updateClientEffect(waterPos, acidPos, distance);
            } else {
                WaterColorEffectsManager.removeClientEffect(waterPos);
            }
        });

    }
}
