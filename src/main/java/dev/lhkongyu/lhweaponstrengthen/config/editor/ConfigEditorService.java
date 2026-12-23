package dev.lhkongyu.lhweaponstrengthen.config.editor;

import dev.lhkongyu.lhweaponstrengthen.api.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.common.collect.Multimap;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.client.screen.weaponPodium.WeaponPodiumMenu;
import dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.config.strengthen.WeaponTypeConfig;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ConfigEditorService {
    private static final ConfigEditorStorage STORAGE =
            new ConfigEditorStorage(FMLPaths.CONFIGDIR.get().resolve(LHWeaponStrengthen.MODID));

    private static final ConfigEditorStorage COMMON_STORAGE = new ConfigEditorStorage(FMLPaths.CONFIGDIR.get());

    private ConfigEditorService() {}

    private static ConfigEditorStorage storage(ConfigSection section) {
        return section == ConfigSection.COMMON ? COMMON_STORAGE : STORAGE;
    }

    public static int open(ServerPlayer player) {
        if (!player.hasPermissions(2)) return 0;
        read(player, ConfigSection.STRENGTHEN, true);
        return 1;
    }

    static void read(ServerPlayer player, ConfigSection section, boolean open) {
        if (!section.enabled() || section == ConfigSection.CLIENT || !player.hasPermissions(2)) return;
        try {
            ConfigEditorPackets.respond(player, section, storage(section).read(section), "", open);
        } catch (IOException | RuntimeException failure) {
            fail(player, section, failure, open);
        }
    }

    static void save(ServerPlayer player, ConfigSection section, String revision, String json) {
        edit(player, section, revision, json, null);
    }

    static void restore(ServerPlayer player, ConfigSection section, String revision) {
        edit(player, section, revision, null, null);
    }

    static void resetDefaults(ServerPlayer player, ConfigSection section, String revision, String occupationId) {
        edit(player, section, revision, null, occupationId);
    }

    private static void edit(ServerPlayer player, ConfigSection section, String revision, String json, String defaultsTarget) {
        boolean reset = defaultsTarget != null;
        if (!section.enabled() || section == ConfigSection.CLIENT || !player.hasPermissions(2)) return;
        try {
            var current = storage(section).read(section);
            if (!revision.equals(current.revision())) {
                ConfigEditorPackets.respond(player, section, current,
                        "配置已被修改，请重新加载并对照差异 / Configuration changed. Reload to compare.", false);
                return;
            }
            boolean restore = json == null && !reset;
            JsonObject next;
            if (reset) {
                next = storage(section).defaults(section);
            } else {
                next = restore ? storage(section).previous(section).document()
                        : JsonParser.parseString(json).getAsJsonObject();
            }
            // 服务端模板可能引用可选模组的物品和属性。
            ConfigEditorValidation.validate(section, reset ? next : current.document(), next, validationRules());
            MinecraftServer server = player.getServer();
            var oldModifiers = capturesEquipment(section) ? equipmentModifiers(server) : Map.<ServerPlayer, Map<ModifierKey, AttributeModifier>>of();
            var updated = restore ? storage(section).restore(section, revision, () -> reloadConfig(section))
                    : storage(section).save(section, revision, next, () -> reloadConfig(section));
            if (section != ConfigSection.COMMON || !current.document().get("base").equals(next.get("base"))) {
                publish(section, server, oldModifiers);
            }
            ConfigEditorPackets.respond(player, section, updated, "", false);
            LHWeaponStrengthen.LOGGER.info("{} {} {} configuration", player.getGameProfile().getName(),
                    reset ? "reset to defaults" : restore ? "restored" : "edited", section);
        } catch (IOException | RuntimeException failure) {
            fail(player, section, failure, false);
        }
    }

    private static void fail(ServerPlayer player, ConfigSection section, Exception failure, boolean open) {
        if (failure instanceof IOException && !(failure instanceof ConfigEditorStorage.ConflictException)) {
            LHWeaponStrengthen.LOGGER.warn("Could not update " + section + " configuration", failure);
        }
        ConfigEditorStorage.Snapshot latest = null;
        try {
            latest = storage(section).read(section);
        } catch (IOException | RuntimeException ignored) {
            // 无法读取的配置不能作为快照发回客户端。
        }
        String reason = failure.getMessage();
        ConfigEditorPackets.respond(player, section, latest,
                "操作失败 / Configuration error: " + (reason == null ? failure.getClass().getSimpleName() : reason), open);
    }

    private static ConfigEditorValidation.Rules validationRules() {
        return new ConfigEditorValidation.Rules(id -> {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key != null && ForgeRegistries.ITEMS.containsKey(key) && !"minecraft:air".equals(key.toString());
        }, id -> LHWeaponStrengthenTool.stringConversionAttribute(id) != null,
                Set.of(), snbt -> {
            try {
                if (!snbt.isBlank()) TagParser.parseTag(snbt);
                return true;
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException invalid) {
                return false;
            }
        });
    }

    private static boolean capturesEquipment(ConfigSection section) {
        return section == ConfigSection.STRENGTHEN || section == ConfigSection.WEAPON_TYPES;
    }

    private static Map<ServerPlayer, Map<ModifierKey, AttributeModifier>> equipmentModifiers(MinecraftServer server) {
        Map<ServerPlayer, Map<ModifierKey, AttributeModifier>> result = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) result.put(player, equipmentModifiers(player));
        return result;
    }

    private static Map<ModifierKey, AttributeModifier> equipmentModifiers(ServerPlayer player) {
        Map<ModifierKey, AttributeModifier> result = new HashMap<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            var stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            Multimap<Attribute, AttributeModifier> modifiers = stack.getAttributeModifiers(slot);
            modifiers.forEach((attribute, modifier) -> result.put(new ModifierKey(attribute, modifier.getId()), modifier));
        }
        return result;
    }

    private static void refreshEquipment(ServerPlayer player, Map<ModifierKey, AttributeModifier> previous) {
        var current = equipmentModifiers(player);
        previous.forEach((key, old) -> {
            if (sameModifier(old, current.get(key))) return;
            var attribute = player.getAttribute(key.attribute());
            if (attribute != null) attribute.removeModifier(key.id());
        });
        current.forEach((key, newModifier) -> {
            if (sameModifier(newModifier, previous.get(key))) return;
            var attribute = player.getAttribute(key.attribute());
            if (attribute != null && !attribute.hasModifier(newModifier)) attribute.addTransientModifier(newModifier);
        });
    }

    private static boolean sameModifier(AttributeModifier one, AttributeModifier other) {
        return other != null && one.getAmount() == other.getAmount() && one.getOperation() == other.getOperation();
    }

    private static void reloadConfig(ConfigSection section) throws IOException {
        switch (section) {
            case STRENGTHEN -> StrengthenConfig.reloadFromEditor();
            case WEAPON_TYPES -> WeaponTypeConfig.reloadFromEditor();
            case COMMON -> ForgeTomlConfigEditor.COMMON.reload();
            case CLIENT -> throw new IllegalArgumentException("Client configuration is local only");
        }
    }

    private static void publish(ConfigSection section, MinecraftServer server,
                                Map<ServerPlayer, Map<ModifierKey, AttributeModifier>> previousModifiers) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            try {
                refreshPlayer(section, player, previousModifiers.getOrDefault(player, Map.of()));
            } catch (RuntimeException failure) {
                LHWeaponStrengthen.LOGGER.error("Saved {} configuration but could not refresh {}", section,
                        player.getGameProfile().getName(), failure);
            }
        }
    }

    private static void refreshPlayer(ConfigSection section, ServerPlayer player,
                                      Map<ModifierKey, AttributeModifier> previousModifiers) {
        if (capturesEquipment(section)) refreshEquipment(player, previousModifiers);
        CoreSync.synchronization(player);
        if ((capturesEquipment(section) || section == ConfigSection.COMMON) && player.containerMenu instanceof WeaponPodiumMenu podium) {
            podium.createResult();
            podium.broadcastChanges();
        }
    }

    private record ModifierKey(Attribute attribute, UUID id) {}
}
