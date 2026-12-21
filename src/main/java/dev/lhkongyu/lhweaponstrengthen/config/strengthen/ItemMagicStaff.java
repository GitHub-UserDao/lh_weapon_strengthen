package dev.lhkongyu.lhweaponstrengthen.config.strengthen;

public class ItemMagicStaff extends StrengthenConfig.StrengthenLevel {
    double magic_damage;
    Double ars_spell_damage;

    public static double defaultArsDamage(double magicDamage) {
        return magicDamage * 10;
    }

    public double getArsSpellDamage() {
        return ars_spell_damage == null ? defaultArsDamage(magic_damage) : ars_spell_damage;
    }

    public double getMagic_damage() {
        return magic_damage;
    }
}
