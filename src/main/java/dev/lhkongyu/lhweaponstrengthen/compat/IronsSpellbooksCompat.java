package dev.lhkongyu.lhweaponstrengthen.compat;

import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalTool;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalType;
import dev.lhkongyu.lhweaponstrengthen.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.tool.NameTool;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;

public final class IronsSpellbooksCompat {
    private static final String MOD_ID = "irons_spellbooks";

    private IronsSpellbooksCompat() {}

    public static void register() {
        if (ModList.get().isLoaded(MOD_ID)) {
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDamageEvent.class,
                    IronsSpellbooksCompat::onLivingDamage);
        }
    }

    private static void onLivingDamage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        float damage = event.getAmount();
        if (target.level().isClientSide() || damage <= 0.0F || !Float.isFinite(damage)
                || !(event.getSource().getEntity() instanceof LivingEntity caster)) {
            return;
        }

        AbnormalType type = abnormalFor(damageId(event.getSource()));
        if (type == null) return;

        float buildup = buildupFor(type, damage, caster.getAttributes());
        if (buildup > 0.0F && Float.isFinite(buildup)) {
            int maxBuildup = type == AbnormalType.BURN
                    ? AbnormalTool.getBurnMaxBuildup(target.getMaxHealth())
                    : AbnormalTool.getMaxBuildup(target.getMaxHealth(), target.getArmorValue());
            AbnormalTool.setAbnormalBuildup(type, buildup, maxBuildup, target, caster);
        }
    }

    public static boolean isFireDamage(DamageSource source) {
        return ModList.get().isLoaded(MOD_ID) && abnormalFor(damageId(source)) == AbnormalType.BURN;
    }

    public static String getDamageGem(DamageSource source) {
        ResourceLocation id = damageId(source);
        if (id == null || !MOD_ID.equals(id.getNamespace())) return null;

        AbnormalType abnormal = abnormalFor(id);
        if (abnormal != null) {
            return switch (abnormal) {
                case BURN -> NameTool.FLAME;
                case FROST -> NameTool.ICE;
                case POISON -> NameTool.POISON;
                case BLEED -> NameTool.BLOOD;
                default -> null;
            };
        }
        return switch (id.getPath()) {
            case "ender_magic" -> NameTool.DARK;
            case "eldritch_magic" -> NameTool.SOUL;
            case "holy_magic" -> NameTool.HOLY;
            case "lightning_magic" -> NameTool.LIGHTNING;
            default -> null;
        };
    }

    private static ResourceLocation damageId(DamageSource source) {
        return source.typeHolder().unwrapKey().map(ResourceKey::location).orElse(null);
    }

    static float buildupFor(AbnormalType type, float damage, AttributeMap attributes) {
        var config = LHWeaponStrengthenConfig.COMMON;
        double multiplier = switch (type) {
            case BURN -> config.IRONS_FIRE_BUILDUP_MULTIPLIER.get();
            case FROST -> config.IRONS_ICE_BUILDUP_MULTIPLIER.get();
            case POISON -> config.IRONS_NATURE_BUILDUP_MULTIPLIER.get();
            case BLEED -> config.IRONS_BLOOD_BUILDUP_MULTIPLIER.get();
            default -> 0.0;
        };
        double buildup = damage * multiplier;
        if (buildup <= 0.0 || !Double.isFinite(buildup)) return 0.0F;

        Attribute specific = switch (type) {
            case BURN -> LHWeaponStrengthenAttributes.ABNORMAL_BURN_BUILDUP;
            case FROST -> LHWeaponStrengthenAttributes.ABNORMAL_FROST_BUILDUP;
            case POISON -> LHWeaponStrengthenAttributes.ABNORMAL_POISON_BUILDUP;
            case BLEED -> LHWeaponStrengthenAttributes.ABNORMAL_BLEED_BUILDUP;
            default -> throw new IllegalArgumentException("Unmapped spell school: " + type);
        };
        // 法术学派属性的基础值为零，直接将属性修饰符应用到法术的异常累积值上。
        if (attributes.getInstance(specific) instanceof AttributeInstanceAccess access) {
            buildup = access.lh_miracle_road$computeIncreasedValueForInitial(buildup);
        }
        var total = attributes.getInstance(LHWeaponStrengthenAttributes.ABNORMAL_BUILDUP);
        if (total != null) buildup *= total.getValue();
        return (float) buildup;
    }

    static AbnormalType abnormalFor(ResourceLocation damageId) {
        if (damageId == null || !MOD_ID.equals(damageId.getNamespace())) return null;
        return switch (damageId.getPath()) {
            case "fire_magic", "fire_field" -> AbnormalType.BURN;
            case "ice_magic" -> AbnormalType.FROST;
            case "nature_magic", "poison_cloud" -> AbnormalType.POISON;
            case "blood_magic" -> AbnormalType.BLEED;
            default -> null;
        };
    }
}
