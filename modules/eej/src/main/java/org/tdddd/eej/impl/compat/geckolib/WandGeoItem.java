package org.tdddd.eej.impl.compat.geckolib;

import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.tdddd.eej.impl.eej;
import org.tdddd.eej.impl.wand.WandItem;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class WandGeoItem extends WandItem implements GeoItem {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.wand.idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public static WandItem create(Properties properties) {
        return new WandGeoItem(properties);
    }

    private WandGeoItem(Properties properties) {
        super(properties);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 0, state -> state.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GeoItemRenderer<WandGeoItem> renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new GeoItemRenderer<>(new Model());
                }
                return renderer;
            }
        });
    }

    private static final class Model extends GeoModel<WandGeoItem> {
        @Override
        public ResourceLocation getModelResource(WandGeoItem item) {
            return eej.asResource("geo/item/wand.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(WandGeoItem item) {
            return eej.asResource("textures/item/wand.png");
        }

        @Override
        public ResourceLocation getAnimationResource(WandGeoItem item) {
            return eej.asResource("animations/wand.animation.json");
        }
    }
}
