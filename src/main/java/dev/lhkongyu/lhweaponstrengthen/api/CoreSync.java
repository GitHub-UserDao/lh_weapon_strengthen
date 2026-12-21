package dev.lhkongyu.lhweaponstrengthen.api;

import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.config.editor.*;
import dev.lhkongyu.lhweaponstrengthen.config.strengthen.*;
import dev.lhkongyu.lhweaponstrengthen.packet.*;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;

public final class CoreSync {
    public static void synchronization(ServerPlayer player) {
        PlayerChannel.sendToClient(new WeaponTypesMessage(WeaponTypeConfig.forSide(false)), player);
        ConfigEditorPackets.syncGameplay(player, ConfigSection.STRENGTHEN, StrengthenConfig.snapshot());
        var settings = new JsonObject();
        settings.addProperty("trail", LHWeaponStrengthenConfig.COMMON.ENABLE_BLADE_TRAIL_PARTICLES.get());
        settings.addProperty("coating", LHWeaponStrengthenConfig.COMMON.ENABLE_WEAPON_COATING_PARTICLES.get());
        ConfigEditorPackets.syncGameplay(player, ConfigSection.COMMON, settings);
    }
}
