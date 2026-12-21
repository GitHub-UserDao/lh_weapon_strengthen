package dev.lhkongyu.lhweaponstrengthen.data;

import dev.lhkongyu.lhweaponstrengthen.config.strengthen.WeaponTypeConfig.WeaponTypes;

public class ClientData {

    private static volatile EquipmentRules equipmentRules;
    private static volatile WeaponTypes weaponTypes;
    public static void resetEquipment(EquipmentRules rules) { equipmentRules = rules; }
    public static boolean hasEquipmentSnapshot() {
        return equipmentRules != null;
    }

    public static EquipmentRules getEquipmentRules() {
        return equipmentRules;
    }

    public static WeaponTypes getWeaponTypes() {
        return weaponTypes;
    }

    public static void setWeaponTypes(WeaponTypes types) {
        weaponTypes = types;
    }

    public record EquipmentRules(boolean weightEnabled, boolean offhandWeightEnabled, boolean attributePenaltiesEnabled,
                                 boolean bladeTrailParticlesEnabled, boolean weaponCoatingParticlesEnabled) {}
}
