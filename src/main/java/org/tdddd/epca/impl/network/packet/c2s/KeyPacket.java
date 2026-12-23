package org.tdddd.epca.impl.network.packet.c2s;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.overworld.registry.items.item.DiseasedHeart;
import org.tdddd.epca.impl.overworld.registry.items.item.InfestedFlesh;
import org.tdddd.epca.impl.overworld.registry.items.item.LivingArmorBox;
import org.tdddd.epca.impl.overworld.registry.items.item.ParasiteViscera;

import java.util.function.Supplier;

public class KeyPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<KeyPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "key_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, KeyPacket> CODEC =
            StreamCodec.ofMember(KeyPacket::toBytes, KeyPacket::new);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }


    public KeyPacket() {

    }

    public KeyPacket(RegistryFriendlyByteBuf buf) {

    }

    public void toBytes(RegistryFriendlyByteBuf buf) {

    }

    public boolean handle(IPayloadContext supplier) {
        IPayloadContext context = supplier;
        context.enqueueWork(() -> {

            ServerPlayer player = ((net.minecraft.server.level.ServerPlayer) context.player());
            if (player != null) {

                handleKeyAction(player);
            }
        });
        return true;
    }

    private void handleKeyAction(ServerPlayer player) {

        ItemStack mainHandItem = player.getMainHandItem();
        ItemStack offHandItem = player.getOffhandItem();

        if (!mainHandItem.isEmpty() && (mainHandItem.has(net.minecraft.core.component.DataComponents.FOOD) || mainHandItem.getItem() instanceof InfestedFlesh || mainHandItem.getItem() instanceof DiseasedHeart
                || mainHandItem.getItem() instanceof ParasiteViscera) &&
                offHandItem.getItem() instanceof LivingArmorBox) {

            LivingArmorBox box = (LivingArmorBox) offHandItem.getItem();
            box.handleLeftClickInGUI(player, offHandItem, mainHandItem);
        }

        else if (!offHandItem.isEmpty() && (offHandItem.has(net.minecraft.core.component.DataComponents.FOOD) || offHandItem.getItem() instanceof InfestedFlesh || offHandItem.getItem() instanceof DiseasedHeart
                || offHandItem.getItem() instanceof ParasiteViscera) &&
                mainHandItem.getItem() instanceof LivingArmorBox) {

            LivingArmorBox box = (LivingArmorBox) mainHandItem.getItem();
            box.handleLeftClickInGUI(player, mainHandItem, offHandItem);
        }
    }
}
