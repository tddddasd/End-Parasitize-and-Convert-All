package org.tdddd.epca.impl.network.packet.c2s;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.events.NoteUnlockEvents;

import java.util.function.Supplier;

/**
 * 「把笔记解锁状态发我一份」（C2S），空包。
 *
 * <p>客户端在打开笔记界面时发一次，服务端回 {@code SyncNoteUnlocksPacket}。
 * 这样即使玩家是在登录之后才解锁过（登录包早已发过），或者中途换了维度 / 重开了界面，
 * 打开书的那一刻客户端手里的解锁集合也一定是最新的。</p>
 */
public class NoteSyncRequestPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<NoteSyncRequestPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "note_sync_request_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NoteSyncRequestPacket> CODEC =
            StreamCodec.ofMember(NoteSyncRequestPacket::encode, NoteSyncRequestPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }


    public static void encode(NoteSyncRequestPacket msg, RegistryFriendlyByteBuf buf) {
    }

    public static NoteSyncRequestPacket decode(RegistryFriendlyByteBuf buf) {
        return new NoteSyncRequestPacket();
    }

    public static void handle(NoteSyncRequestPacket msg, IPayloadContext ctx) {
        IPayloadContext context = ctx;
        context.enqueueWork(() -> {
            if (context.flow() != net.minecraft.network.protocol.PacketFlow.SERVERBOUND) {
                return;
            }
            ServerPlayer sender = ((net.minecraft.server.level.ServerPlayer) context.player());
            if (sender == null) {
                return;
            }
            NoteUnlockEvents.syncTo(sender);
        });

    }
}
