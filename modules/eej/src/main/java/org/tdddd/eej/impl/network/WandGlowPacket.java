package org.tdddd.eej.impl.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.eej.impl.wand.client.WandGlowClient;

/**
 * Server -> client: "draw the white altar outline around {@code pos} for {@code durationMs} milliseconds".
 * Sent when the wand designates / changes a core altar and when the player makes a core altar glow.
 */
public class WandGlowPacket implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<WandGlowPacket> TYPE =
            new CustomPacketPayload.Type<>(org.tdddd.eej.impl.eej.asResource("wand_glow"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WandGlowPacket> STREAM_CODEC =
            CustomPacketPayload.codec(WandGlowPacket::encode, WandGlowPacket::new);

    private final BlockPos pos;
    private final int durationMs;

    public WandGlowPacket(BlockPos pos, int durationMs) {
        this.pos = pos.immutable();
        this.durationMs = durationMs;
    }

    public WandGlowPacket(RegistryFriendlyByteBuf buffer) {
        this.pos = buffer.readBlockPos();
        this.durationMs = buffer.readVarInt();
    }

    public void encode(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeVarInt(this.durationMs);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist != Dist.CLIENT) {
                return;
            }
            WandGlowClient.glow(this.pos, this.durationMs);
        });
    }
}
