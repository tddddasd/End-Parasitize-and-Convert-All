package me.ichun.mods.mobdismemberment.client.particle;

import me.ichun.mods.mobdismemberment.common.core.Config;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

public class ParticleBlood extends TextureSheetParticle {
   public ParticleBlood(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, boolean isPlayer, SpriteSet sprites) {
      super(level, x, y, z);
      this.gravity = 0.06F;
      this.rCol = 1.0F;
      this.gCol = Config.GREEN_BLOOD.get() && !isPlayer ? 1.0F : 0.0F;
      this.bCol = 0.0F;
      this.quadSize *= 1.2F;
      this.xd = xSpeed * 1.2;
      this.yd = ySpeed * 1.2;
      this.zd = zSpeed * 1.2;
      this.yd = this.yd + this.random.nextFloat() * 0.15F;
      this.zd = this.zd * (0.4F / (this.random.nextFloat() * 0.9F + 0.1F));
      this.xd = this.xd * (0.4F / (this.random.nextFloat() * 0.9F + 0.1F));
      this.lifetime = (int)(200.0F + 20.0F / (this.random.nextFloat() * 0.9F + 0.1F));
      this.hasPhysics = true;
      this.pickSprite(sprites);
   }

   public void tick() {
      if (this.age++ >= this.lifetime) {
         this.remove();
      } else {
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         if (this.xd != 0.0 && this.zd != 0.0 && !this.onGround) {
            this.yd = this.yd - this.gravity;
            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.98F;
            this.yd *= 0.98F;
            this.zd *= 0.98F;
            if (this.onGround) {
               this.xd *= 0.7F;
               this.zd *= 0.7F;
               this.y += 0.2;
            }
         }
      }
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
   }
}
