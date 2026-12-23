package org.tdddd.eej.impl.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.tdddd.eej.impl.element.ElementStack;
import org.tdddd.eej.impl.registry.EejRecipes;

import java.util.ArrayList;
import java.util.List;

/**
 * Element synthesis: a main altar consumes the elements in the plate on top of it plus
 * mana from that plate and produces one result.
 *
 * <p>Framework only: no data files ship with it yet. A data file looks like
 * {@code {"elements": ["eej:water"], "result": "eej:ice"}}.</p>
 */
public class ElementSynthesisRecipe implements Recipe<SingleRecipeInput> {

    public static final MapCodec<ElementSynthesisRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(

            ResourceLocation.CODEC.listOf().fieldOf("elements").forGetter(recipe -> recipe.elements),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("mana", 0).forGetter(recipe -> recipe.mana),
            ItemStack.CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
    ).apply(instance, ElementSynthesisRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ElementSynthesisRecipe> STREAM_CODEC =
            StreamCodec.composite(

                    ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), recipe -> recipe.elements,
                    ByteBufCodecs.VAR_INT, recipe -> recipe.mana,
                    ItemStack.STREAM_CODEC, recipe -> recipe.result,
                    ElementSynthesisRecipe::new);

    private final List<ResourceLocation> elements;
    private final int mana;
    private final ItemStack result;

    public ElementSynthesisRecipe(List<ResourceLocation> elements, int mana,
                                  ItemStack result) {
        this.elements = List.copyOf(elements);
        this.mana = mana;
        this.result = result;
    }

    public List<ResourceLocation> elements() {
        return this.elements;
    }

    public int mana() {
        return this.mana;
    }

    public ItemStack result() {
        return this.result;
    }

    /** Order independent match: the plate must hold exactly the multiset the recipe asks for. */
    public boolean matchesElements(List<ResourceLocation> present) {
        if (present.size() != this.elements.size()) {
            return false;
        }
        List<ResourceLocation> remaining = new ArrayList<>(present);
        for (ResourceLocation required : this.elements) {
            if (!remaining.remove(required)) {
                return false;
            }
        }
        return remaining.isEmpty();
    }


    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return false; // matched through matchesElements instead of a container
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return this.result.copy();
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String getGroup() {
        return "";
    }

    @Override
    public RecipeSerializer<? extends Recipe<SingleRecipeInput>> getSerializer() {
        return EejRecipes.ELEMENT_SYNTHESIS_SERIALIZER.get();
    }

    @Override
    public RecipeType<? extends Recipe<SingleRecipeInput>> getType() {
        return EejRecipes.ELEMENT_SYNTHESIS.get();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return assemble(null, registries);
    }

    public static final class Serializer implements RecipeSerializer<ElementSynthesisRecipe> {
        @Override
        public MapCodec<ElementSynthesisRecipe> codec() { return MAP_CODEC; }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ElementSynthesisRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
