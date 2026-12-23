package me.ichun.mods.mobdismemberment.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import me.ichun.mods.mobdismemberment.common.entity.GibPart;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.bus.api.SubscribeEvent;

public final class GibRenderer {
   private static final List<GibPiece> PIECES = new ArrayList<>();

   public static void add(ClientLevel level, LivingEntity parent, List<GibPart> parts, Entity explo) {
      for (GibPart part : parts) {
         PIECES.add(new GibPiece(level, parent, part, explo));
      }
   }

   @SubscribeEvent
   public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
      if (true) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null && !mc.isPaused()) {
            Iterator<GibPiece> it = PIECES.iterator();

            while (it.hasNext()) {
               if (!it.next().tick(level)) {
                  it.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void render(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES && !PIECES.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            PoseStack poseStack = event.getPoseStack();
            Camera camera = event.getCamera();
            Vec3 cam = camera.getPosition();
            Vec3 forward = Vec3.directionFromRotation(camera.getXRot(), camera.getYRot());
            float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            double pxPerUnit = pixelScalePerUnit(mc);
            BufferSource buffer = mc.renderBuffers().bufferSource();
            poseStack.pushPose();
            poseStack.translate(-cam.x, -cam.y, -cam.z);
            int i = 0;

            for (int size = PIECES.size(); i < size; i++) {
               GibPiece piece = PIECES.get(i);
               if (piece.isVisible(cam, forward, pxPerUnit, partialTick)) {
                  piece.render(poseStack, buffer, 15728880, partialTick);
               }
            }

            poseStack.popPose();
            buffer.endBatch();
         }
      }
   }

   private static double pixelScalePerUnit(Minecraft mc) {
      float fov;
      try {
         fov = ((Integer)mc.options.fov().get()).intValue();
      } catch (Throwable var4) {
         fov = 70.0F;
      }

      fov = Mth.clamp(fov, 20.0F, 150.0F);
      double tanHalf = Math.tan(Math.toRadians(fov) * 0.5);
      return tanHalf <= 1.0E-4 ? 1000.0 : mc.getWindow().getHeight() / (2.0 * tanHalf);
   }

   private GibRenderer() {
   }
}
