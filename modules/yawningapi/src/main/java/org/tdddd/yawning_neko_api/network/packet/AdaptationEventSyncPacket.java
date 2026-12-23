package org.tdddd.yawning_neko_api.network.packet;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.yawning_neko_api.client.AdaptationClientSync;

public class AdaptationEventSyncPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AdaptationEventSyncPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("yawning_neko_api", "adaptation_event_sync_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AdaptationEventSyncPacket> CODEC =
            StreamCodec.ofMember(AdaptationEventSyncPacket::encode, AdaptationEventSyncPacket::new);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

   private final int entityId;
   private final int eventType;

   public AdaptationEventSyncPacket(int entityId, int eventType) {
      this.entityId = entityId;
      this.eventType = eventType;
   }

   public AdaptationEventSyncPacket(RegistryFriendlyByteBuf buf) {
      this.entityId = buf.readInt();
      this.eventType = buf.readInt();
   }

   public void encode(RegistryFriendlyByteBuf buf) {
      buf.writeInt(this.entityId);
      buf.writeInt(this.eventType);
   }

   public void handle(IPayloadContext ctx) {
      ctx.enqueueWork(() -> {
         if (FMLEnvironment.dist.isClient()) {
            AdaptationClientSync.apply(this.entityId, this.eventType);
         }
      });

   }
}
