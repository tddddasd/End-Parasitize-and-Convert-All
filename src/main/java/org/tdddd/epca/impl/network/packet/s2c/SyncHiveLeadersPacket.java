package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public class SyncHiveLeadersPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncHiveLeadersPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "sync_hive_leaders_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncHiveLeadersPacket> CODEC =
            StreamCodec.ofMember(SyncHiveLeadersPacket::encode, SyncHiveLeadersPacket::new);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final Set<UUID> leaders;

    public SyncHiveLeadersPacket(Set<UUID> leaders) {
        this.leaders = new HashSet<>(leaders);
    }

    public SyncHiveLeadersPacket(RegistryFriendlyByteBuf buf) {
        int size = buf.readInt();
        leaders = new HashSet<>(size);
        for (int i = 0; i < size; i++) {
            leaders.add(buf.readUUID());
        }
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeInt(leaders.size());
        for (UUID uuid : leaders) {
            buf.writeUUID(uuid);
        }
    }

    public static void handle(SyncHiveLeadersPacket packet, IPayloadContext ctx) {

    }
}
