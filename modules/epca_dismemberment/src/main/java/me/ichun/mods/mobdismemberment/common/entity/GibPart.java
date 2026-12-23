package me.ichun.mods.mobdismemberment.common.entity;

import java.util.List;
import net.minecraft.resources.ResourceLocation;

public class GibPart {
   public final Object part;
   public final List<?> geoCubes;
   public final Object geoBone;
   public final String name;
   public final ResourceLocation texture;
   public final float offsetX;
   public final float offsetY;
   public final float offsetZ;
   public final float centerX;
   public final float centerY;
   public final float centerZ;
   public final float halfX;
   public final float halfY;
   public final float halfZ;

   public GibPart(
      Object part,
      List<?> geoCubes,
      Object geoBone,
      String name,
      float offsetX,
      float offsetY,
      float offsetZ,
      float centerX,
      float centerY,
      float centerZ,
      float halfX,
      float halfY,
      float halfZ,
      ResourceLocation texture
   ) {
      this.part = part;
      this.geoCubes = geoCubes;
      this.geoBone = geoBone;
      this.name = name;
      this.texture = texture;
      this.offsetX = offsetX;
      this.offsetY = offsetY;
      this.offsetZ = offsetZ;
      this.centerX = centerX;
      this.centerY = centerY;
      this.centerZ = centerZ;
      this.halfX = halfX;
      this.halfY = halfY;
      this.halfZ = halfZ;
   }
}
