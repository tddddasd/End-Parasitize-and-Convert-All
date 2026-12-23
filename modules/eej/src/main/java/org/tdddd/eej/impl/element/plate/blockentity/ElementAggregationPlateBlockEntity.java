package org.tdddd.eej.impl.element.plate.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import org.jetbrains.annotations.Nullable;
import org.tdddd.eej.api.mana.IManaStorage;
import org.tdddd.eej.api.mana.ManaStorage;
import org.tdddd.eej.impl.recipe.ElementAggregationRecipe;
import org.tdddd.eej.impl.registry.EejBlockEntities;
import org.tdddd.eej.impl.registry.EejRecipes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stores the element ids fed into an {@link org.tdddd.eej.impl.element.plate.ElementAggregationPlate}.
 *
 * <p>Only ids are stored, not item stacks: every element is the same item and the element type is the
 * id. Elements can never be removed. A single output slot holds the element an aggregation produced,
 * and the plate also stores up to {@link #MAX_MANA} mana for element synthesis.</p>
 */
public class ElementAggregationPlateBlockEntity extends BlockEntity {

    /** Maximum number of element items a single plate can hold. */
    public static final int MAX_ELEMENTS = 9;
    /** Mana this plate can store. */
    public static final int MAX_MANA = 10;

    private static final String KEY_ELEMENTS = "Elements";

    private final List<ResourceLocation> elements = new ArrayList<>();
    private final ManaStorage mana = new ManaStorage(MAX_MANA).onChanged(this::setChanged);
    /** Single output slot: element results stay here and are drawn at the plate centre. */
    private ItemStack outputSlot = ItemStack.EMPTY;

    public ElementAggregationPlateBlockEntity(BlockPos pos, BlockState state) {
        super(EejBlockEntities.ELEMENT_AGGREGATION_PLATE.get(), pos, state);
    }

    public IManaStorage manaStorage() {
        return this.mana;
    }

    public int mana() {
        return this.mana.getManaStored();
    }

    public int consumeMana(int amount) {
        return this.mana.consume(amount);
    }

    public void consumeElements() {
        this.elements.clear();
        this.setChanged();
        this.sync();
    }

    /** Read-only view of the stored element ids, in insertion order. */
    public List<ResourceLocation> elements() {
        return Collections.unmodifiableList(this.elements);
    }

    public int elementCount() {
        return this.elements.size();
    }

    public boolean isFull() {
        return this.elements.size() >= MAX_ELEMENTS;
    }

    public ItemStack outputSlot() {
        return this.outputSlot;
    }

    public void setOutputSlot(ItemStack stack) {
        this.outputSlot = stack == null ? ItemStack.EMPTY : stack;
        this.setChanged();
        this.sync();
    }

    /** Hands the output slot to {@code player} and clears it. */
    public ItemStack takeOutputSlot(Player player) {
        if (this.outputSlot.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = this.outputSlot.copy();
        if (!player.getInventory().add(taken)) {
            player.drop(taken, false);
        }
        this.outputSlot = ItemStack.EMPTY;
        this.setChanged();
        this.sync();
        return taken;
    }

    /** Stores one element id. Returns false when the plate is full. */
    public boolean tryInsert(Player player, ItemStack held, ResourceLocation elementId) {
        if (this.isFull()) {
            return false;
        }
        this.elements.add(elementId);
        this.setChanged();
        this.sync();
        if (!player.isCreative()) {
            held.shrink(1);
        }
        return true;
    }

    /**
     * Runs one element aggregation: finds a recipe whose element multiset matches the stored elements
     * exactly, consumes them and puts the result in the output slot.
     */
    public ItemStack craftAggregation(Level level) {
        if (this.elements.isEmpty() || level.isClientSide || !this.outputSlot.isEmpty()) {
            return ItemStack.EMPTY;
        }
        for (var holder : level.getRecipeManager().getAllRecipesFor(EejRecipes.ELEMENT_AGGREGATION.get())) {
            ElementAggregationRecipe recipe = holder.value();
            if (!recipe.matchesElements(this.elements)) {
                continue;
            }
            ItemStack result = recipe.assemble(null, level.registryAccess());
            this.elements.clear();
            this.setOutputSlot(result);
            return result;
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (ResourceLocation id : this.elements) {
            list.add(StringTag.valueOf(id.toString()));
        }
        tag.put(KEY_ELEMENTS, list);
        this.mana.save(tag);
        if (!this.outputSlot.isEmpty()) {
            tag.put("Output", this.outputSlot.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.elements.clear();
        for (Tag value : tag.getList(KEY_ELEMENTS, Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(value.getAsString());
            if (id != null && this.elements.size() < MAX_ELEMENTS) {
                this.elements.add(id);
            }
        }
        this.mana.load(tag);
        this.outputSlot = ItemStack.parseOptional(registries, tag.getCompound("Output"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    /** Marks the block for a client sync; called whenever the stored elements or the mana change. */
    private void sync() {
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }
}
