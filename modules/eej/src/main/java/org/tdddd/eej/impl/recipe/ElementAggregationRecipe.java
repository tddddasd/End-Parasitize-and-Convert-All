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
 * Element aggregation: a multiset of element ids inside an element aggregation plate turns
 * into one result element.
 *
 * <p>Framework only: no data files ship with it yet. A data file looks like
 * {@code {"elements": ["eej:fire", "eej:fire"], "result": "eej:spirit"}}.</p>
 */
public class ElementAggregationRecipe implements Recipe<SingleRecipeInput> {

    public static final MapCodec<ElementAggregationRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(

            ResourceLocation.CODEC.listOf().fieldOf("elements").forGetter(recipe -> recipe.elements),
            ResourceLocation.CODEC.fieldOf("result").forGetter(recipe -> recipe.resultElement)
    ).apply(instance, ElementAggregationRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ElementAggregationRecipe> STREAM_CODEC =
            StreamCodec.composite(

                    ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), recipe -> recipe.elements,
                    ResourceLocation.STREAM_CODEC, recipe -> recipe.resultElement,
                    ElementAggregationRecipe::new);

    private final List<ResourceLocation> elements;
    private final ResourceLocation resultElement;

    public ElementAggregationRecipe(List<ResourceLocation> elements,
                     ResourceLocation resultElement) {
        this.elements = List.copyOf(elements);
        this.resultElement = resultElement;
    }

    public List<ResourceLocation> elements() {
        return this.elements;
    }

    public ResourceLocation resultElement() {
        return this.resultElement;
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
        return ElementStack.create(this.resultElement);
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
        return EejRecipes.ELEMENT_AGGREGATION_SERIALIZER.get();
    }

    @Override
    public RecipeType<? extends Recipe<SingleRecipeInput>> getType() {
        return EejRecipes.ELEMENT_AGGREGATION.get();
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

    public static final class Serializer implements RecipeSerializer<ElementAggregationRecipe> {
        @Override
        public MapCodec<ElementAggregationRecipe> codec() { return MAP_CODEC; }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ElementAggregationRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
