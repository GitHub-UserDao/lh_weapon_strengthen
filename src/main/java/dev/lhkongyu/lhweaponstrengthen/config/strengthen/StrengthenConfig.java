package dev.lhkongyu.lhweaponstrengthen.config.strengthen;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.config.BundledDefaults;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.util.thread.EffectiveSide;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

public class StrengthenConfig {

    public static final int MAX_LEVEL = 25;
    public static final String DIRECTORY = "normal_strengthen";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final Path PATH = FMLPaths.CONFIGDIR.get().resolve(LHWeaponStrengthen.MODID).resolve(DIRECTORY);

    private static final Type WEAPONS = new TypeToken<List<ItemWeapons>>(){}.getType();
    private static final Type TOOLS = new TypeToken<List<ItemTool>>(){}.getType();
    private static final Type RANGED = new TypeToken<List<ItemRangedWeapons>>(){}.getType();
    private static final Type ARMOR = new TypeToken<List<ItemArmor>>(){}.getType();
    private static final Type MAGIC = new TypeToken<List<ItemMagicStaff>>(){}.getType();

    private static final Type COSTS = new TypeToken<List<SoulCost>>(){}.getType();
    private static final Type XP_COSTS = new TypeToken<List<ExperienceCost>>(){}.getType();
    private static volatile Tables server = tables(
            defaults("weapon.json", WEAPONS), defaults("tool.json", TOOLS),
            defaults("ranged_weapon.json", RANGED), defaults("armor.json", ARMOR),
            defaults("magic_staffs.json", MAGIC), defaults("soul_costs.json", COSTS),
                defaults("experience_costs.json", XP_COSTS));
    private static volatile Tables client;

    public static void load() {
        try {
            reloadFromEditor();
        } catch (Exception e) {
            LHWeaponStrengthen.LOGGER.error("Failed load strengthen config", e);
        }
    }

    public static void reloadFromEditor() throws IOException {
        Files.createDirectories(PATH);
        server = tables(
                    loadFile("weapon.json", WEAPONS),
                    loadFile("tool.json", TOOLS),
                    loadFile("ranged_weapon.json", RANGED),
                    loadFile("armor.json", ARMOR),
                    loadFile("magic_staffs.json", MAGIC),
                    loadFile("soul_costs.json", COSTS),
                loadFile("experience_costs.json", XP_COSTS));
    }

    public static JsonObject snapshot() {
        Tables data = server;
        JsonObject json = new JsonObject();
        // Gson 自动推断类型时会跳过不可变映射的匿名 values 视图。
        json.add("weapon", GSON.toJsonTree(List.copyOf(data.weapons().values()), WEAPONS));
        json.add("tool", GSON.toJsonTree(List.copyOf(data.tools().values()), TOOLS));
        json.add("ranged_weapon", GSON.toJsonTree(List.copyOf(data.ranged().values()), RANGED));
        json.add("armor", GSON.toJsonTree(List.copyOf(data.armor().values()), ARMOR));
        json.add("magic_staffs", GSON.toJsonTree(List.copyOf(data.magic().values()), MAGIC));
        json.add("soul_costs", GSON.toJsonTree(List.copyOf(data.costs().values()), COSTS));
        json.add("experience_costs", GSON.toJsonTree(List.copyOf(data.experience().values()), XP_COSTS));
        json.addProperty("auto_switch_souls", autoSwitchSouls());
        return json;
    }

    private static volatile Boolean syncedAutoSwitch;

    public static boolean autoSwitchSouls() {
        Boolean synced = syncedAutoSwitch;
        if (EffectiveSide.get().isClient() && synced != null) return synced;
        return dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig.COMMON.AUTO_SWITCH_SOULS.get();
    }

    public static void setClientSnapshot(JsonObject json) {
        syncedAutoSwitch = json == null ? null : json.get("auto_switch_souls").getAsBoolean();
        client = json == null ? null : tables(
                GSON.fromJson(json.get("weapon"), WEAPONS),
                GSON.fromJson(json.get("tool"), TOOLS),
                GSON.fromJson(json.get("ranged_weapon"), RANGED),
                GSON.fromJson(json.get("armor"), ARMOR),
                GSON.fromJson(json.get("magic_staffs"), MAGIC),
                GSON.fromJson(json.get("soul_costs"), COSTS),
                GSON.fromJson(json.get("experience_costs"), XP_COSTS));
    }

    private static Tables current() {
        Tables synced = client;
        return EffectiveSide.get().isClient() && synced != null ? synced : server;
    }

    private static Tables tables(List<ItemWeapons> weapons, List<ItemTool> tools, List<ItemRangedWeapons> ranged,
                                 List<ItemArmor> armor, List<ItemMagicStaff> magic, List<SoulCost> costs,
                                 List<ExperienceCost> experience) {
        if (experience.stream().anyMatch(row -> row.levels() < 0)) throw new IllegalArgumentException("Negative XP cost");
        if (costs.stream().anyMatch(row -> row.souls() < 0)) throw new IllegalArgumentException("Negative soul cost");
        return new Tables(index(weapons, ItemWeapons::getLv), index(tools, ItemTool::getLv),
                index(ranged, ItemRangedWeapons::getLv), index(armor, ItemArmor::getLv),
                index(magic, ItemMagicStaff::getLv), index(costs, SoulCost::lv), index(experience, ExperienceCost::lv));
    }

    private static <T> Map<Integer, T> index(List<T> entries, ToIntFunction<T> level) {
        Map<Integer, T> result = new HashMap<>();
        for (T entry : entries) {
            int lv = level.applyAsInt(entry);
            if (lv < 1 || lv > MAX_LEVEL || result.put(lv, entry) != null) {
                throw new IllegalArgumentException("Invalid or duplicate normal upgrade level " + lv);
            }
            if (entry instanceof StrengthenLevel row && (!Double.isFinite(row.durability_bonus) || row.durability_bonus < 0)) {
                throw new IllegalArgumentException("Invalid durability bonus at +" + lv);
            }
        }
        if (result.size() != MAX_LEVEL) throw new IllegalArgumentException("Expected " + MAX_LEVEL + " upgrade levels");
        return Map.copyOf(result);
    }

    private record Tables(Map<Integer, ItemWeapons> weapons, Map<Integer, ItemTool> tools,
                          Map<Integer, ItemRangedWeapons> ranged, Map<Integer, ItemArmor> armor,
                          Map<Integer, ItemMagicStaff> magic, Map<Integer, SoulCost> costs,
                          Map<Integer, ExperienceCost> experience) {}

    private record ExperienceCost(int lv, int levels) {}

    public static int experienceCost(int targetLevel) {
        return current().experience().get(targetLevel).levels();
    }

    private record SoulCost(int lv, int souls) {}

    public static int soulCost(int targetLevel) {
        return current().costs().get(targetLevel).souls();
    }

    private static <T> List<T> defaults(String fileName, Type type) {
        return GSON.fromJson(BundledDefaults.json(DIRECTORY + "/" + fileName), type);
    }

    private static <T> List<T> loadFile(String fileName, Type type) throws IOException {
        Path file = PATH.resolve(fileName);
        BundledDefaults.install(DIRECTORY + "/" + fileName, file);
        try (Reader reader = Files.newBufferedReader(file)) {
            List<T> list = GSON.fromJson(reader, type);
            return list == null ? defaults(fileName, type) : list;
        }
    }

    public record ExtraAttribute(String attribute_id, String operation, double value) {}

    public enum Category { MELEE, RANGED, MAGIC_STAFF, TOOL, ARMOR }

    public static abstract class StrengthenLevel {
        private int lv;
        private double durability_bonus;

        public int getLv() { return lv; }
        public double durabilityBonus() { return durability_bonus; }

        private List<ExtraAttribute> extra_attributes = List.of();

        public List<ExtraAttribute> extraAttributes() {
            return extra_attributes == null ? List.of() : extra_attributes;
        }
    }

    public static StrengthenLevel level(Category type, int level) {
        Tables data = current();
        return switch (type) {
            case MELEE -> data.weapons().get(level);
            case RANGED -> data.ranged().get(level);
            case MAGIC_STAFF -> data.magic().get(level);
            case TOOL -> data.tools().get(level);
            case ARMOR -> data.armor().get(level);
        };
    }

    public static ItemWeapons getWeapon(int lv) {
        return current().weapons().get(lv);
    }

    public static ItemTool getTool(int lv) {
        return current().tools().get(lv);
    }

    public static ItemRangedWeapons getRangedWeapon(int lv) {
        return current().ranged().get(lv);
    }

    public static ItemArmor getArmor(int lv) {
        return current().armor().get(lv);
    }

    public static ItemMagicStaff getMagicStaff(int lv) {
        return current().magic().get(lv);
    }
}
