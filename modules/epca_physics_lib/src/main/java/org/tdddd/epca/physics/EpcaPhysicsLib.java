package org.tdddd.epca.physics;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(EpcaPhysicsLib.MOD_ID)
public final class EpcaPhysicsLib {
    public static final String MOD_ID = "epca_physics_lib";
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    public static final DeferredHolder<EntityType<?>, EntityType<RollingBlockEntity>> ROLLING_BLOCK =
            ENTITIES.register("rolling_block", () -> EntityType.Builder
                    .<RollingBlockEntity>of(RollingBlockEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(6)
                    .updateInterval(1)
                    .noSummon()
                    .build(MOD_ID + ":rolling_block"));

    public EpcaPhysicsLib(IEventBus modBus) {
        ENTITIES.register(modBus);
    }

    public static boolean isEnabled() {
        return !ModList.get().isLoaded("sable");
    }
}
