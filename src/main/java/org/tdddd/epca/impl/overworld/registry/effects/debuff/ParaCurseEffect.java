package org.tdddd.epca.impl.overworld.registry.effects.debuff;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.tdddd.epca.impl.ModConfig;
import org.tdddd.epca.impl.MobStatsConfig;
import org.tdddd.epca.impl.overworld.difficulty.DifficultyEffects;
import org.tdddd.epca.impl.overworld.difficulty.DifficultyLevel;
import org.tdddd.epca.impl.overworld.registry.entities.entity.infested.InfestedFox;
import org.tdddd.epca.impl.overworld.registry.entities.entity.infested.InfestedSkeleton;
import org.tdddd.epca.impl.overworld.registry.entities.entity.infested.InfestedSpider;
import org.tdddd.epca.impl.overworld.registry.entities.entity.infested.InfestedSlime;
import org.tdddd.epca.impl.overworld.registry.entities.entity.infested.InfestedWolf;
import org.tdddd.epca.impl.overworld.registry.entities.entity.infested.WalkingFoxHead;
import org.tdddd.epca.impl.overworld.registry.entities.entity.infested.WalkingSpiderHead;
import org.tdddd.epca.impl.overworld.registry.entities.entity.onesent.Fins;
import org.tdddd.epca.impl.overworld.data.EntityConversionManager;
import org.tdddd.epca.impl.overworld.data.EvolutionManager;
import org.tdddd.epca.impl.overworld.registry.ModEffects;
import org.tdddd.epca.impl.overworld.registry.effects.RemovableEffect;
import org.tdddd.epca.impl.overworld.registry.ModEntities;
import org.tdddd.epca.impl.overworld.registry.ModParticles;
import org.tdddd.epca.impl.utils.ClientOnlyHelper;
import org.tdddd.epca.impl.utils.ConvertedEntitySupport;
import org.tdddd.epca.impl.utils.EffectApplicationInterceptor;
import org.tdddd.epca.impl.utils.EntityConversionUtil;
import org.tdddd.epca.impl.utils.ParasiteHelper;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class ParaCurseEffect extends MobEffect implements RemovableEffect {
    private static final int BASE_DURATION = 1200;
    private static final int SPREAD_INTERVAL = 10;
    private static final double SPREAD_RADIUS = 3.0;
    private static final double SMALL_ENTITY_THRESHOLD = 0.517;
    private static final double LARGE_ENTITY_THRESHOLD = 2.48;
    private static final int PARTICLE_SPAWN_INTERVAL = 10;
    private static final int MIN_PARTICLES = 3;
    private static final int MAX_PARTICLES = 5;

    public static final int MAX_PARA_CURSE_LEVEL = 5;

    private static final int CONVERSION_POINTS = 3;

    private static final int PARA_CURSE_LEVEL_POINTS = 3;
    private static final double PARTICLE_AREA_SIZE = 5.0;
    private static final int LEVEL3_SPREAD_INTERVAL = 20;
    private static final double LEVEL3_SPREAD_RADIUS = 2.5;
    private static final int LEVEL3_DURATION = 600;
    private static final int LEVEL3_AMPLIFIER = 2;

    public ParaCurseEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x990000);
    }

    public static boolean canApplyInLevel(Level level) {
        return !(DifficultyEffects.isLegendary(level));
    }

    public static boolean applyParaCurseEffect(LivingEntity target, int duration, int amplifier) {
        if (!canApplyInLevel(target.level())) return false;

        int cappedAmplifier = Math.min(amplifier, MAX_PARA_CURSE_LEVEL - 1);
        MobEffectInstance existing = target.getEffect(ModEffects.PARA_CURSE.get());
        int previousAmplifier = existing == null ? -1 : existing.getAmplifier();
        MobEffectInstance effect = new MobEffectInstance(
                ModEffects.PARA_CURSE.get(),
                duration,
                cappedAmplifier,
                false, false, true
        );

        boolean applied = EffectApplicationInterceptor.applyEffectSafely(target, effect);

        if (applied && cappedAmplifier > previousAmplifier && previousAmplifier >= 0
                && target.level() instanceof ServerLevel serverLevel) {
            var evolution = org.tdddd.epca.impl.overworld.data.EvolutionManager.forDimension(serverLevel);
            if (evolution != null) {
                evolution.addPoints(PARA_CURSE_LEVEL_POINTS * (cappedAmplifier - previousAmplifier));
            }
        }
        return applied;
    }

    public static boolean canApplyEffect(LivingEntity target, int newAmplifier) {
        MobEffectInstance existingEffect = target.getEffect(ModEffects.PARA_CURSE.get());

        if (existingEffect == null) {
            return true;
        }

        if (newAmplifier > existingEffect.getAmplifier()) {
            return true;
        }

        return false;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        Level level = entity.level();

        if (ModConfig.isCurseImmune(entity)) {
            if (!level.isClientSide) {
                entity.removeEffect(ModEffects.PARA_CURSE.get());
                entity.getPersistentData().remove("PARA_CURSE");
            }
            return;
        }

        if (level.isClientSide) {
            if (level.getGameTime() % PARTICLE_SPAWN_INTERVAL == 0) {
                spawnParaCurseParticles(entity);
            }
            return;
        }

        if (entity instanceof Player || ParasiteHelper.isParasite(entity)) {
            executeOriginalLogic(entity, amplifier);
            return;
        }

        if (DifficultyEffects.getEffectiveDifficulty(level) == DifficultyLevel.LEGENDARY) {
            tryConvertEntity(entity, amplifier, true);
        }

        executeOriginalLogic(entity, amplifier);
    }

    private void executeOriginalLogic(LivingEntity entity, int amplifier) {
        Level level = entity.level();
        if (level.isClientSide) return;

        if (ModConfig.isParasitePeaceful()) {
            if (!ModConfig.isInTargetWhitelist(entity)) {
                return;
            }
        }

        MobEffectInstance effect = entity.getEffect(ModEffects.PARA_CURSE.get());
        if (effect == null) return;

        int duration = effect.getDuration();

        if (duration <= 1) {
            handleUpgrade(entity, amplifier);
            return;
        }

        if (amplifier >= 1 && duration % SPREAD_INTERVAL == 0) {
            spreadEffect(entity, amplifier);
        }

        if (amplifier >= 5 && !level.isClientSide) {
            long gameTime = level.getGameTime();
            if (gameTime % LEVEL3_SPREAD_INTERVAL == 0) {
                spreadLevel3Effect(entity);
            }
        }

        if (amplifier >= 3) {
            CompoundTag tag = entity.getPersistentData();
            String key = "ParaCurseLevel4Triggered";
            if (!tag.getBoolean(key)) {
                tag.putBoolean(key, true);

                double x = entity.getX();
                double y = entity.getY();
                double z = entity.getZ();

                if (entity.getBbWidth() < LARGE_ENTITY_THRESHOLD * 0.8 ||
                        entity.getBbHeight() < LARGE_ENTITY_THRESHOLD * 0.8) {
                    tryConvertEntity(entity, amplifier, false);
                }
                if (!(entity instanceof Player)) {
                    applyEffectInArea(entity.level(), x, y, z, 7, 1200, 0);
                }
            }
        }

        if (amplifier > 0) {
            tryConvertEntity(entity, amplifier, false);
        }
    }

    private void spawnParaCurseParticles(LivingEntity entity) {
        // 领巢者自身带虫咒缚身时不生成这些粒子（不影响 effect 本身效果）
        if (entity instanceof Player player && isHiveLeaderPlayer(player)) {
            return;
        }
        Level level = entity.level();
        double centerX = entity.getX();
        double centerY = entity.getY() + entity.getBbHeight() / 2;
        double centerZ = entity.getZ();

        ThreadLocalRandom random = ThreadLocalRandom.current();
        int particleCount = MIN_PARTICLES + random.nextInt(MAX_PARTICLES - MIN_PARTICLES + 1);

        for (int i = 0; i < particleCount; i++) {
            double x = centerX + (random.nextDouble() - 0.5) * PARTICLE_AREA_SIZE;
            double y = centerY + (random.nextDouble() - 0.5) * PARTICLE_AREA_SIZE;
            double z = centerZ + (random.nextDouble() - 0.5) * PARTICLE_AREA_SIZE;
            level.addParticle(ModParticles.PARA_CURSE.get(), x, y, z, 0, 0, 0);
        }
    }

    private static boolean isHiveLeaderPlayer(Player player) {
        UUID id = player.getUUID();
        if (org.tdddd.epca.impl.overworld.data.HiveLeaderManager.isHiveLeader(id)) {
            return true;
        }
        // 客户端（专用服务器上的远程玩家）只有同步过来的缓存可用
        return player.level().isClientSide
                && org.tdddd.epca.impl.overworld.data.HiveLeaderClientCache.isHiveLeader(id);
    }

    public static void tryConvertEntity(LivingEntity entity, int amplifier, boolean forceConversion) {
        if (ModConfig.isInConversionModImmunityWhitelist(entity)) {
            return;
        }
        if (ModConfig.isInfectableMobDisabled(entity)) {
            return;
        }

        if ((entity instanceof Player) || ParasiteHelper.isParasite(entity)) {
            return;
        }

        if (!MobStatsConfig.canConvert(entity)) {
            return;
        }

        if (amplifier >= 4 && entity.isAlive()) {

            CompoundTag earlyNbt = entity.saveWithoutId(new CompoundTag());
            boolean earlySmall = entity.getBbWidth() < SMALL_ENTITY_THRESHOLD ||
                    entity.getBbHeight() < SMALL_ENTITY_THRESHOLD;
            boolean earlyLarge = entity.getBbWidth() > LARGE_ENTITY_THRESHOLD ||
                    entity.getBbHeight() > LARGE_ENTITY_THRESHOLD;
            EntityConversionManager.EntityConversionRule earlyRule =
                    EntityConversionManager.getConversionRule(entity.getType(), earlyNbt);
                ConversionPlan earlyPlan = planConversion(entity, earlyRule, earlyNbt, earlySmall, earlyLarge);
                // 转化现在瞬间完成，不再有紫色过渡/延迟
                executePlan(entity, earlyPlan);
            entity.getPersistentData().remove("KilledByParasite");
            return;
        }

        CompoundTag persistentData = entity.getPersistentData();
        if (persistentData.getBoolean("BeingConvertedByGnat")) {
            return;
        }
        boolean killedByParasite = persistentData.getBoolean("KilledByParasite");
        boolean isSmallEntity = entity.getBbWidth() < SMALL_ENTITY_THRESHOLD ||
                entity.getBbHeight() < SMALL_ENTITY_THRESHOLD;
        boolean isLargeEntity = entity.getBbWidth() > LARGE_ENTITY_THRESHOLD ||
                entity.getBbHeight() > LARGE_ENTITY_THRESHOLD;

        CompoundTag nbt = entity.saveWithoutId(new CompoundTag());
        EntityType<?> entityType = entity.getType();
        EntityConversionManager.EntityConversionRule rule = EntityConversionManager.getConversionRule(entityType, nbt);

        boolean isBaby = nbt.getInt("Age") < 0;

        boolean canConvert = false;

        if (forceConversion) {

            canConvert = entity.isAlive();
        } else if (amplifier >= 3 && (entity.getBbWidth() < LARGE_ENTITY_THRESHOLD * 1.2 || entity.getBbHeight() < LARGE_ENTITY_THRESHOLD * 1.2)) {

            canConvert = entity.isAlive();
        }
        else if (amplifier >= 2 && rule != null && hasNbtConditions(rule) && EntityConversionManager.checkNBTConditions(rule, nbt) && (entity.getBbWidth() <= LARGE_ENTITY_THRESHOLD || entity.getBbHeight() <= LARGE_ENTITY_THRESHOLD)) {

            canConvert = entity.isAlive();
        } else if (amplifier >= 1 && rule != null && hasNbtConditions(rule) && EntityConversionManager.checkNBTConditions(rule, nbt) && isBaby) {

            canConvert = entity.isAlive();
        }
        else {

            float healthThreshold = 0.3f;
            if (entity.hasEffect(org.tdddd.epca.impl.overworld.registry.ModEffects.SYMBIOSIS_LIE.get())) {
                healthThreshold = entity.hasEffect(org.tdddd.epca.impl.overworld.registry.ModEffects.CONTEMPT_INORGANIC.get())
                        ? 0.10f : 0.05f;
            }
            canConvert = (entity.getHealth() <= entity.getMaxHealth() * healthThreshold) ||
                    (killedByParasite && isSmallEntity && !entity.isAlive());
        }

        if (canConvert) {
            ConversionPlan plan = planConversion(entity, rule, nbt, isSmallEntity, isLargeEntity);

            // 转化现在瞬间完成，不再有紫色过渡/延迟
            executePlan(entity, plan);
            persistentData.remove("KilledByParasite");
        }
    }

    private static ConversionPlan planConversion(LivingEntity entity,
                                                 EntityConversionManager.EntityConversionRule rule,
                                                 CompoundTag nbt,
                                                 boolean isSmallEntity,
                                                 boolean isLargeEntity) {
        if (rule != null && rule.generic_target) {
            return new ConversionPlan(null, true, isSmallEntity, isLargeEntity);
        }

        boolean isFinsConversion = hasFinsNearby(entity) && entity.hasEffect(ModEffects.PARA_CURSE.get());
        if (isFinsConversion && rule != null && rule.fins_to != null && !rule.fins_to.isEmpty()) {
            return new ConversionPlan(rule.fins_to, false, isSmallEntity, isLargeEntity);
        }

        boolean generic = false;
        if (rule != null) {
            if (rule.small_entity_priority && isSmallEntity) {
                generic = true;
            }
            String target = EntityConversionManager.getConversionTarget(rule, nbt);
            if (target != null && !target.isEmpty()) {
                return new ConversionPlan(target, generic, isSmallEntity, isLargeEntity);
            }
            return new ConversionPlan(null, generic, isSmallEntity, isLargeEntity);
        }

        return new ConversionPlan(null, true, isSmallEntity, isLargeEntity);
    }

    public static void executePlan(LivingEntity entity, ConversionPlan plan) {
        if (plan == null || planIsEmpty(plan)) {
            return;
        }

        if (plan.targetEntity != null && !plan.targetEntity.isEmpty()) {
            convertUsingDataPackRule(entity, plan.targetEntity);
        }

        if (plan.generic) {
            performGenericConversion(entity, plan.isSmallEntity, plan.isLargeEntity);
        }
    }

    private static InfestedSpider.Variant rollSpiderVariant(ServerLevel level, EntityType<?> sourceType) {
        if (sourceType == EntityType.CAVE_SPIDER) {
            return InfestedSpider.Variant.CAVE;
        }
        float roll = level.getRandom().nextFloat();
        if (roll < 0.30F) {
            return InfestedSpider.Variant.BLOOD;
        }
        if (roll < 0.45F) {
            return InfestedSpider.Variant.CAVE;
        }
        return InfestedSpider.Variant.DEFAULT;
    }

    public static final class ConversionPlan {
        public final String targetEntity;
        public final boolean generic;
        public final boolean isSmallEntity;
        public final boolean isLargeEntity;

        public ConversionPlan(String targetEntity, boolean generic,
                              boolean isSmallEntity, boolean isLargeEntity) {
            this.targetEntity = targetEntity;
            this.generic = generic;
            this.isSmallEntity = isSmallEntity;
            this.isLargeEntity = isLargeEntity;
        }
    }

    public static boolean isConfiguredConversion(
            EntityConversionManager.EntityConversionRule rule, ConversionPlan plan) {
        return rule != null && !planIsEmpty(plan);
    }

    public static boolean planIsEmpty(ConversionPlan plan) {
        return plan == null || (!plan.generic && (plan.targetEntity == null || plan.targetEntity.isEmpty()));
    }

    private static boolean hasNbtConditions(EntityConversionManager.EntityConversionRule rule) {
        return rule.nbt_conditions != null && !rule.nbt_conditions.isEmpty();
    }

    private static void convertUsingDataPackRule(LivingEntity entity, String targetEntity) {
        if (targetEntity == null || targetEntity.isEmpty()) {
            return;
        }

        ResourceLocation target = new ResourceLocation(targetEntity);
        EntityType<?> entityType = ForgeRegistries.ENTITY_TYPES.getValue(target);

        if (entityType != null && entity.level() instanceof ServerLevel serverLevel) {
            try {
                Entity newEntity = entityType.create(serverLevel);
                if (newEntity != null) {

                    newEntity.setPos(entity.getX(), entity.getY(), entity.getZ());
                    newEntity.setYRot(entity.getYRot());
                    newEntity.setXRot(entity.getXRot());

                    if (entity instanceof Wolf wolf && newEntity instanceof InfestedWolf infestedWolf) {
                        if (wolf.isTame()) {
                            int collarColor = wolf.getCollarColor().getId();
                            infestedWolf.setCollarColor(collarColor);
                        }
                        if (wolf.getOwnerUUID() != null) {
                            infestedWolf.setOwnerUUID(wolf.getOwnerUUID());
                        }

                    }
                    if (entity instanceof Fox fox && newEntity instanceof InfestedFox infestedFox) {

                        Fox.Type foxVariant = fox.getVariant();
                        if (foxVariant == Fox.Type.SNOW) {
                            infestedFox.setVariant(InfestedFox.Variant.SNOW);
                        } else {
                            infestedFox.setVariant(InfestedFox.Variant.DEFAULT);
                        }
                    }
                    if (entity instanceof Fox fox && newEntity instanceof WalkingFoxHead walkingFoxHead) {

                        Fox.Type foxVariant = fox.getVariant();
                        if (foxVariant == Fox.Type.SNOW) {
                            walkingFoxHead.setVariant(WalkingFoxHead.Variant.SNOW);
                        } else {

                            walkingFoxHead.setVariant(WalkingFoxHead.Variant.DEFAULT);
                        }
                    }

                    boolean convertingSpider = entity.getType() == EntityType.SPIDER
                            || entity.getType() == EntityType.CAVE_SPIDER;
                    if (convertingSpider) {
                        InfestedSpider.Variant rolled = rollSpiderVariant(serverLevel, entity.getType());
                        if (newEntity instanceof InfestedSpider infestedSpider) {
                            infestedSpider.setVariant(rolled);
                            infestedSpider.applyInheritedEffects(entity.getActiveEffects());
                        }
                        if (newEntity instanceof WalkingSpiderHead walkingHead) {
                            walkingHead.setVariant(WalkingSpiderHead.Variant.values()[rolled.ordinal()]);
                            walkingHead.applyInheritedEffects(entity.getActiveEffects());
                        }
                    }

                    if (entity.getType() == EntityType.SKELETON &&
                            target.equals(new ResourceLocation("epca:infested_skeleton")) &&
                            newEntity instanceof InfestedSkeleton infestedSkeleton) {

                        LivingEntity livingEntity = (LivingEntity) entity;
                        ItemStack bow = livingEntity.getItemInHand(InteractionHand.MAIN_HAND);
                        boolean hasFlame = bow.getEnchantmentLevel(Enchantments.FLAMING_ARROWS) > 0;
                        infestedSkeleton.setVariant(hasFlame ?
                                InfestedSkeleton.Variant.FIRED :
                                InfestedSkeleton.Variant.DEFAULT);
                    }

                    if (entity.hasCustomName()) {
                        newEntity.setCustomName(entity.getCustomName());
                        newEntity.setCustomNameVisible(entity.isCustomNameVisible());
                    }

                    // 体型透传：原版史莱姆的 Size（1/2/4）映射到单实体虫染史莱姆的体型（0/1/3）
                    if (entity instanceof Slime vanillaSlime && newEntity instanceof InfestedSlime infestedSlime) {
                        infestedSlime.setSize(InfestedSlime.fromVanillaSlimeSize(vanillaSlime.getSize()), true);
                    }

                    playConversionEffects(entity);
                    entity.remove(Entity.RemovalReason.KILLED);

                    if (newEntity instanceof LivingEntity convertedLiving) {
                        ConvertedEntitySupport.initializeConvertedEntity(convertedLiving);

        if (entity.level() instanceof ServerLevel convertedLevel) {
            var evolution = org.tdddd.epca.impl.overworld.data.EvolutionManager.forDimension(convertedLevel);
            if (evolution != null) {
                evolution.addPoints(CONVERSION_POINTS);
            }
        }
                    }

                    serverLevel.addFreshEntity(newEntity);

                    sendConversionFade(newEntity);
                }
            } catch (Exception e) {
                // 不再静默吞掉：转化失败要能在日志里看到（以前这里空的 catch 让“某某生物不转化”无从排查）
                org.tdddd.epca.impl.epca.LOGGER.error(
                        "[epca] failed to convert " + entity.getType() + " -> " + target, e);
            }
        }
    }

    private static void performGenericConversion(LivingEntity entity, boolean isSmallEntity, boolean isLargeEntity) {

        playConversionEffects(entity);

        if (isSmallEntity) {
            if (entity.isInWater()) {
                convertToContaminatedWater(entity);
            } else {
                EntityConversionUtil.convertTo(entity, ModEntities.SMALL_INCOMPLETE_FORM.get());
            }
        } else if (isLargeEntity) {
            EntityConversionUtil.convertTo(entity, ModEntities.LARGE_INCOMPLETE_FORM.get());
        } else {
            EntityConversionUtil.convertTo(entity, ModEntities.MEDIUM_INCOMPLETE_FORM.get());
        }

        if (entity.level() instanceof ServerLevel serverLevel) {
            org.tdddd.epca.impl.overworld.registry.ModParticles.spawnConversion(serverLevel,
                    entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(), 3, 0xFFFFFF);
        }
    }

    private static void playConversionEffects(LivingEntity entity) {

        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.ZOMBIE_INFECT, SoundSource.HOSTILE, 1.0F, 1.0F);

        if (shouldSpawnMeatParticles(entity)) {
            spawnConversionParticles(entity);
        }
    }

    private static boolean shouldSpawnMeatParticles(LivingEntity entity) {
        CompoundTag nbt = entity.saveWithoutId(new CompoundTag());
        EntityConversionManager.EntityConversionRule rule =
                EntityConversionManager.getConversionRule(entity.getType(), nbt);
        return rule == null || rule.shouldSpawnMeatParticles();
    }

    private static void spawnConversionParticles(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            int count = 3 + serverLevel.getRandom().nextInt(3);
            serverLevel.sendParticles(ModParticles.LIVING_FLESH.get(),
                    entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                    count, 0.5, 0.5, 0.5, 0.05);
        }
    }

    public static void markKilledByParasite(LivingEntity entity) {
        entity.getPersistentData().putBoolean("KilledByParasite", true);
    }

    private static boolean hasFinsNearby(LivingEntity entity) {
        AABB area = new AABB(
                entity.getX() - 1.5, entity.getY() - 1.5, entity.getZ() - 1.5,
                entity.getX() + 1.5, entity.getY() + 1.5, entity.getZ() + 1.5
        );

        return !entity.level().getEntitiesOfClass(Fins.class, area).isEmpty();
    }

    private void applyEffectInArea(Level level, double x, double y, double z, double radius, int duration, int amplifier) {
        if (DifficultyEffects.isLegendary(level)) return;
        if (level.isClientSide) return;

        AABB area = new AABB(
                x - radius, y - radius, z - radius,
                x + radius, y + radius, z + radius
        );

        for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class, area,
                e -> !e.hasEffect(ModEffects.PARA_CURSE.get()) &&
                        !isImmuneEntity(e) &&
                        !ParasiteHelper.isParasite(e) &&
                        (!ModConfig.isParasitePeaceful() || ModConfig.isInTargetWhitelist(e))
        )) {
            target.addEffect(new MobEffectInstance(
                    ModEffects.PARA_CURSE.get(),
                    duration,
                    amplifier,
                    false, false, true
            ));
        }
    }

    private void handleUpgrade(LivingEntity entity, int currentAmplifier) {
        if (entity instanceof Player) return;

        int newAmplifier = currentAmplifier;

        if (currentAmplifier < 5) {
            int nextAmplifier = currentAmplifier + 1;

            if (currentAmplifier == 2 && !ModConfig.isParaCurseLevel4Allowed()) {
                nextAmplifier = 2;
            }
            newAmplifier = nextAmplifier;
        }

        if (newAmplifier == 2 && !isImmuneEntity(entity) && !ParasiteHelper.isParasite(entity)) {
            CompoundTag persistentData = entity.getPersistentData();
            String tagKey = "ParaCurseLevel3Triggered";

            if (!persistentData.getBoolean(tagKey)) {
                persistentData.putBoolean(tagKey, true);

                if (entity.level() instanceof ServerLevel serverLevel) {
                    EvolutionManager manager = EvolutionManager.forDimension(serverLevel);
                    manager.addPoints(6);
                }
            }
        }

        entity.removeEffect(ModEffects.PARA_CURSE.get());
        entity.addEffect(new MobEffectInstance(
                ModEffects.PARA_CURSE.get(),
                BASE_DURATION,
                newAmplifier,
                false, false, true
        ));
    }

    private boolean isImmuneEntity(LivingEntity entity) {
        return ModConfig.isCurseImmune(entity) || ModConfig.isInConversionModImmunityWhitelist(entity);
    }

    private void spreadEffect(LivingEntity source, int amplifier) {
        if (source instanceof Player) return;
        if (amplifier < 1) return;

        AABB area = new AABB(
                source.getX() - SPREAD_RADIUS,
                source.getY() - SPREAD_RADIUS,
                source.getZ() - SPREAD_RADIUS,
                source.getX() + SPREAD_RADIUS,
                source.getY() + SPREAD_RADIUS,
                source.getZ() + SPREAD_RADIUS
        );

        for (LivingEntity target : source.level().getEntitiesOfClass(
                LivingEntity.class, area,
                e -> e != source &&
                        !e.hasEffect(ModEffects.PARA_CURSE.get()) &&
                        !isImmuneEntity(e) &&
                        !ParasiteHelper.isParasite(e) &&
                        (!ModConfig.isParasitePeaceful() || ModConfig.isInTargetWhitelist(e))
        )) {
            target.addEffect(new MobEffectInstance(
                    ModEffects.PARA_CURSE.get(),
                    BASE_DURATION,
                    0,
                    false, false, true
            ));
        }
    }

    private void spreadLevel3Effect(LivingEntity source) {
        if (source instanceof Player) return;
        AABB area = new AABB(
                source.getX() - LEVEL3_SPREAD_RADIUS,
                source.getY() - LEVEL3_SPREAD_RADIUS,
                source.getZ() - LEVEL3_SPREAD_RADIUS,
                source.getX() + LEVEL3_SPREAD_RADIUS,
                source.getY() + LEVEL3_SPREAD_RADIUS,
                source.getZ() + LEVEL3_SPREAD_RADIUS
        );

        for (LivingEntity target : source.level().getEntitiesOfClass(
                LivingEntity.class, area,
                e -> e != source &&
                        !isImmuneEntity(e) &&
                        !ParasiteHelper.isParasite(e) &&
                        (!ModConfig.isParasitePeaceful() || ModConfig.isInTargetWhitelist(e))
        )) {

            target.addEffect(new MobEffectInstance(
                    ModEffects.PARA_CURSE.get(),
                    LEVEL3_DURATION,
                    LEVEL3_AMPLIFIER,
                    false, false, true
            ));
        }
    }

    private static void convertToContaminatedWater(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel) {
            EntityType<?> entityType = ModEntities.CONTAMINATED_WATER.get();

            if (LivingEntity.class.isAssignableFrom(entityType.getBaseClass())) {

                EntityConversionUtil.convertTo(entity, (EntityType<? extends LivingEntity>) entityType);
            } else {

                convertToNonLivingEntity(entity, entityType);
            }
        }
    }

    private static void convertToNonLivingEntity(LivingEntity originalEntity, EntityType<?> targetType) {
        if (!(originalEntity.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Entity newEntity = targetType.create(serverLevel);
        if (newEntity != null) {

            newEntity.setPos(originalEntity.getX(), originalEntity.getY(), originalEntity.getZ());
            newEntity.setYRot(originalEntity.getYRot());
            newEntity.setXRot(originalEntity.getXRot());

            playConversionEffects(originalEntity);

            originalEntity.remove(Entity.RemovalReason.KILLED);

            serverLevel.addFreshEntity(newEntity);

            org.tdddd.epca.impl.overworld.registry.ModParticles.spawnConversion(serverLevel, newEntity, 3, 0xFFFFFF);

            sendConversionFade(newEntity);
        }
    }

    public static void sendConversionFade(Entity newEntity) {
        if (newEntity instanceof LivingEntity livingNew) {
            if (livingNew.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                int variant = 0;
                if (livingNew.getType().is(org.tdddd.epca.impl.overworld.registry.ModTags.INFESTED)) variant = 1;
                else if (livingNew.getType().is(org.tdddd.epca.impl.overworld.registry.ModTags.ONESENT)) variant = 2;
                else if (livingNew.getType().is(org.tdddd.epca.impl.overworld.registry.ModTags.POVERTY)) variant = 3;
                else if (livingNew.getType().is(org.tdddd.epca.impl.overworld.registry.ModTags.RESHAPE)) variant = 4;

                org.tdddd.epca.impl.overworld.registry.ModParticles.spawnConversion(serverLevel, livingNew, variant, 0x3F5A2A);
            }
            // 紫色转化淡出（ColorEffectPacket / TYPE_CONVERSION_FADE）已移除
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean isRemovable() {
        return false;
    }
}
