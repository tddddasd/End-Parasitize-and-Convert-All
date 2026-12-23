package org.tdddd.eej.impl.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.eej.api.mob.IMobEnchantments;
import org.tdddd.eej.api.mob.MobEnchantment;
import org.tdddd.eej.api.mob.MobEnchantmentApi;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;


public class MobEnchantmentSyncPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<MobEnchantmentSyncPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("eej", "mob_enchantment_sync_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MobEnchantmentSyncPacket> CODEC =
            StreamCodec.ofMember(MobEnchantmentSyncPacket::encode, MobEnchantmentSyncPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final int entityId;
    private final List<MobEnchantment> entries;

    public MobEnchantmentSyncPacket(int entityId, List<MobEnchantment> entries) {
        this.entityId = entityId;
        this.entries = entries;
    }

    public static void encode(MobEnchantmentSyncPacket pkt, RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(pkt.entityId);
        buf.writeVarInt(pkt.entries.size());
        for (MobEnchantment entry : pkt.entries) {
            ResourceLocation id = entry.getEnchantment().unwrapKey().map(net.minecraft.resources.ResourceKey::location).orElse(null);
            buf.writeResourceLocation(id == null ? ResourceLocation.fromNamespaceAndPath("minecraft", "sharpness") : id);
            buf.writeVarInt(entry.getLevel());
            buf.writeVarInt(entry.getRemainingTicks());
        }
    }

    public static MobEnchantmentSyncPacket decode(RegistryFriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        int size = buf.readVarInt();
        List<MobEnchantment> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ResourceLocation id = buf.readResourceLocation();
            int level = buf.readVarInt();
            int ticks = buf.readVarInt();
            net.minecraft.core.Holder<Enchantment> enchantment = buf.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolder(id).orElse(null);
            if (enchantment != null) {
                entries.add(new MobEnchantment(enchantment, level, ticks));
            }
        }
        return new MobEnchantmentSyncPacket(entityId, entries);
    }

    public static void handle(MobEnchantmentSyncPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (Minecraft.getInstance().level == null) return;
            Entity entity = Minecraft.getInstance().level.getEntity(pkt.entityId);
            if (entity == null) return;
            IMobEnchantments data = MobEnchantmentApi.get(entity);
            if (data != null) {
                data.setAll(pkt.entries);
            }
        });

    }
}
