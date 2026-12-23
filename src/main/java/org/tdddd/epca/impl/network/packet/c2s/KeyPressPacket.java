package org.tdddd.epca.impl.network.packet.c2s;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.events.KeyInputHandler;

import java.util.UUID;
import java.util.function.Supplier;

public class KeyPressPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<KeyPressPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "key_press_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, KeyPressPacket> CODEC =
            StreamCodec.ofMember(KeyPressPacket::encode, KeyPressPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }

    private final UUID playerId;
    private final boolean spacePressed;
    private final boolean shiftPressed;

    public KeyPressPacket(UUID playerId, boolean spacePressed, boolean shiftPressed) {
        this.playerId = playerId;
        this.spacePressed = spacePressed;
        this.shiftPressed = shiftPressed;
    }

    public static void encode(KeyPressPacket packet, RegistryFriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerId);
        buffer.writeBoolean(packet.spacePressed);
        buffer.writeBoolean(packet.shiftPressed);
    }

    public static KeyPressPacket decode(RegistryFriendlyByteBuf buffer) {
        return new KeyPressPacket(buffer.readUUID(),
                buffer.readBoolean(),
                buffer.readBoolean());
    }

    public static void handle(KeyPressPacket packet, IPayloadContext contextSupplier) {
        IPayloadContext context = contextSupplier;
        context.enqueueWork(() -> {

            if (context.flow() != net.minecraft.network.protocol.PacketFlow.SERVERBOUND) {
                return;
            }

            KeyInputHandler.updateKeyState(
                    packet.playerId,
                    packet.spacePressed,
                    packet.shiftPressed
            );
        });

    }
}
