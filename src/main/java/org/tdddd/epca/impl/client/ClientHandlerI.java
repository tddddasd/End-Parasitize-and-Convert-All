package org.tdddd.epca.impl.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.network.ModNetwork;
import org.tdddd.epca.impl.network.packet.c2s.KeyPacket;
import net.minecraft.client.Minecraft;
import org.tdddd.epca.impl.network.packet.c2s.VKeyStatePacket;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientHandlerI {
    @SubscribeEvent
    public static void onKeyInput0(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            if (event.getKey() == GLFW.GLFW_KEY_V && event.getAction() == GLFW.GLFW_PRESS) {
                ModNetwork.sendToServer(new KeyPacket());
            }
            if (event.getKey() == GLFW.GLFW_KEY_V) {
                boolean pressed = event.getAction() != GLFW.GLFW_RELEASE;
                ModNetwork.sendToServer(new VKeyStatePacket(pressed));
            }
        }
    }
}
