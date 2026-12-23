package org.tdddd.eej.impl.wand;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.tdddd.eej.impl.altar.AbstractAltarBlock;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Persistent "core altar" (核心祭台) store.
 *
 * <p>eej has two concepts that come close but are not the same thing:</p>
 * <ul>
 *     <li>{@code AltarItemContainer#isMainPedestal()} - a transient per-block-entity flag (not persisted);</li>
 *     <li>{@code AltarStructure#mainPedestal} - the default pedestal derived from the structure geometry.</li>
 * </ul>
 *
 * <p>Neither can answer "does this altar structure already have a core altar?" across a reload, so the wand adds this
 * small {@link SavedData}: one flat list of core altar positions per {@link ServerLevel} (a level's
 * {@code DataStorage} is already dimension scoped, so the dimension is implicit). A structure owns at most one entry:
 * {@link #findCore} checks membership against the structure's own block positions and {@link #setCore} drops whatever
 * core lived in the same structure before.</p>
 */
public class WandAltarData extends SavedData {

    private static final String DATA_NAME = "eej_wand_altars";
    private static final SavedData.Factory<WandAltarData> FACTORY =
            new SavedData.Factory<>(WandAltarData::new, WandAltarData::load, null);
    private final List<BlockPos> cores = new ArrayList<>();

    private static WandAltarData load(CompoundTag tag, HolderLookup.Provider registries) {
        WandAltarData data = new WandAltarData();
        for (long entry : tag.getLongArray("cores")) {
            data.cores.add(BlockPos.of(entry));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("cores", this.cores.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }

    public static WandAltarData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    /**
     * Returns the core altar of the structure whose blocks are {@code structurePositions}, or {@code null}.
     * Stale entries (block gone / no longer an altar block) are dropped on the way.
     */
    @Nullable
    public BlockPos findCore(ServerLevel level, Set<BlockPos> structurePositions) {
        BlockPos found = null;
        for (BlockPos pos : new ArrayList<>(this.cores)) {
            if (!structurePositions.contains(pos)) {
                continue;
            }
            if (!isStillAltar(level, pos)) {
                this.cores.remove(pos);
                setDirty();
                continue;
            }
            if (found == null) {
                found = pos;
            }
        }
        return found;
    }

    /** Makes {@code pos} the core altar of its structure, dropping any previous core of the same structure. */
    public void setCore(BlockPos pos, Set<BlockPos> structurePositions) {
        boolean changed = false;
        for (BlockPos existing : new ArrayList<>(this.cores)) {
            if (structurePositions.contains(existing)) {
                this.cores.remove(existing);
                changed = true;
            }
        }
        if (!this.cores.contains(pos)) {
            this.cores.add(pos.immutable());
            changed = true;
        }
        if (changed) {
            setDirty();
        }
    }

    /** Core altars of this level that are still valid altar blocks. */
    public List<BlockPos> validCores(ServerLevel level) {
        List<BlockPos> valid = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        for (BlockPos pos : this.cores) {
            if (seen.add(pos) && level.hasChunkAt(pos) && isStillAltar(level, pos)) {
                valid.add(pos);
            }
        }
        return valid;
    }

    private static boolean isStillAltar(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        return block instanceof AbstractAltarBlock altar && altar.isAltarBlock(block);
    }
}
