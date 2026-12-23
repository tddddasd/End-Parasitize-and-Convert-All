package me.ichun.mods.mobdismemberment.common.core;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

public class Config {
   public static final Builder BUILDER = new Builder();
   public static final ModConfigSpec SPEC = BUILDER.build();
   public static final IntValue GIB_TIME = BUILDER.comment("How long gibs last (in ticks). Default: 1000").defineInRange("gibTime", 1000, 0, Integer.MAX_VALUE);
   public static final IntValue GIB_GROUND_TIME = BUILDER.comment("How long gibs last on the ground before fading (in ticks). Default: 100")
      .defineInRange("gibGroundTime", 100, 0, Integer.MAX_VALUE);
   public static final BooleanValue BLOOD = BUILDER.comment("Enable blood particles. Default: true").define("blood", true);
   public static final IntValue BLOOD_COUNT = BUILDER.comment("Number of blood particles to spawn. Default: 100").defineInRange("bloodCount", 100, 1, 1000);
   public static final BooleanValue GREEN_BLOOD = BUILDER.comment("Use green blood instead of red. Default: false").define("greenBlood", false);
   public static final BooleanValue GIB_PUSHING = BUILDER.comment("Allow gibs to push entities. Default: true").define("gibPushing", true);

   static {
      BUILDER.comment("Client-side configuration for Mob Dismemberment");
      BUILDER.push("client");
      BUILDER.pop();
   }
}
