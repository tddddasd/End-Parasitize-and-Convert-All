package org.tdddd.epca.impl.mixin.common;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import org.spongepowered.asm.mixin.Unique;
import org.tdddd.epca.impl.events.ParasiteEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.tdddd.epca.impl.ModConfig;
import org.tdddd.epca.impl.overworld.difficulty.DifficultyEffects;
import org.tdddd.epca.impl.overworld.registry.ModEffects;
import org.tdddd.epca.impl.overworld.registry.blocks.block.*;
import org.tdddd.epca.impl.overworld.registry.entities.entity.onesent.Ripper;
import org.tdddd.epca.impl.overworld.registry.items.item.KillStick;
import org.tdddd.epca.impl.utils.ShieldProtectionHelper;
import org.tdddd.epca.impl.utils.entity.StuckArrowData;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Unique
    private static final ThreadLocal<Boolean> epca$applyingCustomParaCurse = ThreadLocal.withInitial(() -> false);

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void epca$registerBoneArrowData(CallbackInfo ci) {
        StuckArrowData.setAccessor(SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.INT));
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void onDefineSynchedData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(StuckArrowData.accessor(), 0);
    }

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void onAddEffect(MobEffectInstance effectInstance, CallbackInfoReturnable<Boolean> cir) {

        if (epca$applyingCustomParaCurse.get()) {
            return;
        }

        if (effectInstance == null || effectInstance.getEffect() != ModEffects.PARA_CURSE) {
            return;
        }

        LivingEntity self = (LivingEntity) (Object) this;
        if (ModConfig.isCurseImmune(self)) {
            cir.setReturnValue(false);
            cir.cancel();
            return;
        }
        Level level = self.level();

        if (level.isClientSide()) return;

        // 创造 / 旁观模式玩家完全豁免「虫咒缚身」
        if (self instanceof Player player && epca$isCreativeOrSpectator(player)) {
            cir.setReturnValue(false);
            cir.cancel();
            return;
        }

        if (self instanceof Player) return;
        if (ParasiteEvents.isParasiteEntity(self)) return;
        if (!DifficultyEffects.isParaCurseEffectEnabled(level)) return;

        cir.setReturnValue(false);
        cir.cancel();

        MobEffectInstance existing = self.getEffect(ModEffects.PARA_CURSE);
        if (existing != null) {
            self.removeEffect(ModEffects.PARA_CURSE);
        }

        epca$applyingCustomParaCurse.set(true);
        try {

            MobEffectInstance customParaCurse = new MobEffectInstance(
                    ModEffects.PARA_CURSE,
                    1200,
                    4,
                    false, false, true
            );
            self.addEffect(customParaCurse);

            self.getPersistentData().putBoolean("PARA_CURSE", true);
        } finally {
            epca$applyingCustomParaCurse.set(false);
        }
    }

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void onAddEffectWithSource(MobEffectInstance effectInstance, Entity source, CallbackInfoReturnable<Boolean> cir) {

        if (epca$applyingCustomParaCurse.get()) {
            return;
        }

        if (effectInstance == null || effectInstance.getEffect() != ModEffects.PARA_CURSE) {
            return;
        }

        LivingEntity self = (LivingEntity) (Object) this;
        if (ModConfig.isCurseImmune(self)) {
            cir.setReturnValue(false);
            cir.cancel();
            return;
        }
        Level level = self.level();

        if (level.isClientSide()) return;

        // 创造 / 旁观模式玩家完全豁免「虫咒缚身」
        if (self instanceof Player player && epca$isCreativeOrSpectator(player)) {
            cir.setReturnValue(false);
            cir.cancel();
            return;
        }

        if (self instanceof Player) return;
        if (ParasiteEvents.isParasiteEntity(self)) return;
        if (!DifficultyEffects.isParaCurseEffectEnabled(level)) return;

        cir.setReturnValue(false);
        cir.cancel();

        MobEffectInstance existing = self.getEffect(ModEffects.PARA_CURSE);
        if (existing != null) {
            self.removeEffect(ModEffects.PARA_CURSE);
        }

        epca$applyingCustomParaCurse.set(true);
        try {
            MobEffectInstance customParaCurse = new MobEffectInstance(
                    ModEffects.PARA_CURSE,
                    1200,
                    4,
                    false, false, true
            );
            self.addEffect(customParaCurse);
            self.getPersistentData().putBoolean("PARA_CURSE", true);
        } finally {
            epca$applyingCustomParaCurse.set(false);
        }
    }

    /**
     * 创造模式与旁观模式玩家不受「虫咒缚身」影响。
     */
    @org.spongepowered.asm.mixin.Unique
    private static boolean epca$isCreativeOrSpectator(Player player) {
        return player.isCreative() || player.isSpectator();
    }

    @Unique
    private static final ThreadLocal<Boolean> epca$processingSetHealth = ThreadLocal.withInitial(() -> false);

    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true)
    private void onSetHealth(float newHealth, CallbackInfo ci) {
        if (epca$processingSetHealth.get()) return;

        LivingEntity self = (LivingEntity) (Object) this;
        float oldHealth = self.getHealth();

        if (newHealth < oldHealth) {
            float damage = oldHealth - newHealth;

            if (self instanceof Player player) {
                if (KillStick.hasAlayavijnanaItem(player)) {
                    LivingEntity target = KillStick.findLowestHealthEntity(player, 8.0);
                    if (target != null) {

                        target.hurt(player.damageSources().generic(), damage);

                        epca$processingSetHealth.set(true);
                        try {
                            self.setHealth(oldHealth);
                        } finally {
                            epca$processingSetHealth.set(false);
                        }
                        ci.cancel();
                        return;
                    } else {

                        damage = damage * 0.3f;
                        newHealth = oldHealth - damage;

                    }
                }
            }

            float remainingDamage = ShieldProtectionHelper.applyShieldPool(self, damage);
            if (remainingDamage <= 0) {

                epca$processingSetHealth.set(true);
                try {
                    self.setHealth(oldHealth);
                } finally {
                    epca$processingSetHealth.set(false);
                }
                ci.cancel();
                return;
            } else if (remainingDamage < damage) {

                float actualNewHealth = oldHealth - remainingDamage;
                epca$processingSetHealth.set(true);
                try {
                    self.setHealth(actualNewHealth);
                } finally {
                    epca$processingSetHealth.set(false);
                }
                ci.cancel();
                return;
            } else {

                epca$processingSetHealth.set(true);
                try {

                    self.setHealth(newHealth);
                } finally {
                    epca$processingSetHealth.set(false);
                }
                ci.cancel();
                return;
            }
        }
    }

    @Unique
    private static boolean epca$hasSolidAbove(LivingEntity entity) {
        AABB bb = entity.getBoundingBox();
        int blockY = Mth.ceil(bb.maxY);
        int minX = Mth.floor(bb.minX + 0.01);
        int maxX = Mth.floor(bb.maxX - 0.01);
        int minZ = Mth.floor(bb.minZ + 0.01);
        int maxZ = Mth.floor(bb.maxZ - 0.01);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                pos.set(x, blockY, z);
                BlockState state = entity.level().getBlockState(pos);
                if (state.isSolid() && !state.getCollisionShape(entity.level(), pos).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Unique
    private static boolean epca$isClimbableWall(BlockState state) {
        Block block = state.getBlock();

        return block instanceof InfestedSandstoneWall || block instanceof InfestedStoneWall ||
                block instanceof InfestedStoneBricksWall || block instanceof InfestedCobblestoneWall ||
                block instanceof InfestedPlanksFence;
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void onAiStep(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(ParasiteEvents.isParasiteByTagOrInterface(self))) return;
        if (!self.horizontalCollision) return;
        if (self instanceof Ripper ripper && !ripper.canWallAssist()) return;
        if (epca$hasSolidAbove(self)) return;

        AABB box = self.getBoundingBox();
        Level level = self.level();
        BlockPos min = new BlockPos((int) Math.floor(box.minX), (int) Math.floor(box.minY), (int) Math.floor(box.minZ));
        BlockPos max = new BlockPos((int) Math.floor(box.maxX), (int) Math.floor(box.maxY), (int) Math.floor(box.maxZ));
        boolean touchingClimbable = false;
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (epca$isClimbableWall(level.getBlockState(pos))) {
                touchingClimbable = true;
                break;
            }
        }
        if (!touchingClimbable) return;

        Vec3 delta = self.getDeltaMovement();
        if (delta.y < 0.2) {
            self.setDeltaMovement(delta.x, 0.5, delta.z);
            self.fallDistance = 0;
        }

        double minHorizontalSpeed = 0.0;
        double horizontalSpeedSqr = delta.x * delta.x + delta.z * delta.z;
        if (horizontalSpeedSqr < minHorizontalSpeed * minHorizontalSpeed) {

            float yaw = self.getYRot();
            Vec3 forward = Vec3.directionFromRotation(0, yaw).normalize();

            double thrust = 0.15;

            self.setDeltaMovement(delta.x + forward.x * thrust, delta.y, delta.z + forward.z * thrust);
        }
    }
}
