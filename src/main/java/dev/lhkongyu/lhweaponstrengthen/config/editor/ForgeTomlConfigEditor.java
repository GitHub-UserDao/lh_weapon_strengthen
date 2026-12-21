package dev.lhkongyu.lhweaponstrengthen.config.editor;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.ValueSpec;
import net.minecraftforge.fml.config.ConfigTracker;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public final class ForgeTomlConfigEditor {
    static final String COMMON_FILE = "lhweaponstrengthen-common.toml";
    static final String CLIENT_FILE = "lhweaponstrengthen-client.toml";
    static final ForgeTomlConfigEditor COMMON = new ForgeTomlConfigEditor(COMMON_FILE, LHWeaponStrengthenConfig.COMMON_SPEC);
    static final ForgeTomlConfigEditor CLIENT = new ForgeTomlConfigEditor(CLIENT_FILE, LHWeaponStrengthenConfig.CLIENT_SPEC);
    private static final Gson GSON = new Gson();
    private static final Pattern SOUL_COEFFICIENT = Pattern.compile(
            "(?m)^([ \\t]*soul_(?:non_)?player_bonus_per_soul[ \\t]*=[ \\t]*)([0-9.]+[eE][+-]?\\d+)$");

    private final String fileName;
    private final ForgeConfigSpec spec;
    private final List<Option> options;

    private ForgeTomlConfigEditor(String fileName, ForgeConfigSpec spec) {
        this.fileName = fileName;
        this.spec = spec;
        this.options = options(spec);
    }

    JsonObject snapshot(byte[] original) throws IOException {
        return snapshot(read(original));
    }

    private JsonObject snapshot(CommentedConfig data) {
        JsonObject document = new JsonObject();
        for (Option option : options) {
            Object stored = data.get(option.path());
            var spec = option.spec();
            Object value = stored != null && spec.test(stored) ? stored : spec.getDefault();
            if (spec.getDefault() instanceof Enum<?> defaultValue) {
                String name = enumName(defaultValue, value.toString());
                value = name == null ? defaultValue.name() : name;
            }
            if (!document.has(option.group())) document.add(option.group(), new JsonObject());
            document.getAsJsonObject(option.group()).add(option.key(), GSON.toJsonTree(value));
        }
        return document;
    }

    void validate(JsonObject document) {
        Set<String> expectedGroups = new HashSet<>();
        Set<List<String>> expectedPaths = new HashSet<>();
        for (Option option : options) {
            expectedGroups.add(option.group());
            expectedPaths.add(option.path());
            value(document, option);
        }
        if (!document.keySet().equals(expectedGroups)) throw new IllegalArgumentException("Unknown configuration group");
        document.entrySet().forEach(group -> {
            for (String key : group.getValue().getAsJsonObject().keySet()) {
                if (!expectedPaths.contains(List.of(group.getKey(), key))) {
                    throw new IllegalArgumentException("Unknown configuration key: " + key);
                }
            }
        });
    }

    byte[] write(byte[] original, JsonObject document) throws IOException {
        validate(document);
        CommentedConfig config = read(original);
        JsonObject previous = snapshot(config);
        if (original != null && previous.equals(document)) return original;
        if (this == COMMON) {
            validateChangedFormulas(previous.getAsJsonObject("base"), document.getAsJsonObject("base"));
        }

        for (Option option : options) {
            config.set(option.path(), value(document, option));
            if (config.getComment(option.path()) == null && option.spec().getComment() != null) {
                config.setComment(option.path(), option.spec().getComment());
            }
        }
        return encode(config);
    }

    private byte[] encode(CommentedConfig config) {
        StringWriter writer = new StringWriter();
        new TomlWriter().write(config, writer);
        String toml = writer.toString();
        if (this == COMMON) {
            toml = SOUL_COEFFICIENT.matcher(toml).replaceAll(match -> {
                BigDecimal value = new BigDecimal(match.group(2)).stripTrailingZeros();
                // 即使系数为整数，也要按 TOML 浮点数写入，保证 Forge 将其读取为双精度数。
                if (value.scale() <= 0) value = value.setScale(1);
                return match.group(1) + value.toPlainString();
            });
        }
        return toml.getBytes(StandardCharsets.UTF_8);
    }

    // Forge 修正配置时会删除未知键，必须在加载前迁移旧版基础配置项。
    public static void migrateLootSettings(Path directory) {
        Path file = directory.resolve(COMMON_FILE);
        if (!Files.isRegularFile(file)) return;
        try {
            CommentedConfig data = COMMON.read(Files.readAllBytes(file));
            boolean changed = false;
            for (Option option : COMMON.options) {
                if (!option.group().equals("loot_equipment")) continue;
                List<String> old = List.of("base", option.key());
                if (!data.contains(old)) continue;
                Object value = data.remove(old);
                data.removeComment(old);
                if (!data.contains(option.path())) {
                    data.set(option.path(), value);
                    data.setComment(option.path(), option.spec().getComment());
                }
                changed = true;
            }
            if (!changed) return;
            Path temp = Files.createTempFile(directory, COMMON_FILE, ".tmp");
            try {
                Files.write(temp, COMMON.encode(data));
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException | RuntimeException failure) {
            dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen.LOGGER.warn("Could not migrate loot settings in {}", file, failure);
        }
    }

    private static void validateChangedFormulas(JsonObject previous, JsonObject edited) {
        for (String key : List.of("empirical_calculation_formula", "experience_acquisition_formula")) {
            if (!previous.has(key) || previous.get(key).equals(edited.get(key))) continue;
            String formula = edited.get(key).getAsString();
            try {
                if (key.equals("empirical_calculation_formula")) LHWeaponStrengthenTool.evaluateFormula(formula, 10);
                else LHWeaponStrengthenTool.evaluateFormula(formula, 15, 20, 4, 2, 1, 1);
            } catch (RuntimeException | StackOverflowError invalid) {
                throw new IllegalArgumentException("Invalid formula: " + key, invalid);
            }
        }
    }

    void reload() throws IOException {
        var registered = ConfigTracker.INSTANCE.fileMap().get(fileName);
        if (registered == null || !(registered.getConfigData() instanceof CommentedFileConfig live)) {
            throw new IOException("Forge has not loaded " + fileName);
        }
        // NightConfig 只监听文件修改事件，原子替换文件时可能收不到通知。
        live.load();
        spec.afterReload();
    }

    private static Object value(JsonObject document, Option option) {
        JsonElement group = document.get(option.group());
        JsonElement element = group instanceof JsonObject object ? object.get(option.key()) : null;
        Object parsed = null;
        Object defaultValue = option.spec().getDefault();
        try {
            if (element != null && element.isJsonPrimitive()) {
                var primitive = element.getAsJsonPrimitive();
                if (defaultValue instanceof Boolean && primitive.isBoolean()) parsed = primitive.getAsBoolean();
                if (defaultValue instanceof Integer && primitive.isNumber()) parsed = primitive.getAsBigDecimal().intValueExact();
                if (defaultValue instanceof Double && primitive.isNumber()) {
                    double number = primitive.getAsDouble();
                    if (Double.isFinite(number)) parsed = number;
                }
                if (defaultValue instanceof String && primitive.isString()) parsed = primitive.getAsString();
                if (defaultValue instanceof Enum<?> choice && primitive.isString()) {
                    parsed = enumName(choice, primitive.getAsString());
                }
            } else if (defaultValue instanceof List<?> && element != null && element.isJsonArray()) {
                List<String> list = new ArrayList<>();
                for (JsonElement entry : element.getAsJsonArray()) {
                    if (!entry.isJsonPrimitive() || !entry.getAsJsonPrimitive().isString()) throw invalid(option);
                    list.add(entry.getAsString());
                }
                parsed = list;
            }
        } catch (ArithmeticException | NumberFormatException failure) {
            throw invalid(option);
        }
        if (parsed == null || !option.spec().test(parsed)) throw invalid(option);
        return parsed;
    }

    private static String enumName(Enum<?> defaultValue, String stored) {
        for (Enum<?> choice : defaultValue.getDeclaringClass().getEnumConstants()) {
            if (choice.name().equalsIgnoreCase(stored)) return choice.name();
        }
        return null;
    }

    private static IllegalArgumentException invalid(Option option) {
        var range = option.spec().getRange();
        String details = range == null ? "" : " (" + range + ")";
        return new IllegalArgumentException("Invalid value for " + option.group() + "." + option.key() + details);
    }

    private CommentedConfig read(byte[] original) throws IOException {
        try {
            String text = original == null ? "" : StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(original)).toString();
            return new TomlParser().parse(new StringReader(text));
        } catch (com.electronwill.nightconfig.core.io.ParsingException failure) {
            throw new IOException("Invalid TOML in " + fileName, failure);
        }
    }

    private static List<Option> options(ForgeConfigSpec spec) {
        List<Option> result = new ArrayList<>();
        spec.getSpec().entrySet().forEach(group -> {
            UnmodifiableConfig fields = group.getValue();
            fields.entrySet().forEach(field ->
                    result.add(new Option(group.getKey(), field.getKey(), field.getValue())));
        });
        return List.copyOf(result);
    }

    private record Option(String group, String key, ValueSpec spec) {
        List<String> path() {
            return List.of(group, key);
        }
    }
}
