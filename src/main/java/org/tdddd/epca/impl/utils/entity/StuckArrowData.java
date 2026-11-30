package org.tdddd.epca.impl.utils.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

public final class StuckArrowData {

    public static final int MAX_STUCK_ARROWS = 16;
    public static final EntityDataAccessor<Integer> BONE_ARROWS =
            new EntityDataAccessor<>(254, EntityDataSerializers.INT);

    private StuckArrowData() {
    }

    public static boolean canStick(LivingEntity entity) {
        return !(entity instanceof ArmorStand);
    }

    public static int get(LivingEntity entity) {
        if (!entity.getEntityData().hasItem(BONE_ARROWS)) {
            return 0;
        }
        return Mth.clamp(entity.getEntityData().get(BONE_ARROWS), 0, MAX_STUCK_ARROWS);
    }

    public static void add(LivingEntity entity) {
        if (!canStick(entity) || !entity.getEntityData().hasItem(BONE_ARROWS)) {
            return;
        }
        entity.getEntityData().set(BONE_ARROWS, Math.min(get(entity) + 1, MAX_STUCK_ARROWS));
    }
}
