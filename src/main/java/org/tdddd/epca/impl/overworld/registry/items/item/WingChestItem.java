package org.tdddd.epca.impl.overworld.registry.items.item;

import org.tdddd.epca.impl.utils.ItemCustomData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;

public abstract class WingChestItem extends ArmorItem {
    public final WingChestManager.WingType wingType;

    public WingChestItem(net.minecraft.core.Holder<ArmorMaterial> material, Type type, Properties properties, WingChestManager.WingType wingType) {
        super(material, type, properties);
        this.wingType = wingType;
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        super.onCraftedBy(stack, level, player);

        CompoundTag tag = ItemCustomData.readOrEmpty(stack);
        if (!tag.contains("AdaptationCount")) {
            tag.putInt("AdaptationCount", 0);
        }
        ItemCustomData.write(stack, tag);
    }

    @SubscribeEvent
    public void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Pre event) {

        Player player = event.getEntity();
        ItemStack chestItem = player.getItemBySlot(EquipmentSlot.CHEST);

        if (chestItem.getItem() == this &&
                !WingChestManager.activeWingTypes.containsKey(player.getUUID())) {
            WingChestManager.registerWingPlayer(player, wingType);
        }
    }
}
