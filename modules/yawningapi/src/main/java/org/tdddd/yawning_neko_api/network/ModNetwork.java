package org.tdddd.yawning_neko_api.network;
import org.tdddd.yawning_neko_api.network.packet.AdaptationDataSyncPacket;
import org.tdddd.yawning_neko_api.network.packet.AdaptationEventSyncPacket;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ModNetwork {
    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("2");
        registrar.playToClient(AdaptationDataSyncPacket.TYPE, AdaptationDataSyncPacket.CODEC, AdaptationDataSyncPacket::handle);
        registrar.playToClient(AdaptationEventSyncPacket.TYPE, AdaptationEventSyncPacket.CODEC, AdaptationEventSyncPacket::handle);
    }

    public static void sendToAllTracking(CustomPacketPayload packet, LivingEntity entity) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, packet);
    }
}
