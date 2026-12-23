package org.tdddd.epca.impl.overworld.registry.entities.entity.misc;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;


public abstract class ThrownSpearEntity extends AbstractArrow {
    @Override
    protected ItemStack getDefaultPickupItem() { return ItemStack.EMPTY; }

    private static final EntityDataAccessor<Byte> LOYALTY =
            SynchedEntityData.defineId(ThrownSpearEntity.class, EntityDataSerializers.BYTE);
    private ItemStack spearItem;
    private final float customGravity;
    private final float baseDamage;
    private boolean dealtDamage = false;
    private boolean returnSoundPlayed;

    protected ThrownSpearEntity(EntityType<? extends ThrownSpearEntity> type, Level level,
                                Item defaultItem, float customGravity, float baseDamage) {
        super(type, level);
        this.spearItem = new ItemStack(defaultItem);
        setPickupItemStack(spearItem);
        this.customGravity = customGravity;
        this.baseDamage = baseDamage;
        this.setNoGravity(true);
        this.pickup = Pickup.DISALLOWED;
    }

    protected ThrownSpearEntity(EntityType<? extends ThrownSpearEntity> type, Level level,
                                LivingEntity shooter, ItemStack stack, boolean isCreative,
                                float customGravity, float baseDamage) {
        super(type, shooter, level, stack.copyWithCount(1), null);
        this.spearItem = getPickupItemStackOrigin();
        this.customGravity = customGravity;
        this.baseDamage = baseDamage;
        this.setNoGravity(true);
        this.pickup = isCreative ? Pickup.CREATIVE_ONLY : Pickup.ALLOWED;
        updateLoyalty();

        int fireAspect = spearItem.getEnchantmentLevel(registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.FIRE_ASPECT));
        if (fireAspect > 0) {
            this.igniteForSeconds(100);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOYALTY, (byte) 0);
    }

    private void updateLoyalty() {
        if (level() instanceof net.minecraft.server.level.ServerLevel server) {
            int acceleration = EnchantmentHelper.getTridentReturnToOwnerAcceleration(server, spearItem, this);
            entityData.set(LOYALTY, (byte) net.minecraft.util.Mth.clamp(acceleration, 0, 127));
        }
    }

    @Override
    public ItemStack getWeaponItem() {
        return getPickupItemStackOrigin();
    }

    @Override
    public void tick() {
        if (inGroundTime > 4) dealtDamage = true;
        Entity owner = getOwner();
        int loyalty = entityData.get(LOYALTY);
        if (loyalty > 0 && (dealtDamage || isNoPhysics()) && owner != null) {
            if (!owner.isAlive() || (owner instanceof ServerPlayer && owner.isSpectator())) {
                if (!level().isClientSide && pickup == Pickup.ALLOWED) {
                    spawnAtLocation(getPickupItem(), 0.1F);
                }
                discard();
                return;
            }
            setNoPhysics(true);
            Vec3 toOwner = owner.getEyePosition().subtract(position());
            setPosRaw(getX(), getY() + toOwner.y * 0.015D * loyalty, getZ());
            if (level().isClientSide) yOld = getY();
            setDeltaMovement(getDeltaMovement().scale(0.95D).add(toOwner.normalize().scale(0.05D * loyalty)));
            if (!returnSoundPlayed) {
                playSound(SoundEvents.TRIDENT_RETURN, 10.0F, 1.0F);
                returnSoundPlayed = true;
            }
        }
        super.tick();
        // Only outbound spears use material gravity. After impact AbstractArrow applies gravity once.
        if (!isNoPhysics() && !inGround && isNoGravity()) {
            setDeltaMovement(getDeltaMovement().add(0.0D, -customGravity, 0.0D));
        }
    }

    @Override
    protected EntityHitResult findHitEntity(Vec3 start, Vec3 end) {
        return dealtDamage ? null : super.findHitEntity(start, end);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        dealtDamage = true;
        setNoGravity(false);
        Entity target = result.getEntity();
        Entity shooter = this.getOwner();
        float damage = this.baseDamage;

        int sharpness = spearItem.getEnchantmentLevel(registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SHARPNESS));
        int smite = spearItem.getEnchantmentLevel(registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SMITE));
        int bane = spearItem.getEnchantmentLevel(registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.BANE_OF_ARTHROPODS));
        if (sharpness > 0) damage += sharpness * 0.5f;
        if (smite > 0 && (target instanceof Phantom || target instanceof Skeleton || target instanceof Zombie))
            damage += smite * 2.5f;
        if (bane > 0 && (target instanceof Animal))
            damage += bane * 2.5f;

        DamageSource damagesource = shooter == null ? damageSources().thrown(this, this) : damageSources().thrown(this, shooter);
        if (target.hurt(damagesource, damage)) {
            if (target.getType() == EntityType.ENDERMAN) return;
            if (target instanceof LivingEntity livingTarget) {
                int fireAspect = spearItem.getEnchantmentLevel(registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.FIRE_ASPECT));
                if (fireAspect > 0) livingTarget.igniteForSeconds(100);
                int knockback = spearItem.getEnchantmentLevel(registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.PUNCH));
                if (knockback > 0) {
                    Vec3 vec3 = this.getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize().scale(knockback * 0.6);
                    if (vec3.lengthSqr() > 0.0) {
                        livingTarget.push(vec3.x, 0.1, vec3.z);
                    }
                }
            }
        }
        setDeltaMovement(getDeltaMovement().multiply(-0.01D, -0.1D, -0.01D));
        playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);

        if (!level().isClientSide && pickup == Pickup.ALLOWED && !spearItem.isEmpty()) {
            Entity shooter = this.getOwner();
            if (shooter instanceof Player player) {
                spearItem.hurtAndBreak(2, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(player.getUsedItemHand()));
            } else {
                spearItem.setDamageValue(spearItem.getDamageValue() + 2);
            }
            if (spearItem.isEmpty() || spearItem.getDamageValue() >= spearItem.getMaxDamage()) {
                this.discard();
                return;
            }
        }
    }

    @Override
    public ItemStack getPickupItem() {
        return spearItem.copy();
    }

    @Override
    public void playerTouch(Player player) {
        if (ownedBy(player) || getOwner() == null) super.playerTouch(player);
    }

    @Override
    protected boolean tryPickup(Player player) {
        return super.tryPickup(player) || (pickup == Pickup.ALLOWED && isNoPhysics()
                && ownedBy(player) && player.getInventory().add(getPickupItem()));
    }

    @Override
    public void tickDespawn() {
        if (pickup != Pickup.ALLOWED || entityData.get(LOYALTY) <= 0) super.tickDespawn();
    }

    @Override
    protected float getWaterInertia() { return 0.99F; }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() { return SoundEvents.TRIDENT_HIT_GROUND; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("DealtDamage", dealtDamage);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        dealtDamage = tag.getBoolean("DealtDamage");
        if (getPickupItemStackOrigin().isEmpty()) setPickupItemStack(spearItem);
        spearItem = getPickupItemStackOrigin();
        updateLoyalty();
    }
}
