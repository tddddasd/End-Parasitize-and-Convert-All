package org.tdddd.eej.api.mob;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.List;


public interface IMobEnchantments {

    
    List<MobEnchantment> getAll();

    
    int getLevel(net.minecraft.core.Holder<Enchantment> enchantment);

    boolean hasAny();

    
    boolean apply(net.minecraft.core.Holder<Enchantment> enchantment, int level, int durationTicks);

    boolean remove(net.minecraft.core.Holder<Enchantment> enchantment);

    boolean clear();

    
    boolean tickDown();

    
    void setAll(List<MobEnchantment> entries);

    void copyFrom(IMobEnchantments other);

    CompoundTag save();

    void load(CompoundTag tag);
}
