package org.tdddd.epca.impl.client.render.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import java.util.*;
import java.util.function.Consumer;

/** Collect only world effects. GUI previews remain in their own framebuffer. */
public final class WorldShaderPass {
    private WorldShaderPass() {}
    private static final Map<RenderType,List<Consumer<VertexConsumer>>> batches = new LinkedHashMap<>();
    private static View gasView, slashView;
    private static Runnable slash;
    private static boolean collecting;

    private record View(Matrix4f model, Matrix4f projection) {
        static View capture() {
            return new View(new Matrix4f(RenderSystem.getModelViewMatrix()),
                    new Matrix4f(RenderSystem.getProjectionMatrix()));
        }
        void apply() {
            RenderSystem.getModelViewStack().last().pose().set(model);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
        }
    }

    public static void begin() {
        clear();
        ItemLayerLateRenderQueue.clear();
        collecting = true;
    }
    public static boolean collecting() { return collecting; }
    private static void clear() {
        collecting = false;
        batches.clear();
        gasView = slashView = null;
        slash = null;
    }
    public static void submit(RenderType type, Consumer<VertexConsumer> draw) {
        if (gasView == null) gasView = View.capture();
        batches.computeIfAbsent(type, k -> new ArrayList<>()).add(draw);
    }
    public static void slash(Runnable draw) {
        slashView = View.capture();
        slash = draw;
    }
    public static void finish() {
        collecting = false;
        if (slash == null && batches.isEmpty()) return;
        View previous = View.capture();
        try {
            LateRenderState.prepareMainTargetPass();
            if (gasView != null) {
                gasView.apply();
                var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
                batches.forEach((type, draws) -> {
                    VertexConsumer out = buffers.getBuffer(type);
                    for (var draw : draws) draw.accept(out);
                    buffers.endBatch(type);
                });
            }
            if (slash != null) {
                slashView.apply();
                slash.run();
            }
        } finally {
            clear();
            previous.apply();
            LateRenderState.finishMainTargetPass();
        }
    }
}
