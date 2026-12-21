package dev.lhkongyu.lhweaponstrengthen.attributes;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalType;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

public enum DamageResistance {
    ELEMENTAL("attribute_damage_resistance", null, null),
    ABNORMAL("abnormal_buildup_resistance", null, null),
    MAGIC("magic_attribute_damage_resistance", SpellDamageTypes.MAGIC, ELEMENTAL),
    FLAME_MAGIC("flame_attribute_damage_resistance", SpellDamageTypes.FLAME_MAGIC, ELEMENTAL),
    LIGHTNING_MAGIC("lightning_attribute_damage_resistance", SpellDamageTypes.LIGHTNING_MAGIC, ELEMENTAL),
    DARK_MAGIC("dark_attribute_damage_resistance", SpellDamageTypes.DARK_MAGIC, ELEMENTAL),
    HOLY_MAGIC("holy_attribute_damage_resistance", SpellDamageTypes.HOLY_MAGIC, ELEMENTAL),
    SOUL_MAGIC("soul_attribute_damage_resistance", SpellDamageTypes.SOUL_MAGIC, ELEMENTAL),
    ABNORMAL_BLEED("abnormal_bleed_buildup_resistance", null, ABNORMAL),
    ABNORMAL_FROST("abnormal_frost_buildup_resistance", null, ABNORMAL),
    ABNORMAL_POISON("abnormal_poison_buildup_resistance", null, ABNORMAL),
    ABNORMAL_BURN("abnormal_burn_buildup_resistance", null, ABNORMAL),
    ABNORMAL_SAKURA_SLASH("abnormal_sakura_slash_buildup_resistance", null, ABNORMAL);

    private static final Map<ResourceKey<DamageType>, DamageResistance> BY_TYPE = new HashMap<>();

    private final String id;
    private final ResourceKey<DamageType> type;
    private final DamageResistance group;
    public final Attribute attribute;

    DamageResistance(String id, ResourceKey<DamageType> type, DamageResistance group) {
        this.id = id;
        this.type = type;
        this.group = group;
        this.attribute = new RangedAttribute("attribute.name." + LHWeaponStrengthen.MODID + "." + id,
                0, 0, Double.MAX_VALUE).setSyncable(true);
    }

    public static void register() {
        for (DamageResistance resistance : values()) {
            ForgeRegistries.ATTRIBUTES.register(resistance.id, resistance.attribute);
            if (resistance.type != null) BY_TYPE.put(resistance.type, resistance);
        }
    }

    public static float reduce(LivingEntity target, DamageSource source, float damage) {
        // 黑火焰直伤使用 FLAME_MAGIC，持续燃烧不参与抗性结算。
        DamageResistance specific = source.is(SpellDamageTypes.ABNORMAL_BURN) ? FLAME_MAGIC
                : source.typeHolder().unwrapKey().map(BY_TYPE::get).orElse(null);
        return specific == null ? damage : specific.apply(target, damage);
    }

    public static float reduceBuildup(LivingEntity target, AbnormalType type, float value) {
        return switch (type) {
            case BLEED -> ABNORMAL_BLEED.apply(target, value);
            case FROST -> ABNORMAL_FROST.apply(target, value);
            case POISON -> ABNORMAL_POISON.apply(target, value);
            case BURN -> ABNORMAL_BURN.apply(target, value);
            case SAKURA_SLASH -> ABNORMAL_SAKURA_SLASH.apply(target, value);
            case BLACK_FLAME -> value;
        };
    }

    private float apply(LivingEntity target, float value) {
        if (value <= 0) return value;
        double points = target.getAttributeValue(attribute) + target.getAttributeValue(group.attribute);
        return points > 0 ? (float) (value * Math.pow(0.5, points / 100.0)) : value;
    }
}
