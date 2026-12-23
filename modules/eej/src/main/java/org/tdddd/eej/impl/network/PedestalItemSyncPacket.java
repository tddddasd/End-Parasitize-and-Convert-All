package org.tdddd.eej.impl.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.eej.impl.altar.blockentity.PackedMudPedestalBlockEntity;

import java.util.function.Supplier;

public class PedestalItemSyncPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PedestalItemSyncPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("eej", "pedestal_item_sync_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PedestalItemSyncPacket> CODEC =
            StreamCodec.ofMember(PedestalItemSyncPacket::encode, PedestalItemSyncPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final BlockPos pos;
    private final ItemStack stack;

    public PedestalItemSyncPacket(BlockPos pos, ItemStack stack) {
        this.pos = pos;
        this.stack = stack.copy();
    }

    public static void encode(PedestalItemSyncPacket pkt, RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(pkt.pos);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, pkt.stack);
    }

    public static PedestalItemSyncPacket decode(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        return new PedestalItemSyncPacket(pos, stack);
    }

    public static void handle(PedestalItemSyncPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (Minecraft.getInstance().level != null) {
                var be = Minecraft.getInstance().level.getBlockEntity(pkt.pos);
                if (be instanceof PackedMudPedestalBlockEntity pedestal) {
                    pedestal.syncItem(pkt.stack);
                }
            }
        });

    }
}
