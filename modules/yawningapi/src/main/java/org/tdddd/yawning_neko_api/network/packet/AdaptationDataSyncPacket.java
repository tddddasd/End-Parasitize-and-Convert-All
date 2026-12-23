package org.tdddd.yawning_neko_api.network.packet;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.yawning_neko_api.data.DamageAdaptation;

public class AdaptationDataSyncPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AdaptationDataSyncPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("yawning_neko_api", "adaptation_data_sync_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AdaptationDataSyncPacket> CODEC =
            StreamCodec.ofMember(AdaptationDataSyncPacket::encode, AdaptationDataSyncPacket::new);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

   private final int entityId;
   private final int adaptationLevel;
   private final String damageTypeKeyStr;
   private final int maxAdaptations;

   public AdaptationDataSyncPacket(int entityId, int adaptationLevel, String damageTypeKeyStr, int maxAdaptations) {
      this.entityId = entityId;
      this.adaptationLevel = adaptationLevel;
      this.damageTypeKeyStr = damageTypeKeyStr;
      this.maxAdaptations = maxAdaptations;
   }

   public AdaptationDataSyncPacket(RegistryFriendlyByteBuf buf) {
      this.entityId = buf.readInt();
      this.adaptationLevel = buf.readInt();
      this.damageTypeKeyStr = buf.readUtf();
      this.maxAdaptations = buf.readInt();
   }

   public void encode(RegistryFriendlyByteBuf buf) {
      buf.writeInt(this.entityId);
      buf.writeInt(this.adaptationLevel);
      buf.writeUtf(this.damageTypeKeyStr);
      buf.writeInt(this.maxAdaptations);
   }

   public void handle(IPayloadContext ctx) {
      ctx.enqueueWork(() -> {
         if (ctx.player().level().getEntity(this.entityId) instanceof LivingEntity living) {
            DamageAdaptation.updateClientAdaptationData(living, this.adaptationLevel, this.damageTypeKeyStr, this.maxAdaptations);
         }
      });

   }
}
