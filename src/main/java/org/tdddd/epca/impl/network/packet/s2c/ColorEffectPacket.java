package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.client.ClientColorEffect;

import java.util.function.Supplier;

public class ColorEffectPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ColorEffectPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "color_effect_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ColorEffectPacket> CODEC =
            StreamCodec.ofMember(ColorEffectPacket::encode, ColorEffectPacket::new);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }


    public static final int DEFAULT_DURATION = 10;

    private final int entityId;
    private final int type;
    private final int duration;

    public ColorEffectPacket(LivingEntity entity, int type) {
        this(entity, type, DEFAULT_DURATION);
    }

    public ColorEffectPacket(LivingEntity entity, int type, int duration) {
        this.entityId = entity.getId();
        this.type = type;
        this.duration = duration;
    }

    public ColorEffectPacket(RegistryFriendlyByteBuf buf) {
        this.entityId = buf.readInt();
        this.type = buf.readInt();
        this.duration = buf.readInt();
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeInt(type);
        buf.writeInt(duration);
    }

    public static void handle(ColorEffectPacket packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {

            ClientColorEffect.setEffect(packet.entityId, packet.type, packet.duration);
        });

    }
}
