package me.ichun.mods.mobdismemberment.client.helper;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import me.ichun.mods.mobdismemberment.common.entity.GibPart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ModelHelper {
   public static List<GibPart> extractModelParts(LivingEntity entity) {
      List<GibPart> parts = new ArrayList<>();
      int[] total = new int[1];

      try {
         EntityRenderer<?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
         ResourceLocation texture = getEntityTexture(entity);
         if (renderer instanceof GeoEntityRenderer geoRenderer) {
            BakedGeoModel baked = geoRenderer.getGeoModel().getBakedModel(geoRenderer.getGeoModel().getModelResource((GeoAnimatable)entity));
            Set<GeoBone> seen = new HashSet<>();

            for (GeoBone bone : baked.topLevelBones()) {
               extractGeckoBone(bone, "", parts, 0.0F, 0.0F, 0.0F, seen, texture, entity.getRandom(), total);
            }
         } else if (renderer instanceof LivingEntityRenderer livingRenderer) {
            EntityModel<?> model = livingRenderer.getModel();
            if (model != null) {
               Set<ModelPart> processed = new HashSet<>();

               for (ModelPart part : findAllModelParts(model)) {
                  extractPartsRecursive(part, "", parts, 0.0F, 0.0F, 0.0F, processed, texture, entity.getRandom(), total);
               }
            }
         }
      } catch (Exception var11) {
      }

      return parts;
   }

   private static void extractGeckoBone(
      GeoBone bone,
      String name,
      List<GibPart> parts,
      float parentX,
      float parentY,
      float parentZ,
      Set<GeoBone> seen,
      ResourceLocation texture,
      RandomSource random,
      int[] total
   ) {
      if (bone != null && seen.add(bone)) {
         float worldX = parentX + bone.getPivotX() / 16.0F;
         float worldY = parentY + bone.getPivotY() / 16.0F;
         float worldZ = parentZ + bone.getPivotZ() / 16.0F;
         if (!bone.isHidden() && bone.getCubes() != null && !bone.getCubes().isEmpty()) {
            float[] center = calculateGeoCubesCenter(bone.getCubes());
            float[] half = calculateGeoCubesHalfExtents(bone.getCubes());
            addPart(
               parts,
               new GibPart(
                  null, new ArrayList(bone.getCubes()), bone, name, worldX, worldY, worldZ, center[0], center[1], center[2], half[0], half[1], half[2], texture
               ),
               random,
               total
            );
         }

         for (GeoBone child : bone.getChildBones()) {
            String childName = name.isEmpty() ? child.getName() : name + "." + child.getName();
            extractGeckoBone(child, childName, parts, worldX, worldY, worldZ, seen, texture, random, total);
         }
      }
   }

   public static ResourceLocation getEntityTexture(LivingEntity entity) {
      try {
         EntityRenderer<?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
         if (renderer instanceof GeoEntityRenderer geoRenderer) {
            return geoRenderer.getTextureLocation((GeoAnimatable)entity);
         }

         if (renderer instanceof LivingEntityRenderer livingRenderer) {
            return livingRenderer.getTextureLocation(entity);
         }
      } catch (Exception var3) {
      }

      return ResourceLocation.parse("textures/entity/zombie/zombie.png");
   }

   private static List<ModelPart> findAllModelParts(EntityModel<?> model) {
      List<ModelPart> modelParts = new ArrayList<>();
      Set<ModelPart> seen = new HashSet<>();

      for (Class<?> clazz = model.getClass(); clazz != null && clazz != Object.class; clazz = clazz.getSuperclass()) {
         for (Field field : clazz.getDeclaredFields()) {
            try {
               field.setAccessible(true);
               if (field.get(model) instanceof ModelPart part && seen.add(part)) {
                  modelParts.add(part);
               }
            } catch (Exception var10) {
            }
         }
      }

      return modelParts;
   }

   private static void extractPartsRecursive(
      ModelPart part,
      String name,
      List<GibPart> parts,
      float parentX,
      float parentY,
      float parentZ,
      Set<ModelPart> processedParts,
      ResourceLocation texture,
      RandomSource random,
      int[] total
   ) {
      if (processedParts.add(part)) {
         float worldX = parentX + part.x / 16.0F;
         float worldY = parentY + part.y / 16.0F;
         float worldZ = parentZ + part.z / 16.0F;
         if (hasCubes(part)) {
            float[] center = calculateGeometricCenter(part);
            addPart(
               parts, new GibPart(part, null, null, name, worldX, worldY, worldZ, center[0], center[1], center[2], 0.25F, 0.25F, 0.25F, texture), random, total
            );
         }

         try {
            Map<String, ModelPart> children = getChildren(part);
            if (children != null) {
               for (Entry<String, ModelPart> entry : children.entrySet()) {
                  String childName = name.isEmpty() ? entry.getKey() : name + "." + entry.getKey();
                  extractPartsRecursive(entry.getValue(), childName, parts, worldX, worldY, worldZ, processedParts, texture, random, total);
               }
            }
         } catch (Exception var17) {
         }
      }
   }

   private static boolean hasCubes(ModelPart part) {
      try {
         for (Field field : ModelPart.class.getDeclaredFields()) {
            if (field.getType() == List.class) {
               field.setAccessible(true);
               List<?> list = (List<?>)field.get(part);
               if (list != null && !list.isEmpty() && list.get(0).getClass().getName().contains("Cube")) {
                  return true;
               }
            }
         }
      } catch (Exception var6) {
      }

      return false;
   }

   private static Map<String, ModelPart> getChildren(ModelPart part) {
      try {
         for (Field field : ModelPart.class.getDeclaredFields()) {
            if (field.getType() == Map.class) {
               field.setAccessible(true);
               return (Map<String, ModelPart>)field.get(part);
            }
         }
      } catch (Exception var5) {
      }

      return null;
   }

   private static float[] calculateGeometricCenter(ModelPart part) {
      float minX = Float.MAX_VALUE;
      float minY = Float.MAX_VALUE;
      float minZ = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      float maxY = -Float.MAX_VALUE;
      float maxZ = -Float.MAX_VALUE;
      boolean foundCubes = false;

      try {
         List<?> cubes = null;

         for (Field field : ModelPart.class.getDeclaredFields()) {
            if (field.getType() == List.class) {
               field.setAccessible(true);
               List<?> list = (List<?>)field.get(part);
               if (list != null && !list.isEmpty() && list.get(0).getClass().getName().contains("Cube")) {
                  cubes = list;
                  break;
               }
            }
         }

         if (cubes != null) {
            Field minXField = null;
            Field minYField = null;
            Field minZField = null;
            Field maxXField = null;
            Field maxYField = null;
            Field maxZField = null;
            Class<?> cubeClass = cubes.get(0).getClass();

            for (Field fieldx : cubeClass.getDeclaredFields()) {
               fieldx.setAccessible(true);
               String n = fieldx.getName();
               if (n.equals("minX") || n.contains("minX")) {
                  minXField = fieldx;
               } else if (n.equals("minY") || n.contains("minY")) {
                  minYField = fieldx;
               } else if (n.equals("minZ") || n.contains("minZ")) {
                  minZField = fieldx;
               } else if (n.equals("maxX") || n.contains("maxX")) {
                  maxXField = fieldx;
               } else if (n.equals("maxY") || n.contains("maxY")) {
                  maxYField = fieldx;
               } else if (n.equals("maxZ") || n.contains("maxZ")) {
                  maxZField = fieldx;
               }
            }

            if (minXField == null) {
               List<Field> floats = new ArrayList<>();

               for (Field fieldxx : cubeClass.getDeclaredFields()) {
                  if (fieldxx.getType() == float.class) {
                     fieldxx.setAccessible(true);
                     floats.add(fieldxx);
                  }
               }

               if (floats.size() >= 6) {
                  minXField = floats.get(0);
                  minYField = floats.get(1);
                  minZField = floats.get(2);
                  maxXField = floats.get(3);
                  maxYField = floats.get(4);
                  maxZField = floats.get(5);
               }
            }

            if (minXField != null && maxXField != null) {
               for (Object cube : cubes) {
                  minX = Math.min(minX, minXField.getFloat(cube));
                  minY = Math.min(minY, minYField.getFloat(cube));
                  minZ = Math.min(minZ, minZField.getFloat(cube));
                  maxX = Math.max(maxX, maxXField.getFloat(cube));
                  maxY = Math.max(maxY, maxYField.getFloat(cube));
                  maxZ = Math.max(maxZ, maxZField.getFloat(cube));
                  foundCubes = true;
               }
            }
         }
      } catch (Exception var21) {
      }

      return foundCubes ? new float[]{(minX + maxX) / 2.0F, (minY + maxY) / 2.0F, (minZ + maxZ) / 2.0F} : new float[]{0.0F, 0.0F, 0.0F};
   }

   private static float[] calculateGeoCubesCenter(List<GeoCube> cubes) {
      double sumX = 0.0;
      double sumY = 0.0;
      double sumZ = 0.0;
      int count = 0;

      for (GeoCube cube : cubes) {
         Vec3 pivot = cube.pivot();
         if (pivot != null) {
            sumX += pivot.x;
            sumY += pivot.y;
            sumZ += pivot.z;
            count++;
         }
      }

      return count == 0 ? new float[]{0.0F, 0.0F, 0.0F} : new float[]{(float)(sumX / count), (float)(sumY / count), (float)(sumZ / count)};
   }

   private static float[] calculateGeoCubesHalfExtents(List<GeoCube> cubes) {
      float minX = Float.MAX_VALUE;
      float minY = Float.MAX_VALUE;
      float minZ = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      float maxY = -Float.MAX_VALUE;
      float maxZ = -Float.MAX_VALUE;
      boolean found = false;

      for (GeoCube cube : cubes) {
         Vec3 p = cube.pivot();
         Vec3 s = cube.size();
         if (p != null && s != null) {
            float hx = (float)Math.abs(s.x) * 0.5F;
            float hy = (float)Math.abs(s.y) * 0.5F;
            float hz = (float)Math.abs(s.z) * 0.5F;
            minX = Math.min(minX, (float)p.x - hx);
            maxX = Math.max(maxX, (float)p.x + hx);
            minY = Math.min(minY, (float)p.y - hy);
            maxY = Math.max(maxY, (float)p.y + hy);
            minZ = Math.min(minZ, (float)p.z - hz);
            maxZ = Math.max(maxZ, (float)p.z + hz);
            found = true;
         }
      }

      return !found
         ? new float[]{0.25F, 0.25F, 0.25F}
         : new float[]{Math.max(0.02F, (maxX - minX) / 32.0F), Math.max(0.02F, (maxY - minY) / 32.0F), Math.max(0.02F, (maxZ - minZ) / 32.0F)};
   }

   private static void addPart(List<GibPart> parts, GibPart part, RandomSource random, int[] total) {
      total[0]++;
      parts.add(part);
   }
}
