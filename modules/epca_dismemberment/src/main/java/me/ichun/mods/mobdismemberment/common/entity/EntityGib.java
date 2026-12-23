package me.ichun.mods.mobdismemberment.common.entity;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import me.ichun.mods.mobdismemberment.common.MobDismemberment;
import me.ichun.mods.mobdismemberment.common.core.Config;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class EntityGib extends Entity {
   private static final AtomicInteger CLIENT_ID_COUNTER = new AtomicInteger(-1);
   public Object modelPart;
   public List<?> geoCubes;
   public Object geoBone;
   public ResourceLocation texture;
   public String partName;
   public float partOffsetX;
   public float partOffsetY;
   public float partOffsetZ;
   public float centerX;
   public float centerY;
   public float centerZ;
   public float pitchSpin;
   public float yawSpin;
   public int groundTime;
   public int age;
   public float renderAlpha = 1.0F;
   private int fadeStart = 40;
   public double motionX;
   public double motionY;
   public double motionZ;

   public EntityGib(EntityType<? extends EntityGib> entityType, Level level) {
      super(entityType, level);
      this.setId(CLIENT_ID_COUNTER.getAndDecrement());
      this.fadeStart = 40 + this.random.nextInt(20);
   }

   public EntityGib(Level level, LivingEntity parent, GibPart partData, Entity explo) {
      this((EntityType<? extends EntityGib>)MobDismemberment.GIB_ENTITY.get(), level);
      this.modelPart = partData.part;
      this.geoCubes = partData.geoCubes;
      this.geoBone = partData.geoBone;
      this.partName = partData.name;
      this.texture = partData.texture;
      this.partOffsetX = partData.offsetX;
      this.partOffsetY = partData.offsetY;
      this.partOffsetZ = partData.offsetZ;
      this.centerX = partData.centerX;
      this.centerY = partData.centerY;
      this.centerZ = partData.centerZ;
      AABB box = parent.getBoundingBox();
      double boxCenterX = (box.minX + box.maxX) * 0.5;
      double boxCenterY = (box.minY + box.maxY) * 0.5;
      double boxCenterZ = (box.minZ + box.maxZ) * 0.5;
      boolean gecko = this.geoCubes != null && !this.geoCubes.isEmpty();
      double posX = (gecko ? parent.getX() : boxCenterX) + this.partOffsetX;
      double posY = (gecko ? parent.getY() : boxCenterY) + this.partOffsetY;
      double posZ = (gecko ? parent.getZ() : boxCenterZ) + this.partOffsetZ;
      this.setPos(posX, posY, posZ);
      this.setYRot(parent.yBodyRot);
      this.setXRot(parent.getXRot());
      this.yRotO = parent.getYRot();
      this.xRotO = parent.getXRot();
      double dx = posX - boxCenterX;
      double dy = posY - boxCenterY;
      double dz = posZ - boxCenterZ;
      double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (len < 1.0E-4) {
         double angle = this.random.nextDouble() * Math.PI * 2.0;
         dx = Math.cos(angle);
         dy = 0.0;
         dz = Math.sin(angle);
         len = 1.0;
      }

      double speed = 0.38 + this.random.nextDouble() * 0.28;
      double motionX = parent.getDeltaMovement().x + dx / len * speed;
      double motionY = parent.getDeltaMovement().y + Math.max(0.12, dy / len * speed) + 0.1;
      double motionZ = parent.getDeltaMovement().z + dz / len * speed;
      float i = this.random.nextInt(45) + 5.0F + this.random.nextFloat();
      float j = this.random.nextInt(45) + 5.0F + this.random.nextFloat();
      if (this.random.nextInt(2) == 0) {
         i *= -1.0F;
      }

      if (this.random.nextInt(2) == 0) {
         j *= -1.0F;
      }

      this.pitchSpin = i * (float)(motionY + 0.3);
      this.yawSpin = j * (float)(Math.sqrt(Math.abs(motionX * motionZ)) + 0.3);
      if (explo != null) {
         double dist = Math.max(explo.distanceTo(parent) / 2.0, 0.1);
         dist = Math.pow(dist, 2.0);
         double mag;
         if (explo instanceof PrimedTnt || explo instanceof MinecartTNT) {
            mag = 4.0 / dist;
         } else if (explo instanceof Creeper creep) {
            mag = creep.isPowered() ? 6.0 / dist : 3.0 / dist;
         } else {
            mag = 1.0;
         }

         mag = Math.pow(mag, 2.0) * 0.2;
         double mag2 = posY - explo.getY();
         motionX *= mag;
         motionY = mag2 * 0.4 + 0.22;
         motionZ *= mag;
      }

      this.motionX = motionX;
      this.motionY = motionY;
      this.motionZ = motionZ;
   }

   public void tick() {
      this.xo = this.getX();
      this.yo = this.getY();
      this.zo = this.getZ();
      this.yRotO = this.getYRot();
      this.xRotO = this.getXRot();
      this.age++;
      this.motionY -= 0.08;
      this.move(MoverType.SELF, new Vec3(this.motionX, this.motionY, this.motionZ));
      this.motionY *= 0.98;
      this.motionX *= 0.91;
      this.motionZ *= 0.91;
      if (this.isInWater()) {
         this.motionY = 0.3;
         this.pitchSpin = 0.0F;
         this.yawSpin = 0.0F;
      }

      if (!this.onGround() && !this.isInWater()) {
         this.setXRot(this.getXRot() + this.pitchSpin);
         this.setYRot(this.getYRot() + this.yawSpin);
         this.pitchSpin *= 0.98F;
         this.yawSpin *= 0.98F;
      } else {
         this.setXRot(this.getXRot() + (-90.0F - this.getXRot() % 360.0F) / 2.0F);
         this.motionY *= 0.8;
         this.motionX *= 0.8;
         this.motionZ *= 0.8;
         this.groundTime++;
      }

      if (this.age > this.fadeStart) {
         this.renderAlpha = 1.0F - (this.age - this.fadeStart) / 20.0F;
         if (this.renderAlpha <= 0.0F) {
            this.discard();
            return;
         }
      }

      if (this.age > (Integer)Config.GIB_TIME.get()) {
         this.discard();
      }
   }

   public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
      return false;
   }

   public boolean isAlive() {
      return !this.isRemoved();
   }

   public boolean isPushable() {
      return true;
   }

   public boolean isPickable() {
      return true;
   }

   public void push(Entity entity) {
      if (entity != this && !(entity instanceof EntityGib)) {
         double dx = entity.getX() - this.getX();
         double dz = entity.getZ() - this.getZ();
         double dist = Math.max(dx * dx + dz * dz, 0.01);
         dx /= dist;
         dz /= dist;
         this.motionX -= dx * 0.1;
         this.motionZ -= dz * 0.1;
         this.motionY += 0.05;
      }
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder dataBuilder) {
   }

   public boolean saveAsPassenger(CompoundTag tag) {
      return false;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 4096.0;
   }

   public float getInterpolatedYaw(float partialTicks) {
      return Mth.lerp(partialTicks, this.yRotO, this.getYRot());
   }

   public float getInterpolatedPitch(float partialTicks) {
      return Mth.lerp(partialTicks, this.xRotO, this.getXRot());
   }
}
