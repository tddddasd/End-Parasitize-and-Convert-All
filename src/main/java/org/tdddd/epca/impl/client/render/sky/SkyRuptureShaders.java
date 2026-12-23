package org.tdddd.epca.impl.client.render.sky;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.tdddd.epca.impl.epca;

import java.io.IOException;

public final class SkyRuptureShaders {

    public static ShaderInstance skyRuptureShader;
    public static Uniform uTime, uBreakAmount, uFade, uRayForward, uRayRight, uRayUp;

    private SkyRuptureShaders() {
    }

    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(),
                            ResourceLocation.fromNamespaceAndPath(epca.MODID, "sky_rupture"),
                            DefaultVertexFormat.POSITION),
                    shader -> {
                        skyRuptureShader = shader;
                        uTime = shader.getUniform("time");
                        uBreakAmount = shader.getUniform("breakAmount");
                        uFade = shader.getUniform("fade");
                        uRayForward = shader.getUniform("rayForward");
                        uRayRight = shader.getUniform("rayRight");
                        uRayUp = shader.getUniform("rayUp");
                        epca.LOGGER.info("[epca-render] sky rupture shader loaded");
                    }
            );
        } catch (IOException e) {
            throw new RuntimeException(
                    "EPCA: failed to load the sky rupture shader; check assets/" + epca.MODID + "/shaders/core/sky_rupture.*", e);
        }
    }
}
