package org.tdddd.epca.impl.events;

import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.overworld.registry.entities.EpcaEntityManager;
import org.tdddd.epca.impl.overworld.registry.entities.entity.infested.*;
import org.tdddd.epca.impl.overworld.registry.entities.entity.link.StageIBeckon;
import org.tdddd.epca.impl.overworld.registry.entities.entity.link.StageIIBeckon;
import org.tdddd.epca.impl.overworld.registry.entities.entity.onesent.*;
import org.tdddd.epca.impl.overworld.registry.entities.entity.poverty.*;
import org.tdddd.epca.impl.overworld.registry.entities.entity.reshape.ReshapeLongarms;
import org.tdddd.epca.impl.overworld.registry.entities.entity.reshape.ReshapeYelloweye;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.overworld.registry.ModEntities;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
public class ModEntityEvents {

    @SubscribeEvent
    public static void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        EpcaEntityManager.createAttributes(event);
    }

    @SubscribeEvent
    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(ModEntities.CURBUG.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Curbug::checkBuglinSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.RIPPER.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Ripper::checkRupterSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.SMALL_INCOMPLETE_FORM.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, IncompleteFormEntity::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_ZOMBIE.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedZombie::checkInfestedZombieSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_ZOMBIE_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingZombieHead::checkWalkingZombieHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_HUSK.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedHusk::checkInfestedHuskSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_HUSK_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingHuskHead::checkWalkingHuskHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_DROWNED_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingDrownedHead::checkWalkingDrownedHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_DROWNED.get(), net.minecraft.world.entity.SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedDrowned::checkInfestedDrownedSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.MEDIUM_INCOMPLETE_FORM.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, IncompleteFormEntity::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.BIOMASS_SMALL.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BiomassMob::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.STAGE_I_BECKON.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, StageIBeckon::checkStageIBeckonSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_PILLAGER.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedPillager::checkInfestedPillagerSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_PILLAGER_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingPillagerHead::checkWalkingPillagerHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_VINDICATOR.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedVindicator::checkInfestedVindicatorSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_VINDICATOR_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingVindicatorHead::checkWalkingVindicatorHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_VILLAGER.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedVillager::checkInfestedVillagerSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_VILLAGER_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingVillagerHead::checkWalkingVillagerHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_ZOMBIE_VILLAGER.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedZombieVillager::checkInfestedZombieVillagerSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_ZOMBIE_VILLAGER_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingZombieVillagerHead::checkWalkingZombieVillagerHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.FINS.get(), net.minecraft.world.entity.SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fins::checkFinsSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_PIG.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedPig::checkInfestedPigSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_PIG_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingPigHead::checkWalkingPigHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_SHEEP.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedSheep::checkInfestedSheepSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_SHEEP_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingSheepHead::checkWalkingSheepHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.LARGE_INCOMPLETE_FORM.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LargeIncompleteForm::checkLargeIncompleteFormSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_COW.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedCow::checkInfestedCowSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_COW_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingCowHead::checkWalkingCowHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.MOZZIE.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mozzie::checkGnatSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_SLIME.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedSlime::checkInfestedSlimeSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.LIVING_FLESH_SIZE0.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LivingFleshEntity::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.LIVING_FLESH_SIZE1.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LivingFleshEntity::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.LIVING_FLESH_SIZE2.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LivingFleshEntity::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.LIVING_FLESH_SIZE3.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LivingFleshEntity::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.LIVING_FLESH_SIZE4.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LivingFleshEntity::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_WOLF.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedWolf::checkInfestedWolfSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_WOLF_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingWolfHead::checkWalkingWolfHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.RESHAPE_LONGARMS.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ReshapeLongarms::checkReshapeLongarmsSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.BIOMASS_MEDIUM.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BiomassMob::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.STAGE_II_BECKON.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, StageIIBeckon::checkStageIIBeckonSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_CHICKEN_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingChickenHead::checkWalkingChickenHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_CHICKEN.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedChicken::checkInfestedChickenSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.FLYING_CARRIER.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, FlyingCarrier::checkFlyingCarrierSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_ENDERMAN.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedEnderman::checkInfestedEndermanSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_ENDERMAN_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingEndermanHead::checkWalkingEndermanHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_ENDERMITE.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedEndermite::checkInfestedEndermiteSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_SILVERFISH.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedSilverfish::checkInfestedSilverfishSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.LIGHT_CARRIER.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LightCarrier::checkLightCarrierSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_SKELETON.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedSkeleton::checkInfestedSkeletonSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_SKELETON_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingSkeletonHead::checkWalkingSkeletonHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.RESHAPE_YELLOWEYE.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ReshapeYelloweye::checkReshapeYelloweyeSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_FOX.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedFox::checkInfestedFoxSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_FOX_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingFoxHead::checkWalkingFoxHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_BAT.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedBat::checkInfestedBatSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.INFESTED_SPIDER.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, InfestedSpider::checkInfestedSpiderSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.WALKING_SPIDER_HEAD.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalkingSpiderHead::checkWalkingSpiderHeadSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
    }
}
