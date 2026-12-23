package org.tdddd.epca.impl.network.packet.c2s;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;
import java.util.function.Supplier;

public class PlayerMotionPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PlayerMotionPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "player_motion_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerMotionPacket> CODEC =
            StreamCodec.ofMember(PlayerMotionPacket::toBytes, PlayerMotionPacket::new);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final UUID playerId;
    private final Vec3 motion;

    public PlayerMotionPacket(UUID playerId, Vec3 motion) {
        this.playerId = playerId;
        this.motion = motion;
    }

    public PlayerMotionPacket(RegistryFriendlyByteBuf buf) {
        this.playerId = buf.readUUID();
        this.motion = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(playerId);
        buf.writeDouble(motion.x);
        buf.writeDouble(motion.y);
        buf.writeDouble(motion.z);
    }

    public void handle(IPayloadContext supplier) {
        IPayloadContext ctx = supplier;
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ((net.minecraft.server.level.ServerPlayer) ctx.player());
            if (sender != null) {
                ServerPlayer targetPlayer = sender.server.getPlayerList().getPlayer(playerId);
                if (targetPlayer != null) {
                    targetPlayer.setDeltaMovement(motion);
                }
            }
        });

    }
}
