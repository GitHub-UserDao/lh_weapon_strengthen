package dev.lhkongyu.lhweaponstrengthen.config.editor;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum ConfigSection {
    OCCUPATION,
    STRENGTHEN,
    WEAPON_TYPES,
    EQUIPMENT,
    TROPHY,
    COMMON,
    SHOW_GUI_ATTRIBUTE,
    SOUL,
    CURIO,
    CLIENT;

    public boolean enabled() {
        return this == COMMON || this == CLIENT || this == STRENGTHEN || this == WEAPON_TYPES;
    }

    public Component label() {
        return Component.translatable("lhweaponstrengthen.config_editor.section." + name().toLowerCase(Locale.ROOT));
    }
}
