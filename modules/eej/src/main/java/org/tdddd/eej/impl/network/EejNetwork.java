package org.tdddd.eej.impl.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class EejNetwork {
    private EejNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("3");
        registrar.playToClient(PedestalItemSyncPacket.TYPE, PedestalItemSyncPacket.CODEC, PedestalItemSyncPacket::handle);
        registrar.playToClient(MobEnchantmentSyncPacket.TYPE, MobEnchantmentSyncPacket.CODEC, MobEnchantmentSyncPacket::handle);
        registrar.playToClient(AltarManaSyncPacket.TYPE, AltarManaSyncPacket.STREAM_CODEC, AltarManaSyncPacket::handle);
        registrar.playToClient(WandGlowPacket.TYPE, WandGlowPacket.STREAM_CODEC, WandGlowPacket::handle);
        registrar.playToServer(SmallItemFrameDataPacket.TYPE, SmallItemFrameDataPacket.CODEC, SmallItemFrameDataPacket::handle);
    }
}
