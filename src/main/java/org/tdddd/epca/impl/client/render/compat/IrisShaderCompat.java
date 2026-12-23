package org.tdddd.epca.impl.client.render.compat;

import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

public final class IrisShaderCompat {

    private static final boolean IRIS_LOADED = detectIrisLoaded();

    private IrisShaderCompat() {
    }

    private static boolean detectIrisLoaded() {
        try {
            ModList modList = ModList.get();
            return modList != null && (modList.isLoaded("oculus") || modList.isLoaded("iris"));
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isIrisLoaded() {
        return IRIS_LOADED;
    }

    // Iris and older Oculus releases expose the API under different packages.
    private static final Method shadow = findShadowQuery();
    private static Object api;

    private static Method findShadowQuery() {
        if (!IRIS_LOADED) return null;
        for (String prefix : new String[]{"net.irisshaders.iris", "net.coderbot.iris"}) {
            try {
                Class<?> type = Class.forName(prefix + ".api.v0.IrisApi");
                Method query = type.getMethod("isRenderingShadowPass");
                api = type.getMethod("getInstance").invoke(null);
                return query;
            } catch (ReflectiveOperationException | LinkageError ignored) {}
        }
        return null;
    }

    public static boolean shadowPass() {
        if (shadow == null) return false;
        try {
            return Boolean.TRUE.equals(shadow.invoke(api));
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    public static boolean shouldDeferItemLayer(ItemDisplayContext context) {
        return context != ItemDisplayContext.GUI && WorldShaderPass.collecting();
    }
}
