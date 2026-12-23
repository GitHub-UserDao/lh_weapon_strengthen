package dev.lhkongyu.lhweaponstrengthen.config.editor;

import static dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig.MAX_LEVEL;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

final class ConfigEditorValidation {
    static final List<String> WEAPON_TYPES = List.of("melee", "ranged", "magic_staff");
    static final List<String> TROPHY_TYPES = List.of("common", "exquisite", "rare", "epic", "legend");
    static final Map<String, List<String>> STRENGTHEN_FIELDS = Map.of(
            "soul_costs", List.of(),
            "experience_costs", List.of(),
            "weapon", List.of("attack", "attack_speed"),
            "ranged_weapon", List.of("ranged_attack"),
            "magic_staffs", List.of("magic_damage", "ars_spell_damage"),
            "tool", List.of("mining_speed"),
            "armor", List.of("armor", "armor_toughness"));
    private static final Set<String> OPERATIONS = Set.of("addition", "multiply_base", "multiply_total");

    private ConfigEditorValidation() {}

    record Rules(Predicate<String> knownItem, Predicate<String> knownAttribute,
                 Set<String> occupationAttributes, Predicate<String> validNbt) {
        Rules(Predicate<String> knownItem, Predicate<String> knownAttribute, Set<String> occupationAttributes) {
            this(knownItem, knownAttribute, occupationAttributes, text -> true);
        }
    }

    static void validate(ConfigSection section, JsonObject original, JsonObject edited, Rules rules) {
        switch (section) {
            case STRENGTHEN -> strengthen(original, edited, rules);
            case WEAPON_TYPES -> weaponTypes(original, edited, rules);
            case COMMON -> ForgeTomlConfigEditor.COMMON.validate(edited);
            case CLIENT -> ForgeTomlConfigEditor.CLIENT.validate(edited);
        }
    }

    private static void strengthen(JsonObject original, JsonObject edited, Rules rules) {
        require(edited.keySet().equals(STRENGTHEN_FIELDS.keySet()), "Missing or unknown strengthen category");
        STRENGTHEN_FIELDS.forEach((key, fields) -> {
            JsonArray levels = array(edited, key);
            if (levels.equals(original.get(key))) return;
            require(levels.size() == MAX_LEVEL, key + ": expected exactly levels +1 to +" + MAX_LEVEL);
            Set<Integer> seen = new HashSet<>();
            for (JsonElement entry : levels) {
                JsonObject level = object(entry, key + " level");
                require(seen.add(integer(level, "lv", 1, MAX_LEVEL)), key + ": duplicate level");
                if ("experience_costs".equals(key)) {
                    integer(level, "levels", 0, Integer.MAX_VALUE);
                    continue;
                }
                if ("soul_costs".equals(key)) {
                    integer(level, "souls", 0, Integer.MAX_VALUE);
                    continue;
                }
                number(level, "durability_bonus", 0, 1000);
                for (String field : fields) number(level, field, -1000000, 1000000);
                if (!level.has("extra_attributes")) continue;
                for (JsonElement element : array(level, "extra_attributes")) {
                    if (contains(original, key, "extra_attributes", element)) continue;
                    JsonObject bonus = object(element, "Extra attribute");
                    String id = text(bonus, "attribute_id");
                    require(rules.knownAttribute().test(id), "Unknown attribute: " + id);
                    operation(bonus);
                    number(bonus, "value", -1000000, 1000000);
                }
            }
        });
    }

    private static void weaponTypes(JsonObject original, JsonObject edited, Rules rules) {
        for (String type : WEAPON_TYPES) {
            JsonArray ids = array(edited, type);
            if (ids.equals(original.get(type))) continue;
            Set<String> seen = new HashSet<>();
            for (JsonElement entry : ids) {
                String id = text(entry, type);
                require(seen.add(id), type + ": duplicate item " + id);
                require(contains(original, type, entry) || rules.knownItem().test(id), "Unknown item: " + id);
            }
        }
    }

    private static boolean contains(JsonElement parent, String field, JsonElement needle) {
        if (!(parent instanceof JsonObject object) || !(object.get(field) instanceof JsonArray entries)) return false;
        for (JsonElement entry : entries) if (entry.equals(needle)) return true;
        return false;
    }

    private static boolean contains(JsonElement parent, String field, String child, JsonElement needle) {
        if (!(parent instanceof JsonObject object) || !(object.get(field) instanceof JsonArray entries)) return false;
        for (JsonElement entry : entries) if (contains(entry, child, needle)) return true;
        return false;
    }

    private static void identifier(String value, String label) {
        require(value.matches("[a-zA-Z0-9_-][a-zA-Z0-9_.-]{0,127}"), label + ": " + value);
    }

    private static void operation(JsonObject entry) {
        require(OPERATIONS.contains(text(entry, "operation")), "Unknown attribute operation");
    }

    private static JsonObject object(JsonElement entry, String field) {
        if (entry instanceof JsonObject object) return object;
        throw new IllegalArgumentException(field + " must be an object");
    }

    private static JsonArray array(JsonObject object, String field) {
        if (object.get(field) instanceof JsonArray entries) return entries;
        throw new IllegalArgumentException(field + " must be a list");
    }

    private static String text(JsonObject record, String field) {
        return text(record.get(field), field);
    }

    private static String text(JsonElement element, String field) {
        require(element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString(),
                field + " must be text");
        String value = element.getAsString();
        require(value.length() <= 16384, field + " is too long");
        return value;
    }

    private static String optionalText(JsonObject record, String field) {
        return record.has(field) && !record.get(field).isJsonNull() ? text(record, field) : "";
    }

    private static int integer(JsonObject record, String field, int minimum, int maximum) {
        double value = number(record, field, minimum, maximum);
        require(value == Math.rint(value), field + " must be an integer");
        return (int) value;
    }

    private static double number(JsonObject record, String field, double minimum, double maximum) {
        JsonElement element = record.get(field);
        require(element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber(),
                field + " must be a number");
        double value = element.getAsDouble();
        require(Double.isFinite(value) && value >= minimum && value <= maximum,
                field + " must be between " + minimum + " and " + maximum);
        return value;
    }

    private static void optionalNumber(JsonObject record, String field, double minimum, double maximum) {
        if (record.has(field)) number(record, field, minimum, maximum);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }
}
