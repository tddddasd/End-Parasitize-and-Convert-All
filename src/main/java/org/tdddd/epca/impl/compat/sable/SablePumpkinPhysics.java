package org.tdddd.epca.impl.compat.sable;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.overworld.registry.blocks.InfestedPumpkinMotion;

public final class SablePumpkinPhysics {
    private static final String EXPIRY = "epca:pumpkin_expiry";
    private static final int MAX_CARRIED_BLOCKS = 3;

    private SablePumpkinPhysics() {}

    public static void tick(ServerLevel level, Iterable<Map.Entry<BlockPos, BlockState>> queued) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return;

        for (var entry : queued) {
            assemble(level, container, entry.getKey(), entry.getValue());
        }
        for (SubLevel subLevel : List.copyOf(container.getAllSubLevels())) {
            if (!(subLevel instanceof ServerSubLevel body) || body.isRemoved()) continue;
            CompoundTag data = body.getUserDataTag();
            if (data == null || !data.contains(EXPIRY)) continue;
            if (level.getGameTime() >= data.getLong(EXPIRY)) {
                container.removeSubLevel(body, SubLevelRemovalReason.REMOVED);
            } else if (hasAtMostThreeBlocks(level, body)) {
                rollTowardsTarget(level, body);
            }
        }
    }

    private static void assemble(ServerLevel level, ServerSubLevelContainer container,
                                 BlockPos pos, BlockState state) {
        if (state.isAir() || !level.isLoaded(pos) || !level.getBlockState(pos).isAir()
                || Sable.HELPER.getContaining(level, pos) != null) return;

        for (SubLevel subLevel : container.getAllSubLevels()) {
            if (subLevel instanceof ServerSubLevel body && !body.isRemoved()) {
                CompoundTag data = body.getUserDataTag();
                if (data != null && data.contains(EXPIRY)
                        && body.logicalPose().position().distanceSquared(
                                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 9) return;
            }
        }

        if (!level.setBlock(pos, state, Block.UPDATE_CLIENTS)) return;
        try {
            ServerSubLevel body = SubLevelAssemblyHelper.assembleBlocks(
                    level, pos, List.of(pos), new BoundingBox3i(pos, pos));
            if (!body.isRemoved()) {
                CompoundTag data = body.getUserDataTag();
                if (data == null) data = new CompoundTag();
                data.putLong(EXPIRY, level.getGameTime() + InfestedPumpkinMotion.LIFETIME_TICKS);
                body.setUserDataTag(data);
            }
        } catch (RuntimeException failure) {
            if (level.getBlockState(pos).equals(state)) level.removeBlock(pos, true);
            epca.LOGGER.warn("Could not assemble infected pumpkin at {}", pos, failure);
        }
    }

    private static boolean hasAtMostThreeBlocks(ServerLevel level, ServerSubLevel body) {
        var bounds = body.getPlot().getBoundingBox();
        int blocks = 0;
        for (BlockPos pos : BlockPos.betweenClosed(bounds.minX(), bounds.minY(), bounds.minZ(),
                bounds.maxX(), bounds.maxY(), bounds.maxZ())) {
            if (!level.getBlockState(pos).isAir() && ++blocks > MAX_CARRIED_BLOCKS) return false;
        }
        return blocks > 0;
    }

    private static void rollTowardsTarget(ServerLevel level, ServerSubLevel body) {
        RigidBodyHandle handle = RigidBodyHandle.of(body);
        if (!handle.isValid()) return;
        var position = body.logicalPose().position();
        Vec3 center = new Vec3(position.x, position.y, position.z);
        LivingEntity target = InfestedPumpkinMotion.findTarget(level, center);
        Vec3 direction = target == null ? Vec3.ZERO : target.position().subtract(center);
        Vec3 horizontal = new Vec3(direction.x, 0, direction.z).normalize();
        double range = InfestedPumpkinMotion.CONTACT_RANGE;
        if (target != null && Math.abs(direction.x) <= range
                && Math.abs(direction.y) <= range && Math.abs(direction.z) <= range) {
            InfestedPumpkinMotion.attack(target);
        }
        Vector3d linear = handle.getLinearVelocity(new Vector3d());
        Vector3d angular = handle.getAngularVelocity(new Vector3d());
        double speed = InfestedPumpkinMotion.ROLL_SPEED;
        double spin = InfestedPumpkinMotion.ROLL_SPIN;
        handle.addLinearAndAngularVelocity(
                new Vector3d(speed * horizontal.x - linear.x, 0, speed * horizontal.z - linear.z),
                new Vector3d(spin * horizontal.z, 0, -spin * horizontal.x).sub(angular));
    }
}
