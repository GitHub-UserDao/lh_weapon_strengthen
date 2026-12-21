package dev.lhkongyu.lhweaponstrengthen.config.editor;

import com.google.gson.JsonObject;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;

public final class ClientConfigEditor {
    private static final ConfigSection SECTION = ConfigSection.CLIENT;
    private static final ConfigEditorStorage STORAGE = new ConfigEditorStorage(FMLPaths.CONFIGDIR.get());

    private ClientConfigEditor() {}

    public static Snapshot read() throws IOException {
        return snapshot(STORAGE.read(SECTION));
    }

    public static Snapshot save(String revision, JsonObject document) throws IOException {
        return snapshot(STORAGE.save(SECTION, revision, document, ForgeTomlConfigEditor.CLIENT::reload));
    }

    public static Snapshot resetDefaults(String revision) throws IOException {
        return save(revision, STORAGE.defaults(SECTION));
    }

    public static Snapshot restore(String revision) throws IOException {
        return snapshot(STORAGE.restore(SECTION, revision, ForgeTomlConfigEditor.CLIENT::reload));
    }

    private static Snapshot snapshot(ConfigEditorStorage.Snapshot snapshot) throws IOException {
        return new Snapshot(snapshot.revision(), snapshot.document(), STORAGE.canRestore(SECTION));
    }

    public record Snapshot(String revision, JsonObject document, boolean canRestore) {}
}
