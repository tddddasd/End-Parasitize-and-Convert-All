package org.tdddd.epca.physics;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(EpcaPhysicsLib.MOD_ID)
public final class EpcaPhysicsLib {
    public static final String MOD_ID = "epca_physics_lib";
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    public static final RegistryObject<EntityType<RollingBlockEntity>> ROLLING_BLOCK =
            ENTITIES.register("rolling_block", () -> EntityType.Builder
                    .<RollingBlockEntity>of(RollingBlockEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(6)
                    .updateInterval(1)
                    .noSummon()
                    .build(MOD_ID + ":rolling_block"));

    public EpcaPhysicsLib() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(modBus);
    }

    public static boolean isEnabled() {
        return !ModList.get().isLoaded("valkyrienskies");
    }
}
