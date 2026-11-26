package org.tdddd.epca.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ConfigLayout {
    private static final String RULE = "#".repeat(105);
    private static final String DIVIDER = "-".repeat(104) + "#";

    private ConfigLayout() {
    }

    public static String[] section(String key, String title, String... description) {
        List<String> lines = new ArrayList<>();
        lines.add(RULE);
        lines.add(" " + key);
        lines.add(DIVIDER);
        lines.add(" " + title);
        for (String line : description) {
            lines.add("  " + line);
        }
        lines.add(RULE);
        lines.add(" ");
        return lines.toArray(new String[0]);
    }

    public static String[] value(String... lines) {
        String[] result = new String[lines.length + 1];
        result[0] = " ";
        System.arraycopy(lines, 0, result, 1, lines.length);
        return result;
    }

    public static String displayName(String path) {
        StringBuilder result = new StringBuilder();
        for (String word : path.split("_")) {
            if (result.length() > 0) {
                result.append(' ');
            }
            result.append(romanNumeral(word));
        }
        return result.toString();
    }

    public static String[] mobSection(String entityId, Map<String, Double> defaults) {
        double health = defaultOf(defaults, "max_health");
        double damage = defaultOf(defaults, "attack_damage");
        double armor = defaultOf(defaults, "armor");
        return section("epca:" + entityId, displayName(entityId),
                "Base Health: " + health,
                "Base Damage: " + damage,
                "Base Armor: " + armor);
    }

    private static double defaultOf(Map<String, Double> defaults, String key) {
        if (defaults == null) {
            return 0.0D;
        }
        Double value = defaults.get(key);
        return value == null ? 0.0D : value;
    }

    private static String romanNumeral(String word) {
        return switch (word) {
            case "i" -> "I";
            case "ii" -> "II";
            case "iii" -> "III";
            case "iv" -> "IV";
            case "v" -> "V";
            default -> {
                if (word.isEmpty()) {
                    yield word;
                }
                yield Character.toUpperCase(word.charAt(0)) + word.substring(1);
            }
        };
    }
}
