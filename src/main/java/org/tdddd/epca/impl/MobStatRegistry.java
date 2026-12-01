package org.tdddd.epca.impl;

import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class MobStatRegistry {
    private static final Map<String, Supplier<AttributeSupplier>> ENTRIES = new LinkedHashMap<>();

    private MobStatRegistry() {
    }

    public static void register(String name, Supplier<AttributeSupplier> attributes) {
        ENTRIES.put(name, attributes);
    }

    public static Map<String, Supplier<AttributeSupplier>> entries() {
        return Collections.unmodifiableMap(ENTRIES);
    }
}
