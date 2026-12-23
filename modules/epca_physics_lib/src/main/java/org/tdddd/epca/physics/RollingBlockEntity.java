package org.tdddd.epca.physics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class RollingBlockEntity extends Entity {
    private static final EntityDataAccessor<BlockState> BLOCK = SynchedEntityData.defineId(
            RollingBlockEntity.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Quaternionf> ORIENTATION = SynchedEntityData.defineId(
            RollingBlockEntity.class, EntityDataSerializers.QUATERNION);
    private static final double TICKS_PER_SECOND = 20.0;
    private static final double BOUNCE = 0.28;
    private static final double WALL_RESTITUTION = 0.24;
    private static final double MAX_FALL_SPEED = 0.9;

    private ResourceLocation behaviorId;
    private long expiry;

    private Vec3 clientDestination = Vec3.ZERO;
    private int clientSteps;
    private final Quaternionf previousClientRotation = new Quaternionf();
    private final Quaternionf clientRotation = new Quaternionf();

    public RollingBlockEntity(EntityType<? extends RollingBlockEntity> type, Level level) {
        super(type, level);
    }

    void initialize(BlockState state, ResourceLocation id, long expiresAt) {
        entityData.set(BLOCK, state);
        behaviorId = id;
        expiry = expiresAt;
    }

    boolean usesBehavior(ResourceLocation id) {
        return id.equals(behaviorId);
    }

    public BlockState getBlockState() {
        return entityData.get(BLOCK);
    }

    public Quaternionf getRenderRotation(float partialTick) {
        return previousClientRotation.slerp(clientRotation, partialTick, new Quaternionf());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BLOCK, Blocks.AIR.defaultBlockState());
        builder.define(ORIENTATION, new Quaternionf());
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        clientDestination = new Vec3(x, y, z);
        clientSteps = 2;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel serverLevel) {
            RollingBlocks.Behavior behavior = RollingBlocks.getBehavior(behaviorId);
            if (!EpcaPhysicsLib.isEnabled() || behavior == null || getBlockState().isAir()
                    || serverLevel.getGameTime() >= expiry) {
                discard();
                return;
            }
            tickPhysics(serverLevel, behavior);
        } else {
            if (clientSteps > 0) {
                Vec3 next = position().lerp(clientDestination, 1.0 / clientSteps--);
                setPos(next.x, next.y, next.z);
            }
            previousClientRotation.set(clientRotation);
            clientRotation.set(entityData.get(ORIENTATION));
        }
    }

    private void tickPhysics(ServerLevel level, RollingBlocks.Behavior behavior) {
        LivingEntity target = behavior.findTarget().apply(level, getBoundingBox().getCenter());
        Vec3 offset = target == null ? Vec3.ZERO : target.position().subtract(position());
        Vec3 direction = new Vec3(offset.x, 0, offset.z).normalize();
        Vec3 desired = direction.scale(behavior.speed() / TICKS_PER_SECOND);
        Vec3 current = getDeltaMovement();
        double grip = onGround()
                ? Mth.clamp(1.0 - level.getBlockState(getOnPos()).getFriction(level, getOnPos(), this), 0.05, 0.65)
                : target == null ? 0.02 : 0.22;
        Vec3 motion = new Vec3(Mth.lerp(grip, current.x, desired.x),
                Math.max(-MAX_FALL_SPEED, current.y - getGravity()), Mth.lerp(grip, current.z, desired.z));
        if (!level.isLoaded(BlockPos.containing(position().add(motion)))) {
            motion = new Vec3(0, motion.y, 0);
        }

        Vec3 start = position();
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        Vec3 moved = position().subtract(start);

        double vertical = verticalCollision ? 0 : motion.y;
        if (onGround() && motion.y < -0.12 && moved.y <= 0) {
            vertical = -motion.y * BOUNCE;
        }
        setDeltaMovement(Mth.equal(moved.x, motion.x) ? motion.x : -motion.x * WALL_RESTITUTION,
                vertical, Mth.equal(moved.z, motion.z) ? motion.z : -motion.z * WALL_RESTITUTION);

        // Spin about the horizontal contact axis in proportion to actual movement.
        double distance = Math.hypot(moved.x, moved.z);
        if (distance > 1.0E-4) {
            float angle = (float) (distance * behavior.spinRate() / behavior.speed());
            Quaternionf next = new Quaternionf().rotationAxis(
                    angle, (float) (moved.z / distance), 0, (float) (-moved.x / distance));
            entityData.set(ORIENTATION, next.mul(entityData.get(ORIENTATION)).normalize());
        }

        if (target != null && target.isAlive()) {
            Vec3 contact = target.position().subtract(getBoundingBox().getCenter());
            double range = behavior.contactRange();
            if (Math.abs(contact.x) <= range && Math.abs(contact.y) <= range && Math.abs(contact.z) <= range) {
                behavior.onContact().accept(target);
            }
        }
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0245;
    }

    @Override
    public float maxUpStep() {
        return 0.6F;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("BlockState", NbtUtils.writeBlockState(getBlockState()));
        if (behaviorId != null) tag.putString("Behavior", behaviorId.toString());
        tag.putLong("Expiry", expiry);
        Quaternionf orientation = entityData.get(ORIENTATION);
        CompoundTag rotation = new CompoundTag();
        rotation.putFloat("X", orientation.x);
        rotation.putFloat("Y", orientation.y);
        rotation.putFloat("Z", orientation.z);
        rotation.putFloat("W", orientation.w);
        tag.put("Roll", rotation);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        BlockState state = NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("BlockState"));
        initialize(state, ResourceLocation.tryParse(tag.getString("Behavior")), tag.getLong("Expiry"));
        CompoundTag rotation = tag.getCompound("Roll");
        Quaternionf saved = new Quaternionf(rotation.getFloat("X"), rotation.getFloat("Y"),
                rotation.getFloat("Z"), rotation.getFloat("W"));
        if (saved.isFinite() && saved.lengthSquared() > 1.0E-6F) {
            entityData.set(ORIENTATION, saved.normalize());
        }
    }
}
