package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.client.WaterColorEffectsManager;
import org.tdddd.epca.impl.overworld.data.InfestedBlockManager;

import java.util.function.Supplier;

public class InfestedSourcePacket {
    public static class AddInfestedSourcePacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AddInfestedSourcePacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "add_infested_source_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AddInfestedSourcePacket> CODEC =
            StreamCodec.ofMember(AddInfestedSourcePacket::encode, AddInfestedSourcePacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

        private final BlockPos pos;

        public AddInfestedSourcePacket(BlockPos pos) {
            this.pos = pos;
        }

        public void encode(RegistryFriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
        }

        public static AddInfestedSourcePacket decode(RegistryFriendlyByteBuf buf) {
            return new AddInfestedSourcePacket(buf.readBlockPos());
        }

        public void handle(IPayloadContext ctx) {
            ctx.enqueueWork(() -> {

                WaterColorEffectsManager.addInfestedSource(pos);
            });

        }
    }

    public static class RemoveInfestedSourcePacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RemoveInfestedSourcePacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "remove_infested_source_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RemoveInfestedSourcePacket> CODEC =
            StreamCodec.ofMember(RemoveInfestedSourcePacket::encode, RemoveInfestedSourcePacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

        private final BlockPos pos;

        public RemoveInfestedSourcePacket(BlockPos pos) {
            this.pos = pos;
        }
        public void encode(RegistryFriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
        }

        public static RemoveInfestedSourcePacket decode(RegistryFriendlyByteBuf buf) {
            return new RemoveInfestedSourcePacket(buf.readBlockPos());
        }

        public void handle(IPayloadContext ctx) {
            ctx.enqueueWork(() -> {

                WaterColorEffectsManager.removeInfestedSource(pos);
            });

        }
    }

    public static class RequestAllInfestedSourcesPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RequestAllInfestedSourcesPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "request_all_infested_sources_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestAllInfestedSourcesPacket> CODEC =
            StreamCodec.ofMember(RequestAllInfestedSourcesPacket::encode, RequestAllInfestedSourcesPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

        public void encode(RegistryFriendlyByteBuf buf) {

        }

        public static RequestAllInfestedSourcesPacket decode(RegistryFriendlyByteBuf buf) {
            return new RequestAllInfestedSourcesPacket();
        }

        public void handle(IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                ServerPlayer player = (ServerPlayer) ctx.player();
                if (player != null) {
                    InfestedBlockManager.syncAllToPlayer(player);
                }
            });

        }
    }

    public static class BatchInfestedSourcePacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BatchInfestedSourcePacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "batch_infested_source_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BatchInfestedSourcePacket> CODEC =
            StreamCodec.ofMember(BatchInfestedSourcePacket::encode, BatchInfestedSourcePacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

        private final java.util.List<BlockPos> added;
        private final java.util.List<BlockPos> removed;

        public BatchInfestedSourcePacket(java.util.List<BlockPos> added, java.util.List<BlockPos> removed) {
            this.added = added;
            this.removed = removed;
        }

        public void encode(RegistryFriendlyByteBuf buf) {
            buf.writeVarInt(this.added.size());
            for (BlockPos pos : this.added) {
                buf.writeBlockPos(pos);
            }
            buf.writeVarInt(this.removed.size());
            for (BlockPos pos : this.removed) {
                buf.writeBlockPos(pos);
            }
        }

        public static BatchInfestedSourcePacket decode(RegistryFriendlyByteBuf buf) {
            int addCount = buf.readVarInt();
            java.util.List<BlockPos> added = new java.util.ArrayList<>(addCount);
            for (int i = 0; i < addCount; i++) {
                added.add(buf.readBlockPos());
            }
            int removeCount = buf.readVarInt();
            java.util.List<BlockPos> removed = new java.util.ArrayList<>(removeCount);
            for (int i = 0; i < removeCount; i++) {
                removed.add(buf.readBlockPos());
            }
            return new BatchInfestedSourcePacket(added, removed);
        }

        public void handle(IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                for (BlockPos pos : this.removed) {
                    WaterColorEffectsManager.removeInfestedSource(pos);
                }
                for (BlockPos pos : this.added) {
                    WaterColorEffectsManager.addInfestedSource(pos);
                }
            });

        }
    }
}
