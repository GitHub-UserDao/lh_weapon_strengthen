package dev.lhkongyu.lhweaponstrengthen.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import net.minecraftforge.fml.ModList;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class BundledDefaults {
    private BundledDefaults() {}

    public static boolean exists(String name) {
        return BundledDefaults.class.getResource("/defaults/" + LHWeaponStrengthen.MODID + "/" + name) != null;
    }

    public static InputStream open(String name) throws IOException {
        String path = "/defaults/" + LHWeaponStrengthen.MODID + "/" + name;
        InputStream input = BundledDefaults.class.getResourceAsStream(path);
        if (input == null) throw new IOException("Missing default config " + path);
        return input;
    }

    public static JsonElement json(String name) {
        try (var reader = new InputStreamReader(open(name), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void install(String name, Path target) throws IOException {
        if (!Files.notExists(target)) return;
        Files.createDirectories(target.getParent());
        try (var input = open(name)) {
            Files.copy(input, target);
        }
    }

    public static Path directory(String name) {
        return ModList.get().getModFileById(LHWeaponStrengthen.MODID).getFile()
                .findResource("defaults", LHWeaponStrengthen.MODID, name);
    }
}
