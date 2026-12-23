package me.ichun.mods.mobdismemberment.common.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Supplier;
import me.ichun.mods.mobdismemberment.client.ClientEvents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class DismemberPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<DismemberPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca_dismemberment", "dismember_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DismemberPacket> CODEC =
            StreamCodec.ofMember(DismemberPacket::encode, DismemberPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

   private final int entityId;

   public DismemberPacket(int entityId) {
      this.entityId = entityId;
   }

   public static void encode(DismemberPacket packet, RegistryFriendlyByteBuf buf) {
      buf.writeVarInt(packet.entityId);
   }

   public static DismemberPacket decode(RegistryFriendlyByteBuf buf) {
      return new DismemberPacket(buf.readVarInt());
   }

   public static void handle(DismemberPacket packet, IPayloadContext ctxSupplier) {
      IPayloadContext ctx = ctxSupplier;
      ctx.enqueueWork(() -> ClientEvents.dismemberById(packet.entityId));

   }
}
