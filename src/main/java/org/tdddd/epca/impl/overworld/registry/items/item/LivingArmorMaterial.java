package org.tdddd.epca.impl.overworld.registry.items.item;

import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.overworld.registry.ModItems;

public final class LivingArmorMaterial {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, epca.MODID);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> INSTANCE = MATERIALS.register("living_armor", () ->
            new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS, 4, ArmorItem.Type.LEGGINGS, 8,
                    ArmorItem.Type.CHESTPLATE, 10, ArmorItem.Type.HELMET, 4), 10,
                    SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(ModItems.RESHAPE_SHELL.get()),
                    List.of(new ArmorMaterial.Layer(epca.asResource("living_armor"))), 3.0F, 0.0F));

    private LivingArmorMaterial() {}
}
