package org.tdddd.epca.impl.overworld.registry.entities.entity.misc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.tdddd.epca.impl.overworld.registry.ModBlocks;
import org.tdddd.epca.impl.overworld.registry.ModItems;
import org.tdddd.epca.impl.overworld.registry.blocks.block.InfestedCaveSpiderWeb;

public class InfestedCaveSpiderWebProjectile extends AbstractInfestedSpiderWebProjectile {
    public InfestedCaveSpiderWebProjectile(EntityType<? extends InfestedCaveSpiderWebProjectile> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.INFESTED_CAVE_SPIDER_WEB_PROJECTILE.get();
    }

    @Override
    protected Block webBlock() {
        return ModBlocks.INFESTED_CAVE_SPIDER_WEB.get();
    }

    @Override
    protected BlockState markWeb(BlockState web) {
        return InfestedCaveSpiderWeb.markSpiderWeb(web, true);
    }
}
