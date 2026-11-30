package org.tdddd.epca.impl.client;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.client.organ.HiveLeaderOrganKeys;
import org.tdddd.epca.impl.client.render.EpcaRenderClient;
import org.tdddd.epca.impl.overworld.data.EPCANoteLang;
import org.tdddd.epca.impl.overworld.registry.ModMenus;
import org.tdddd.epca.impl.overworld.registry.gui.menus.SwallowCystScreen;
import org.tdddd.epca.impl.overworld.registry.ModItems;
import org.tdddd.epca.impl.overworld.registry.particles.AdaptationParticleProvider;
import org.tdddd.epca.impl.overworld.registry.ModParticles;
import org.tdddd.epca.impl.overworld.registry.particles.partices.*;

@Mod.EventBusSubscriber(modid = epca.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void onClientSetup1(FMLClientSetupEvent event) {

        EpcaRenderClient.onClientSetup(event);

        event.enqueueWork(() -> {

            EpcaClientSettings.syncToCompanion();
            MenuScreens.register(ModMenus.SWALLOW_CYST.get(), SwallowCystScreen::new);
            Item bloodyClock = ModItems.BLOODY_CLOCK.get();
            ItemProperties.register(bloodyClock, new ResourceLocation("stage"),
                    (stack, level, entity, seed) -> {
                        Level world = level;
                        if (entity instanceof LivingEntity) world = entity.level();
                        if (world == null) return 0f;
                        int stage = ClientEvolutionData.getStageForDimension(world);

                        return (float)(stage + 2);
                    });
        });
    }

    /**
     * 笔记专用语言文件（assets/epca/lang/para_curse_note/*.json）的加载钩子。
     *
     * Minecraft 只会自动加载 assets/&lt;ns&gt;/lang/&lt;code&gt;.json，子目录 lang 不会被加载，
     * 所以这里挂一个客户端资源重载监听：启动、F3+T、切换资源包时都会把拆分语言重新读进
     * EPCANoteLang 的表里。真正的读取放在 prepare（异步线程）里，apply 不需要额外动作。
     */
    @SubscribeEvent
    public static void onRegisterClientReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SimplePreparableReloadListener<Void>() {
            @Override
            protected Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
                EPCANoteLang.reload(resourceManager);
                return null;
            }

            @Override
            protected void apply(Void value, ResourceManager resourceManager, ProfilerFiller profiler) {
                // 语言表已在 prepare 阶段读完，这里无事可做
            }
        });
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(HiveLeaderOrganKeys.OPEN_ORGANS);
        event.register(HiveLeaderOrganKeys.TELEPORT);

        event.register(HiveLeaderOrganKeys.DECOMPOSE_PARASITE);
        event.register(HiveLeaderOrganKeys.TOGGLE_ORGAN_MODEL);

        // 种阶主动技能（默认未绑定，由玩家在按键设置里自行绑定）。
        event.register(HiveLeaderOrganKeys.SPECIES_CONVERT_RIPPER);
        event.register(HiveLeaderOrganKeys.SPECIES_RESHAPE_BUFF);

        // 寄生体指挥菜单（默认未绑定，由领巢者在按键设置里自行绑定）。
        event.register(org.tdddd.epca.impl.client.command.HiveCommandKeys.OPEN_MENU);
        // 路线库快捷键：不打开菜单加点 / 结束编辑并下达（默认都未绑定）。
        event.register(org.tdddd.epca.impl.client.command.HiveCommandKeys.ADD_ROUTE_POINT);
        event.register(org.tdddd.epca.impl.client.command.HiveCommandKeys.FINISH_ROUTE);
        // RTS 视角：进入/退出 + 切换“移动后行为（待机/游荡）”（默认都未绑定）。
        event.register(org.tdddd.epca.impl.client.command.HiveCommandKeys.TOGGLE_RTS);
        event.register(org.tdddd.epca.impl.client.command.HiveCommandKeys.TOGGLE_RTS_MOVE_MODE);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(
                ModParticles.SPLASHI.get(),
                spriteSet -> {
                    if (spriteSet == null) {
                        return null;
                    }
                    return new SplashiParticle.Provider(spriteSet);
                });

        event.registerSpriteSet(
                ModParticles.PARA_CURSE.get(),
                spriteSet -> {
                    if (spriteSet == null) {
                        return null;
                    }
                    return new ParaCurseParticle.ParaCurseParticleProvider(spriteSet);
                });

        event.registerSpriteSet(
                ModParticles.BLEEDING.get(),
                spriteSet -> {
                    if (spriteSet == null) {
                        return null;
                    }
                    return new BleedingParticle.BleedingParticleProvider(spriteSet);
                });

        event.registerSpriteSet(ModParticles.CONVERSION.get(), spriteSet ->
                spriteSet == null ? null : new org.tdddd.epca.impl.client.particles.ConversionParticle.Provider(spriteSet, true));
        event.registerSpriteSet(ModParticles.HORIZONTAL_CONVERSION.get(), spriteSet ->
                spriteSet == null ? null : new org.tdddd.epca.impl.client.particles.HorizontalConversionParticle.Provider(spriteSet));
        for (var type : java.util.List.of(ModParticles.INFESTED_CONVERSION, ModParticles.ONESENT_CONVERSION,
                ModParticles.POVERTY_CONVERSION, ModParticles.RESHAPE_CONVERSION)) {
            event.registerSpriteSet(type.get(), spriteSet ->
                    spriteSet == null ? null : new org.tdddd.epca.impl.client.particles.ConversionParticle.Provider(spriteSet, false));
        }

        event.registerSpriteSet(
                ModParticles.LIVING_FLESH.get(),
                spriteSet -> {
                    if (spriteSet == null) {
                        return null;
                    }
                    return new LivingFleshParticle.Provider(spriteSet);
                });

        event.registerSpriteSet(
                ModParticles.WAVE.get(),
                spriteSet -> {
                    if (spriteSet == null) {
                        return null;
                    }
                    return new WaveParticle.WaveParticleProvider(spriteSet);
                });

        event.registerSpriteSet(
                ModParticles.WAVE_SMALL.get(),
                spriteSet -> {
                    if (spriteSet == null) {
                        return null;
                    }
                    return new WaveSmallParticle.WaveSmallParticleProvider(spriteSet);
                });

        event.registerSpriteSet(
                ModParticles.INFESTIVE_GAS.get(),
                spriteSet -> {
                    if (spriteSet == null) {
                        return null;
                    }
                    return new InfestiveGasParticle.InfestiveGasParticleProvider(spriteSet);
                });

        event.registerSpriteSet(
                ModParticles.BIOMASS.get(),
                spriteSet -> {
                    if (spriteSet == null) {
                        return null;
                    }
                    return new BiomassParticle.BiomassParticleProvider(spriteSet);
                });

        event.registerSpriteSet(
                ModParticles.BIOMASS_BOOM_SMALL.get(),
                spriteSet -> {
                    if (spriteSet == null) {
                        return null;
                    }
                    return new BiomassBoomSmallParticle.BiomassBoomSmallParticleProvider(spriteSet);
                });

        event.registerSpriteSet(
                ModParticles.BIOMASS_BOOM_MEDI.get(),
                spriteSet -> {
                    if (spriteSet == null) {
                        return null;
                    }
                    return new BiomassBoomMediParticle.BiomassBoomMediParticleProvider(spriteSet);
                });

        event.registerSpriteSet(ModParticles.F_ADAPTATION.get(), AdaptationParticleProvider::new);
        event.registerSpriteSet(ModParticles.P_ADAPTATION.get(), AdaptationParticleProvider::new);
    }
}
