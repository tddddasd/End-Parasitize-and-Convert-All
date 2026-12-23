package org.tdddd.epca.impl.events;

import org.tdddd.epca.impl.utils.ItemCustomData;

import com.google.common.collect.Multimap;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.epca;
import org.tdddd.yawning_neko_api.damages.ModDamageTypes;

import java.util.Collection;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID)
public class EnderBladeAttackHandler {
    @SubscribeEvent
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        Level level = event.getEntity().level();
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Player player)) return;
        if (!(source.getDirectEntity() instanceof LivingEntity)) return;
        LivingEntity target = event.getEntity();

        ItemStack weapon = player.getMainHandItem();
        if (weapon.isEmpty()) return;

        CompoundTag tag = ItemCustomData.read(weapon);
        if (tag == null || !tag.getBoolean("epca:ender_blade")) return;

        float baseAttack = getWeaponAttackDamage(weapon);
        float extra = (baseAttack + 1) * 0.25f;

        Registry<DamageType> registry = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        Holder<DamageType> holder = registry.getHolderOrThrow(ModDamageTypes.MINIMUM);
        DamageSource minimumSource = new DamageSource(holder);
        target.hurt(minimumSource, extra);
    }

    private static float getWeaponAttackDamage(ItemStack stack) {
        return (float) stack.getAttributeModifiers().modifiers().stream()
                .filter(entry -> entry.slot().test(EquipmentSlot.MAINHAND) && entry.attribute().equals(Attributes.ATTACK_DAMAGE))
                .mapToDouble(entry -> entry.modifier().amount()).sum();
    }
}
