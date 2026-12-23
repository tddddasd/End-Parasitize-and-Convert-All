package org.tdddd.epca.impl.network.packet.c2s;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.function.Supplier;

public class VKeyStatePacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<VKeyStatePacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "vkey_state_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, VKeyStatePacket> CODEC =
            StreamCodec.ofMember(VKeyStatePacket::encode, VKeyStatePacket::new);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final boolean pressed;

    public VKeyStatePacket(boolean pressed) {
        this.pressed = pressed;
    }

    public VKeyStatePacket(RegistryFriendlyByteBuf buf) {
        this.pressed = buf.readBoolean();
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(pressed);
    }

    public static void handle(VKeyStatePacket packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = ((net.minecraft.server.level.ServerPlayer) ctx.player());
            if (player != null) {
                player.getPersistentData().putBoolean("VKeyPressed", packet.pressed);
            }
        });

    }
}
