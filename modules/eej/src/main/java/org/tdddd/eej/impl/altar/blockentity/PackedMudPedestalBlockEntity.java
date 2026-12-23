package org.tdddd.eej.impl.altar.blockentity;

import net.minecraft.core.BlockPos;
import org.tdddd.eej.api.mana.ManaStorage;
import org.tdddd.eej.impl.network.AltarManaSyncPacket;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;
import org.tdddd.eej.api.AltarItemContainer;
import org.tdddd.eej.impl.altar.AbstractAltarBlock;
import org.tdddd.eej.impl.network.EejNetwork;
import org.tdddd.eej.impl.network.PedestalItemSyncPacket;
import org.tdddd.eej.impl.registry.EejBlockEntities;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class PackedMudPedestalBlockEntity extends BlockEntity implements AltarItemContainer {
    public static final int MAX_MANA = 50;
    private static final long MANA_FLASH_HOLD_MS = 200L;
    private static final long MANA_FLASH_FADE_MS = 1600L;
    private final ManaStorage manaStorage = new ManaStorage(MAX_MANA).onChanged(this::onManaChanged);
    private long clientManaFlashStartedAt;

    private final ItemStackHandler itemHandler = createHandler();
    private final Map<Direction, IItemHandler> sideHandlers = new EnumMap<>(Direction.class);

    private List<String> filterData = Collections.emptyList();
    private boolean isMainPedestal = false;
    private int clientRenderTick = 0;

    public PackedMudPedestalBlockEntity(BlockPos pos, BlockState state) {
        super(EejBlockEntities.PACKED_MUD_PEDESTAL.get(), pos, state);
        for (Direction dir : Direction.values()) {
            sideHandlers.put(dir, new SideFilteredItemHandler(dir));
        }
    }

    public IItemHandler getSidedInventory(@Nullable Direction side) { return sideHandlers.get(side); }

    private ItemStackHandler createHandler() {
        return new ItemStackHandler(1) {
            protected void onContentsChanged(int slot) {
                setChanged();
                if (level != null) {
                    requestModelDataUpdate();
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                }
            }

            @Override
            public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
                return true;
            }

            @Override
            public int getSlotLimit(int slot) {
                
                return 64;
            }
        };
    }

    @Override
    public boolean hasItem() {
        return !itemHandler.getStackInSlot(0).isEmpty();
    }

    @Override
    public ItemStack getItem() {
        return itemHandler.getStackInSlot(0);
    }

    @Override
    public void setItem(ItemStack stack) {
        if (stack.isEmpty()) {
            clearItem();
        } else {
            itemHandler.setStackInSlot(0, stack.copy());
            syncToClient();
        }
    }

    @Override
    public void clearItem() {
        itemHandler.setStackInSlot(0, ItemStack.EMPTY);
        syncToClient();
    }

    @Override
    public List<String> getFilterData() {
        return filterData;
    }

    @Override
    public void setFilterData(List<String> data) {
        this.filterData = data == null ? Collections.emptyList() : new ArrayList<>(data);
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public boolean isMainPedestal() {
        return isMainPedestal;
    }

    @Override
    public void setMainPedestal(boolean isMain) {
        this.isMainPedestal = isMain;
    }

    public ManaStorage getManaStorage() {
        return this.manaStorage;
    }

    private void onManaChanged() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
            this.syncMana();
        }
    }

    
    public void syncMana() {
        this.sendMana(false);
    }

    private void sendMana(boolean flash) {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingChunk(
                serverLevel,
                new net.minecraft.world.level.ChunkPos(this.worldPosition.getX() >> 4,
                        this.worldPosition.getZ() >> 4),
                new AltarManaSyncPacket(this.worldPosition, this.manaStorage.getManaStored(), flash));
    }

    
    public void flashManaBar() {
        if (this.level != null && !this.level.isClientSide) {
            this.setChanged();
            this.sendMana(true);
        } else {
            
            this.clientManaFlashStartedAt = System.currentTimeMillis();
        }
    }

    
    public void applyClientMana(int mana, boolean flash) {
        this.manaStorage.setManaSilently(mana);
        if (flash) {
            this.clientManaFlashStartedAt = System.currentTimeMillis();
        }
    }

    
    public float getManaFlashIntensity() {
        if (this.clientManaFlashStartedAt <= 0L) {
            return 0.0F;
        }
        long elapsed = System.currentTimeMillis() - this.clientManaFlashStartedAt;
        if (elapsed < 0L) {
            return 0.0F;
        }
        if (elapsed <= MANA_FLASH_HOLD_MS) {
            return 1.0F;
        }
        long fading = elapsed - MANA_FLASH_HOLD_MS;
        if (fading >= MANA_FLASH_FADE_MS) {
            return 0.0F;
        }
        return 1.0F - (float) fading / (float) MANA_FLASH_FADE_MS;
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, net.minecraft.core.HolderLookup.Provider registries) {
        handleUpdateTag(pkt.getTag(), registries);
        if (level != null && level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            requestModelDataUpdate();
        }
    }



    @Override
    public void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        manaStorage.load(tag);
        if (tag.contains("inventory")) {
            itemHandler.deserializeNBT(registries, tag.getCompound("inventory"));
        }
        if (tag.contains("filterData")) {
            ListTag list = tag.getList("filterData", Tag.TAG_STRING);
            filterData = new ArrayList<>();
            for (Tag t : list) {
                filterData.add(t.getAsString());
            }
        } else {
            filterData = Collections.emptyList();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        manaStorage.save(tag);
        tag.put("inventory", itemHandler.serializeNBT(registries));
        ListTag list = new ListTag();
        for (String s : filterData) {
            list.add(StringTag.valueOf(s));
        }
        tag.put("filterData", list);
    }

    private class SideFilteredItemHandler implements IItemHandler {
        private final Direction side;

        SideFilteredItemHandler(Direction side) {
            this.side = side;
        }

        private boolean isLocked() {
            if (level == null) return true;
            BlockState state = level.getBlockState(worldPosition);
            if (state.getBlock() instanceof AbstractAltarBlock altarBlock) {
                return altarBlock.isLocked(level, worldPosition);
            }
            return true;
        }

        private void notifyChange() {
            setChanged();
            if (level != null && !level.isClientSide) {
                requestModelDataUpdate();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                syncToClient();
            }
        }

        @Override
        public int getSlots() {
            return itemHandler.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return itemHandler.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (isLocked()) return stack;
            if (side == Direction.UP || side == Direction.DOWN) return stack;
            if (!itemHandler.getStackInSlot(slot).isEmpty()) return stack;

            if (!PackedMudPedestalBlockEntity.this.isMainPedestal()) {
                if (!PackedMudPedestalBlockEntity.this.filterData.isEmpty()) {
                    if (!AltarItemContainer.matchesFilter(stack,
                            PackedMudPedestalBlockEntity.this.filterData)) {
                        return stack;
                    }
                }
            }

            ItemStack remaining = itemHandler.insertItem(slot, stack, simulate);
            if (!simulate && (remaining.isEmpty() || remaining.getCount() < stack.getCount())) {
                notifyChange();
            }
            return remaining;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (isLocked()) return ItemStack.EMPTY;
            if (side != Direction.DOWN) return ItemStack.EMPTY;

            ItemStack extracted = itemHandler.extractItem(slot, amount, simulate);
            if (!simulate && !extracted.isEmpty()) {
                notifyChange();
            }
            return extracted;
        }

        @Override
        public int getSlotLimit(int slot) {
            return itemHandler.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (isLocked()) return false;
            if (side == Direction.UP || side == Direction.DOWN) return false;
            return itemHandler.getStackInSlot(slot).isEmpty() && itemHandler.isItemValid(slot, stack);
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, PackedMudPedestalBlockEntity be) {
        if (level.isClientSide) {
            be.clientRenderTick++;
            if (be.clientRenderTick >= 10) {
                be.clientRenderTick = 0;
                be.requestModelDataUpdate();
                if (be.level != null) {
                    be.level.sendBlockUpdated(pos, state, state, 3);
                }
            }
        }
    }

    @OnlyIn(Dist.CLIENT)
    public void syncItem(ItemStack stack) {
        if (stack.isEmpty()) {
            clearItem();
        } else {
            itemHandler.setStackInSlot(0, stack.copy());
        }
        requestModelDataUpdate();
        if (level != null && level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private void syncToClient() {
        if (level == null || level.isClientSide) return;
        ItemStack stack = getItem();
        ServerLevel serverLevel = (ServerLevel) level;
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingChunk(
                serverLevel, new net.minecraft.world.level.ChunkPos(worldPosition),
                new PedestalItemSyncPacket(worldPosition, stack));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        syncMana();
        if (level instanceof ServerLevel) {
            syncToClient();
        }
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        loadWithComponents(tag, registries);
        if (level != null && level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            requestModelDataUpdate();
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
