package org.tdddd.epca.impl.mixin.common;

import net.minecraft.nbt.CompoundTag;
import org.tdddd.epca.impl.events.ParasiteEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.tdddd.epca.impl.overworld.data.EvolutionManager;

@Mixin(Mob.class)
public abstract class MobMixin extends LivingEntity {
    protected MobMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    // Commands can also mark an existing vanilla mob as a parasite.
    @Override
    public MobCategory getClassification(boolean forSpawnCount) {
        MobCategory original = super.getClassification(forSpawnCount);
        if (forSpawnCount && original != ModEntities.PARASITE_CATEGORY
                && ParasiteEvents.isParasiteEntity(this)) {
            return ModEntities.PARASITE_CATEGORY;
        }
        return original;
    }


    @Inject(
            method = "finalizeSpawn",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onFinalizeSpawn(
            ServerLevelAccessor levelAccessor,
            DifficultyInstance difficulty,
            MobSpawnType spawnType,
            SpawnGroupData spawnGroupData,
            CompoundTag tag,
            CallbackInfoReturnable<SpawnGroupData> cir
    ) {

        if (spawnType != MobSpawnType.NATURAL && spawnType != MobSpawnType.CHUNK_GENERATION) {
            return;
        }

        int stage = EvolutionManager.getStageForDimension(levelAccessor.getLevel());
        if (stage != 13) {
            return;
        }

        Mob mob = (Mob) (Object) this;
        if (!ParasiteEvents.isParasiteEntity(mob)) {
            mob.discard();
            cir.setReturnValue(null);
        }
    }
}
