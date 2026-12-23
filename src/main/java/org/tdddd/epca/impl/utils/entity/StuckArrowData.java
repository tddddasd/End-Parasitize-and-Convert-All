package org.tdddd.epca.impl.utils.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

public final class StuckArrowData {

    public static final int MAX_STUCK_ARROWS = 16;
    private static EntityDataAccessor<Integer> boneArrows;

    private StuckArrowData() {
    }

    public static void setAccessor(EntityDataAccessor<Integer> accessor) {
        boneArrows = accessor;
    }

    public static EntityDataAccessor<Integer> accessor() {
        return boneArrows;
    }

    public static boolean canStick(LivingEntity entity) {
        return !(entity instanceof ArmorStand);
    }

    public static int get(LivingEntity entity) {
        return Mth.clamp(entity.getEntityData().get(boneArrows), 0, MAX_STUCK_ARROWS);
    }

    public static void add(LivingEntity entity) {
        if (!canStick(entity)) {
            return;
        }
        entity.getEntityData().set(boneArrows, Math.min(get(entity) + 1, MAX_STUCK_ARROWS));
    }
}
