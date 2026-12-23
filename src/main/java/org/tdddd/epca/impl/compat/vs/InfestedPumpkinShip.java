package org.tdddd.epca.impl.compat.vs;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.overworld.registry.blocks.block.InfestedCarvedPumpkin;
import org.tdddd.epca.impl.overworld.registry.blocks.InfestedPumpkinMotion;
import org.valkyrienskies.core.api.events.PhysTickEvent;
import org.valkyrienskies.core.api.ships.PhysShip;
import org.valkyrienskies.core.api.ships.ServerShip;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.ValkyrienSkiesMod;
import org.valkyrienskies.mod.common.assembly.ShipAssembler;

/** Server-side pumpkin rules with drive forces applied on Valkyrien Skies' physics thread. */
public final class InfestedPumpkinShip {
    private static final int MAX_CARRIED_BLOCKS = 3;
    private static final double DRIVE_RESPONSE = 12.0;
    private static final TicketType<ChunkPos> PUMPKIN_TICKET =
            TicketType.create("epca_rolling_pumpkin", Comparator.comparingLong(ChunkPos::toLong), 8);
    private static final Map<String, Map<Long, Vec3>> DRIVES = new ConcurrentHashMap<>();
    private static boolean listening;

    private InfestedPumpkinShip() {}

    public static void tick(ServerLevel level, Iterable<Map.Entry<BlockPos, BlockState>> pending) {
        // Register lazily after VS has initialized its core, and only from the server thread.
        if (!listening) {
            ValkyrienSkiesMod.getVsCore().getPhysTickEvent().on((Consumer<PhysTickEvent>) InfestedPumpkinShip::physicsTick);
            listening = true;
        }
        String dimension = VSGameUtilsKt.getDimensionId(level);
        var world = VSGameUtilsKt.getShipObjectWorld(level);
        PumpkinShips data = PumpkinShips.get(level);
        for (var entry : pending) {
            assemble(level, data, entry.getKey(), entry.getValue());
        }

        Map<Long, Vec3> commands = new HashMap<>();
        var iterator = data.expiry.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            ServerShip ship = world.getAllShips().getById(entry.getKey());
            if (ship == null) {
                iterator.remove();
                data.setDirty();
                continue;
            }
            var bounds = ship.getShipAABB();
            boolean expired = level.getGameTime() >= entry.getValue();
            if (bounds == null) {
                if (expired) {
                    iterator.remove();
                    data.setDirty();
                }
                continue;
            }
            // Keep the pumpkin's shipyard chunk ticking throughout its short lifetime.
            ChunkPos chunk = new ChunkPos(bounds.minX() >> 4, bounds.minZ() >> 4);
            level.getChunkSource().addRegionTicket(PUMPKIN_TICKET, chunk, 1, chunk);
            if (expired) {
                int blocks = countBlocks(level, ship, true);
                if (blocks < 0) continue;
                // Preserve ships that a player has modified since assembly.
                if (blocks == 1) ShipAssembler.INSTANCE.deleteShip(level, ship, true, false);
                iterator.remove();
                data.setDirty();
                continue;
            }
            if (world.getLoadedShips().getById(ship.getId()) == null) continue;
            int blocks = countBlocks(level, ship, false);
            if (blocks <= 0 || blocks > MAX_CARRIED_BLOCKS) continue;
            Vec3 center = position(ship);
            LivingEntity target = InfestedPumpkinMotion.findTarget(level, center);
            Vec3 delta = target == null ? Vec3.ZERO : target.position().subtract(center);
            double range = InfestedPumpkinMotion.CONTACT_RANGE;
            if (target != null && Math.abs(delta.x) <= range && Math.abs(delta.y) <= range && Math.abs(delta.z) <= range) {
                InfestedPumpkinMotion.attack(target);
            }
            commands.put(ship.getId(), new Vec3(delta.x, 0, delta.z).normalize());
        }
        if (commands.isEmpty()) DRIVES.remove(dimension);
        else DRIVES.put(dimension, Map.copyOf(commands));
    }

    public static void unload(ServerLevel level) {
        DRIVES.remove(VSGameUtilsKt.getDimensionId(level));
    }

    private static void assemble(ServerLevel level, PumpkinShips data, BlockPos origin, BlockState state) {
        if (state.isAir() || !level.isLoaded(origin) || !level.getBlockState(origin).isAir()
                || VSGameUtilsKt.getShipManagingPos(level, origin) != null
                || !ShipAssembler.INSTANCE.isValidShipBlock(state)) return;
        if (!level.setBlock(origin, state, Block.UPDATE_CLIENTS)) return;
        try {
            ServerShip ship = ShipAssembler.assembleToShip(level, Set.of(origin), 1.0);
            if (ship != null) {
                data.expiry.put(ship.getId(), level.getGameTime() + InfestedPumpkinMotion.LIFETIME_TICKS);
                data.setDirty();
            }
        } catch (RuntimeException failure) {
            epca.LOGGER.warn("Could not assemble infected pumpkin at {}", origin, failure);
        } finally {
            if (level.getBlockState(origin).equals(state)) level.removeBlock(origin, false);
        }
    }

    private static int countBlocks(ServerLevel level, ServerShip ship, boolean onlyPumpkins) {
        var bounds = ship.getShipAABB();
        if (bounds == null) return -1;
        int blocks = 0;
        // The ship bounds are geometric, so the maximum faces border the next blocks.
        for (BlockPos pos : BlockPos.betweenClosed(bounds.minX(), bounds.minY(), bounds.minZ(),
                bounds.maxX() - 1, bounds.maxY() - 1, bounds.maxZ() - 1)) {
            if (!level.isLoaded(pos)) return -1;
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            if (onlyPumpkins && !(state.getBlock() instanceof InfestedCarvedPumpkin)) return 0;
            if (++blocks > MAX_CARRIED_BLOCKS) break;
        }
        return blocks;
    }

    private static Vec3 position(ServerShip ship) {
        var position = ship.getTransform().getPositionInWorld();
        return new Vec3(position.x(), position.y(), position.z());
    }

    private static void physicsTick(PhysTickEvent event) {
        Map<Long, Vec3> commands = DRIVES.get(event.getWorld().getDimension());
        if (commands == null) return;
        for (var entry : commands.entrySet()) {
            PhysShip body = event.getWorld().getShipById(entry.getKey());
            if (body == null || body.isStatic()) continue;
            Vec3 direction = entry.getValue();
            var velocity = body.getVelocity();
            double speed = InfestedPumpkinMotion.ROLL_SPEED;
            body.applyInvariantForce(new Vector3d(speed * direction.x - velocity.x(), 0,
                    speed * direction.z - velocity.z()).mul(body.getMass() * DRIVE_RESPONSE));
            double spin = InfestedPumpkinMotion.ROLL_SPIN;
            var angular = body.getAngularVelocity();
            Vector3d angularAcceleration = new Vector3d(spin * direction.z - angular.x(),
                    -angular.y(), -spin * direction.x - angular.z()).mul(DRIVE_RESPONSE);
            var rotation = body.getTransform().getShipToWorldRotation();
            rotation.transformInverse(angularAcceleration);
            body.getMomentOfInertia().transform(angularAcceleration);
            rotation.transform(angularAcceleration);
            body.applyWorldTorque(angularAcceleration);
        }
    }

    private static final class PumpkinShips extends SavedData {
        private final Map<Long, Long> expiry = new HashMap<>();

        static PumpkinShips get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(PumpkinShips::load, PumpkinShips::new, "epca_pumpkin_ships");
        }

        private static PumpkinShips load(CompoundTag tag) {
            PumpkinShips data = new PumpkinShips();
            for (Tag value : tag.getList("Ships", Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) value;
                data.expiry.put(entry.getLong("Id"), entry.getLong("Expiry"));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag entries = new ListTag();
            expiry.forEach((id, deadline) -> {
                CompoundTag entry = new CompoundTag();
                entry.putLong("Id", id);
                entry.putLong("Expiry", deadline);
                entries.add(entry);
            });
            tag.put("Ships", entries);
            return tag;
        }
    }
}
