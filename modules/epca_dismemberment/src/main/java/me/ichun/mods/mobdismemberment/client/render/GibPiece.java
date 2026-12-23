package me.ichun.mods.mobdismemberment.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import me.ichun.mods.mobdismemberment.common.entity.GibPart;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoCube;

public class GibPiece {
   private static final double MIN_PIXEL_SIZE = 0.35;
   private static final int REST_RECHECK_TICKS = 8;
   public Object modelPart;
   public List<?> geoCubes;
   public ResourceLocation texture;
   public float centerX;
   public float centerY;
   public float centerZ;
   public float halfX = 0.25F;
   public float halfY = 0.25F;
   public float halfZ = 0.25F;
   public double x;
   public double y;
   public double z;
   public double xo;
   public double yo;
   public double zo;
   public double motionX;
   public double motionY;
   public double motionZ;
   public float yaw;
   public float pitch;
   public float yawO;
   public float pitchO;
   public float pitchSpin;
   public float yawSpin;
   public int age;
   private final int fadeStart;
   public float alpha = 1.0F;
   private boolean resting;
   private int restRecheck;

   public GibPiece(ClientLevel level, LivingEntity parent, GibPart part, Entity explo) {
      this.modelPart = part.part;
      this.geoCubes = part.geoCubes;
      this.texture = part.texture;
      this.centerX = part.centerX;
      this.centerY = part.centerY;
      this.centerZ = part.centerZ;
      this.halfX = part.halfX;
      this.halfY = part.halfY;
      this.halfZ = part.halfZ;
      boolean gecko = this.geoCubes != null && !this.geoCubes.isEmpty();
      AABB box = parent.getBoundingBox();
      double cx = (box.minX + box.maxX) * 0.5;
      double cy = (box.minY + box.maxY) * 0.5;
      double cz = (box.minZ + box.maxZ) * 0.5;
      this.x = (gecko ? parent.getX() : cx) + part.offsetX;
      this.y = (gecko ? parent.getY() : cy) + part.offsetY;
      this.z = (gecko ? parent.getZ() : cz) + part.offsetZ;
      double dx = this.x - cx;
      double dy = this.y - cy;
      double dz = this.z - cz;
      double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (len < 1.0E-4) {
         double angle = parent.getRandom().nextDouble() * Math.PI * 2.0;
         dx = Math.cos(angle);
         dy = 0.0;
         dz = Math.sin(angle);
         len = 1.0;
      }

      double speed = 0.38 + parent.getRandom().nextDouble() * 0.28;
      this.motionX = parent.getDeltaMovement().x + dx / len * speed;
      this.motionY = parent.getDeltaMovement().y + Math.max(0.12, dy / len * speed) + 0.1;
      this.motionZ = parent.getDeltaMovement().z + dz / len * speed;
      this.yaw = this.yawO = parent.yBodyRot;
      this.pitch = this.pitchO = parent.getXRot();
      this.pitchSpin = parent.getRandom().nextFloat() * 40.0F - 20.0F;
      this.yawSpin = parent.getRandom().nextFloat() * 40.0F - 20.0F;
      this.fadeStart = 40 + parent.getRandom().nextInt(20);
   }

   public boolean tick(ClientLevel level) {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      this.yawO = this.yaw;
      this.pitchO = this.pitch;
      this.age++;
      if (this.resting) {
         if (--this.restRecheck <= 0) {
            this.restRecheck = 8;
            BlockPos below = BlockPos.containing(this.x, this.y - this.halfY - 0.05, this.z);
            BlockState state = level.getBlockState(below);
            if (state.blocksMotion()) {
               this.y = below.getY() + 1.0 + this.halfY;
            } else {
               this.resting = false;
            }
         }

         if (this.age > this.fadeStart) {
            this.alpha = 1.0F - (this.age - this.fadeStart) / 20.0F;
         }

         return this.alpha > 0.0F;
      } else {
         this.motionY -= 0.08;
         if (level.getBlockState(BlockPos.containing(this.x + Math.signum(this.motionX) * this.halfX + this.motionX, this.y, this.z)).blocksMotion()) {
            this.motionX = 0.0;
         }

         if (level.getBlockState(BlockPos.containing(this.x, this.y, this.z + Math.signum(this.motionZ) * this.halfZ + this.motionZ)).blocksMotion()) {
            this.motionZ = 0.0;
         }

         this.x = this.x + this.motionX;
         this.z = this.z + this.motionZ;
         this.y = this.y + this.motionY;
         BlockPos below = BlockPos.containing(this.x, this.y - this.halfY - 0.05, this.z);
         BlockState state = level.getBlockState(below);
         boolean ground = state.blocksMotion();
         if (ground) {
            this.y = below.getY() + 1.0 + this.halfY;
            this.motionY *= 0.8;
            this.motionX *= 0.8;
            this.motionZ *= 0.8;
            double restSpeed = Math.abs(this.motionX) + Math.abs(this.motionY) + Math.abs(this.motionZ);
            if (restSpeed < 0.02) {
               this.motionX = 0.0;
               this.motionY = 0.0;
               this.motionZ = 0.0;
               this.resting = true;
               this.restRecheck = 8;
            }
         } else {
            this.pitch = this.pitch + this.pitchSpin;
            this.yaw = this.yaw + this.yawSpin;
            this.pitchSpin *= 0.98F;
            this.yawSpin *= 0.98F;
         }

         this.motionY *= 0.98;
         this.motionX *= 0.91;
         this.motionZ *= 0.91;
         if (this.age > this.fadeStart) {
            this.alpha = 1.0F - (this.age - this.fadeStart) / 20.0F;
         }

         return this.alpha > 0.0F;
      }
   }

   public boolean isVisible(Vec3 cam, Vec3 forward, double pxPerUnit, float partialTick) {
      float px = (float)(this.xo + (this.x - this.xo) * partialTick);
      float py = (float)(this.yo + (this.y - this.yo) * partialTick);
      float pz = (float)(this.zo + (this.z - this.zo) * partialTick);
      double dx = px - cam.x;
      double dy = py - cam.y;
      double dz = pz - cam.z;
      float radius = Math.max(this.halfX, Math.max(this.halfY, this.halfZ)) + 0.05F;
      if (Float.isFinite(radius) && !(this.alpha <= 0.0F)) {
         double along = dx * forward.x + dy * forward.y + dz * forward.z;
         if (along < -radius) {
            return false;
         } else {
            double distSq = dx * dx + dy * dy + dz * dz;
            return distSq < 1.0E-6 ? true : radius * pxPerUnit / Math.sqrt(distSq) >= 0.35;
         }
      } else {
         return false;
      }
   }

   public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, float partialTick) {
      poseStack.pushPose();
      double rx = this.xo + (this.x - this.xo) * partialTick;
      double ry = this.yo + (this.y - this.yo) * partialTick;
      double rz = this.zo + (this.z - this.zo) * partialTick;
      poseStack.translate(rx, ry, rz);
      poseStack.translate(-this.centerX / 16.0F, -this.centerY / 16.0F, -this.centerZ / 16.0F);
      if (this.geoCubes == null || this.geoCubes.isEmpty()) {
         poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
      }

      poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(partialTick, this.yawO, this.yaw)));
      poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, this.pitchO, this.pitch)));
      VertexConsumer consumer = buffer.getBuffer(GibRenderHelper.renderTypeFor(this.texture));
      if (this.geoCubes != null) {
         for (Object cube : this.geoCubes) {
            if (cube instanceof GeoCube geoCube) {
               GibRenderHelper.GEO_RENDERER.renderCube(poseStack, geoCube, consumer, packedLight, OverlayTexture.NO_OVERLAY, net.minecraft.util.FastColor.ARGB32.color((int)(this.alpha * 255), 255, 255, 255));
            }
         }
      } else if (this.modelPart instanceof ModelPart part) {
         float ox = part.x;
         float oy = part.y;
         float oz = part.z;
         float xr = part.xRot;
         float yr = part.yRot;
         float zr = part.zRot;
         part.x = 0.0F;
         part.y = 0.0F;
         part.z = 0.0F;
         part.xRot = 0.0F;
         part.yRot = 0.0F;
         part.zRot = 0.0F;
         part.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, net.minecraft.util.FastColor.ARGB32.color((int)(this.alpha * 255), 255, 255, 255));
         part.x = ox;
         part.y = oy;
         part.z = oz;
         part.xRot = xr;
         part.yRot = yr;
         part.zRot = zr;
      }

      poseStack.popPose();
   }
}
