package org.tdddd.epca.impl.network;
import org.tdddd.epca.impl.network.packet.c2s.*;
import org.tdddd.epca.impl.network.packet.s2c.*;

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
        var registrar = event.registrar("5");
        registrar.playToServer(FlightStatePacket.TYPE, FlightStatePacket.CODEC, FlightStatePacket::handle);
        registrar.playToServer(PlayerMotionPacket.TYPE, PlayerMotionPacket.CODEC, PlayerMotionPacket::handle);
        registrar.playToServer(KeyPacket.TYPE, KeyPacket.CODEC, KeyPacket::handle);
        registrar.playToClient(AcidWaterColorPacket.TYPE, AcidWaterColorPacket.CODEC, AcidWaterColorPacket::handle);
        registrar.playToServer(KeyPressPacket.TYPE, KeyPressPacket.CODEC, KeyPressPacket::handle);
        registrar.playToClient(EnderErosionSyncPacket.TYPE, EnderErosionSyncPacket.CODEC, EnderErosionSyncPacket::handle);
        registrar.playToClient(ClearErosionDisplayPacket.TYPE, ClearErosionDisplayPacket.CODEC, ClearErosionDisplayPacket::handle);
        registrar.playToClient(SyncEvolutionStagePacket.TYPE, SyncEvolutionStagePacket.CODEC, SyncEvolutionStagePacket::handle);
        registrar.playToClient(SyncNoteTabsPacket.TYPE, SyncNoteTabsPacket.CODEC, SyncNoteTabsPacket::handle);
        registrar.playToClient(ColorEffectPacket.TYPE, ColorEffectPacket.CODEC, ColorEffectPacket::handle);
        registrar.playToClient(InfestedSourcePacket.AddInfestedSourcePacket.TYPE, InfestedSourcePacket.AddInfestedSourcePacket.CODEC, InfestedSourcePacket.AddInfestedSourcePacket::handle);
        registrar.playToClient(InfestedSourcePacket.BatchInfestedSourcePacket.TYPE, InfestedSourcePacket.BatchInfestedSourcePacket.CODEC, InfestedSourcePacket.BatchInfestedSourcePacket::handle);
        registrar.playToClient(InfestedSourcePacket.RemoveInfestedSourcePacket.TYPE, InfestedSourcePacket.RemoveInfestedSourcePacket.CODEC, InfestedSourcePacket.RemoveInfestedSourcePacket::handle);
        registrar.playToServer(InfestedSourcePacket.RequestAllInfestedSourcesPacket.TYPE, InfestedSourcePacket.RequestAllInfestedSourcesPacket.CODEC, InfestedSourcePacket.RequestAllInfestedSourcesPacket::handle);
        registrar.playToClient(org.tdddd.epca.impl.network.packet.s2c.SyncLikeBiomesPacket.TYPE, org.tdddd.epca.impl.network.packet.s2c.SyncLikeBiomesPacket.CODEC, org.tdddd.epca.impl.network.packet.s2c.SyncLikeBiomesPacket::handle);
        registrar.playToClient(org.tdddd.epca.impl.network.packet.s2c.SyncLikeBiomeBatchPacket.TYPE, org.tdddd.epca.impl.network.packet.s2c.SyncLikeBiomeBatchPacket.CODEC, org.tdddd.epca.impl.network.packet.s2c.SyncLikeBiomeBatchPacket::handle);
        registrar.playToClient(org.tdddd.epca.impl.network.packet.s2c.RaidBarrierS2CPacket.TYPE, org.tdddd.epca.impl.network.packet.s2c.RaidBarrierS2CPacket.CODEC, org.tdddd.epca.impl.network.packet.s2c.RaidBarrierS2CPacket::handle);
        registrar.playToClient(SyncAllInfestedSourcesPacket.TYPE, SyncAllInfestedSourcesPacket.CODEC, SyncAllInfestedSourcesPacket::handle);
        registrar.playToClient(BiomassSyncPacket.TYPE, BiomassSyncPacket.CODEC, BiomassSyncPacket::handle);
        registrar.playToServer(VKeyStatePacket.TYPE, VKeyStatePacket.CODEC, VKeyStatePacket::handle);
        registrar.playToClient(SyncHiveLeadersPacket.TYPE, SyncHiveLeadersPacket.CODEC, SyncHiveLeadersPacket::handle);
        registrar.playToClient(SyncSoulProtectionPacket.TYPE, SyncSoulProtectionPacket.CODEC, SyncSoulProtectionPacket::handle);
        registrar.playToClient(SyncRitualAuraPacket.TYPE, SyncRitualAuraPacket.CODEC, SyncRitualAuraPacket::handle);
        registrar.playToClient(SyncArayaAuraPacket.TYPE, SyncArayaAuraPacket.CODEC, SyncArayaAuraPacket::handle);
        registrar.playToClient(SyncArayaFirePacket.TYPE, SyncArayaFirePacket.CODEC, SyncArayaFirePacket::handle);
        registrar.playToClient(SpawnArayaSlashPacket.TYPE, SpawnArayaSlashPacket.CODEC, SpawnArayaSlashPacket::handle);
        registrar.playToServer(HiveLeaderDecomposeParasitePacket.TYPE, HiveLeaderDecomposeParasitePacket.CODEC, HiveLeaderDecomposeParasitePacket::handle);
        registrar.playToClient(SyncNoteUnlocksPacket.TYPE, SyncNoteUnlocksPacket.CODEC, SyncNoteUnlocksPacket::handle);
        registrar.playToServer(NoteSyncRequestPacket.TYPE, NoteSyncRequestPacket.CODEC, NoteSyncRequestPacket::handle);
        registrar.playToServer(NoteDetailUnlockRequestPacket.TYPE, NoteDetailUnlockRequestPacket.CODEC, NoteDetailUnlockRequestPacket::handle);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload packet) {
        PacketDistributor.sendToPlayer(player, packet);
    }

    public static void sendToAll(CustomPacketPayload packet) {
        PacketDistributor.sendToAllPlayers(packet);
    }

    public static void sendToDimension(ServerLevel level, CustomPacketPayload packet) {
        PacketDistributor.sendToPlayersInDimension(level, packet);
    }

    public static void sendToServer(CustomPacketPayload packet) {
        PacketDistributor.sendToServer(packet);
    }

    public static void sendToAllTracking(CustomPacketPayload packet, LivingEntity entity) {
        PacketDistributor.sendToPlayersTrackingEntity(entity, packet);
    }

    public static void sendToAllTracking(Entity entity, CustomPacketPayload packet) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, packet);
    }
}
