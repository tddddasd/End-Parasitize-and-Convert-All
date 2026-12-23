package org.tdddd.eej.impl.network;

import org.tdddd.eej.impl.element.ItemCustomData;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.eej.impl.altar.item.SmallItemFrame;

import java.util.function.Supplier;

public class SmallItemFrameDataPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SmallItemFrameDataPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("eej", "small_item_frame_data_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SmallItemFrameDataPacket> CODEC =
            StreamCodec.ofMember(SmallItemFrameDataPacket::encode, SmallItemFrameDataPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final InteractionHand hand;
    private final String data;

    public SmallItemFrameDataPacket(InteractionHand hand, String data) {
        this.hand = hand;
        this.data = data;
    }

    public static void encode(SmallItemFrameDataPacket msg, RegistryFriendlyByteBuf buf) {
        buf.writeEnum(msg.hand);
        buf.writeUtf(msg.data);
    }

    public static SmallItemFrameDataPacket decode(RegistryFriendlyByteBuf buf) {
        return new SmallItemFrameDataPacket(
                buf.readEnum(InteractionHand.class),
                buf.readUtf()
        );
    }

    public static void handle(SmallItemFrameDataPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            Player player = ((net.minecraft.server.level.ServerPlayer) ctx.player());
            if (player != null) {
                ItemStack stack = player.getItemInHand(msg.hand);
                if (stack.getItem() instanceof SmallItemFrame) {
                    CompoundTag tag = ItemCustomData.readOrEmpty(stack);
                    tag.putString("item_data", msg.data);
                    ItemCustomData.write(stack, tag);
                }
            }
        });

    }
}
