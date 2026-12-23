package org.tdddd.eej.impl.compat.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import org.tdddd.eej.api.mana.IManaStorage;
import org.tdddd.eej.api.mana.ManaFormat;
import org.tdddd.eej.impl.altar.PackedMudPedestal;
import org.tdddd.eej.impl.altar.blockentity.PackedMudPedestalBlockEntity;
import org.tdddd.eej.impl.capability.EejCapabilities;
import org.tdddd.eej.impl.eej;
import org.tdddd.eej.impl.element.plate.ElementAggregationPlate;
import org.tdddd.eej.impl.element.plate.blockentity.ElementAggregationPlateBlockEntity;
import org.tdddd.eej.impl.mana.CreativeManaSourceBlock;
import org.tdddd.eej.impl.mana.blockentity.CreativeManaSourceBlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.IElementHelper;

@WailaPlugin
public final class EejJadePlugin implements IWailaPlugin {
    private static final ResourceLocation UID = eej.asResource("mana_info");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(ManaProvider.INSTANCE, PackedMudPedestalBlockEntity.class);
        registration.registerBlockDataProvider(ManaProvider.INSTANCE, CreativeManaSourceBlockEntity.class);
        registration.registerBlockDataProvider(ManaProvider.INSTANCE, ElementAggregationPlateBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(ManaProvider.INSTANCE, PackedMudPedestal.class);
        registration.registerBlockComponent(ManaProvider.INSTANCE, CreativeManaSourceBlock.class);
        registration.registerBlockComponent(ManaProvider.INSTANCE, ElementAggregationPlate.class);
    }

    private enum ManaProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            IManaStorage storage = accessor.getLevel().getCapability(EejCapabilities.MANA_STORAGE,
                    accessor.getPosition(), null);
            if (storage != null) {
                tag.putInt("eej:Mana", storage.getManaStored());
                tag.putInt("eej:MaxMana", storage.getMaxManaStored());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag tag = accessor.getServerData();
            if (!tag.contains("eej:MaxMana")) {
                return;
            }
            int mana = tag.getInt("eej:Mana");
            int max = tag.getInt("eej:MaxMana");
            float progress = max > 0 ? Mth.clamp((float) mana / max, 0.0F, 1.0F) : 0.0F;
            float flash = accessor.getBlockEntity() instanceof PackedMudPedestalBlockEntity pedestal
                    ? pedestal.getManaFlashIntensity() : 0.0F;
            int color = 0xFFFF0000 | (Math.round(Mth.lerp(flash, 182, 32)) << 8)
                    | Math.round(Mth.lerp(flash, 193, 32));
            var helper = IElementHelper.get();
            var style = helper.progressStyle().color(color, 0xFF000000);
            tooltip.add(helper.progress(progress, Component.empty(), style, BoxStyle.getTransparent(), false)
                    .size(new Vec2(80, 10)));
            tooltip.append(Component.literal(ManaFormat.bar(mana, max)).withColor(color & 0xFFFFFF));
        }
    }
}
