package org.tdddd.yawning_neko_api.data;

import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

public interface IAdaptationData extends INBTSerializable<CompoundTag> {
   net.neoforged.neoforge.registries.DeferredHolder<net.neoforged.neoforge.attachment.AttachmentType<?>,
         net.neoforged.neoforge.attachment.AttachmentType<AdaptationDataCapability>> CAPABILITY = YawningAttachments.ADAPTATION;

   int getAdaptationLevel(String var1);

   void setAdaptationLevel(String var1, int var2);

   Map<String, Integer> getAllAdaptations();

   void clearAdaptations();

   int getMaxAdaptations();

   void setMaxAdaptations(int var1);

   void recordAdaptation(String var1);

   String getLastDamagedType();

   void setLastDamagedType(String var1);

   int getDeathCount();

   void setDeathCount(int var1);

   void incrementDeathCount();

   String getCurrentConfigId();

   void setCurrentConfigId(String var1);

   long getBrokenAdaptationEndTick();

   void setBrokenAdaptationEndTick(long var1);

   boolean isInBrokenAdaptation(long var1);

   long getSpawnTime();

   void setSpawnTime(long var1);

   long getLastHurtTime();

   void setLastHurtTime(long var1);
}
