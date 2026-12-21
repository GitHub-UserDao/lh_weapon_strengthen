package dev.lhkongyu.lhweaponstrengthen.abnormal;

import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.AbnormalProvider;
import dev.lhkongyu.lhweaponstrengthen.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import dev.lhkongyu.lhweaponstrengthen.registry.ParticleRegistry;
import dev.lhkongyu.lhweaponstrengthen.tool.GemTool;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import dev.lhkongyu.lhweaponstrengthen.tool.NameTool;
import dev.lhkongyu.lhweaponstrengthen.tool.SyncTool;
import dev.lhkongyu.lhweaponstrengthen.tool.particle.ParticleTool;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbnormalTool {
    private static final float INFUSED_MOB_BASE_BUILDUP = 32.0F;
    private static final float INFUSED_MOB_BUILDUP_MULTIPLIER = 1.5F;

    public static final double DEFAULT_BLEED_BASE_DAMAGE = 4.0;
    public static final double DEFAULT_BLEED_MAX_HEALTH_FACTOR = 0.044;
    public static final double DEFAULT_BLEED_CURRENT_HEALTH_FACTOR = 0.1;
    public static final double DEFAULT_BLEED_CURRENT_HEALTH_DAMAGE_CAP = 10.0;

    public static final double DEFAULT_FROST_BASE_DAMAGE = 10.0;
    public static final double DEFAULT_FROST_MAX_HEALTH_FACTOR = 0.07;

    public static final double DEFAULT_BURN_DAMAGE_PER_PULSE = 1.0;

    public static final double DEFAULT_POISON_BASE_DAMAGE_PER_PULSE = 1.0;
    public static final double DEFAULT_POISON_MAX_HEALTH_FACTOR = 0.005;

    public static final double DEFAULT_SAKURA_SLASH_BASE_DAMAGE_PER_PULSE = 0.5;
    public static final double DEFAULT_SAKURA_SLASH_ATTACK_DAMAGE_FACTOR = 0.06;

    public static final double DEFAULT_BLACK_FLAME_BASE_DAMAGE_PER_PULSE = 0.15;
    public static final double DEFAULT_BLACK_FLAME_MAX_HEALTH_FACTOR = 0.0015;

    private static final int HEALTH_PER_STAGE = 20;
    private static final ThreadLocal<NonImpactHit> NON_IMPACT_HIT = new ThreadLocal<>();

    private record NonImpactHit(LivingEntity target, DamageSource source) {}

    public static float bleedDamage(float maxHealth, float currentHealth) {
        var config = LHWeaponStrengthenConfig.COMMON;
        return config.BLEED_BASE_DAMAGE.get().floatValue()
                + maxHealth * config.BLEED_MAX_HEALTH_FACTOR.get().floatValue()
                + Math.min(currentHealth * config.BLEED_CURRENT_HEALTH_FACTOR.get().floatValue(),
                config.BLEED_CURRENT_HEALTH_DAMAGE_CAP.get().floatValue());
    }

    public static float frostDamage(float maxHealth) {
        var config = LHWeaponStrengthenConfig.COMMON;
        return config.FROST_BASE_DAMAGE.get().floatValue()
                + maxHealth * config.FROST_MAX_HEALTH_FACTOR.get().floatValue();
    }

    public static float burnDamagePerPulse(double flameDamage) {
        return (float) (LHWeaponStrengthenConfig.COMMON.BURN_DAMAGE_PER_PULSE.get() + flameDamage * 0.1);
    }

    public static float poisonDamagePerPulse(float maxHealth) {
        var config = LHWeaponStrengthenConfig.COMMON;
        return config.POISON_BASE_DAMAGE_PER_PULSE.get().floatValue()
                + maxHealth * config.POISON_MAX_HEALTH_FACTOR.get().floatValue();
    }

    static float sakuraSlashDamagePerPulse(double attackDamage) {
        var config = LHWeaponStrengthenConfig.COMMON;
        return (float) (config.SAKURA_SLASH_BASE_DAMAGE_PER_PULSE.get()
                + attackDamage * config.SAKURA_SLASH_ATTACK_DAMAGE_FACTOR.get());
    }

    static float blackFlameDamagePerPulse(float maxHealth) {
        var config = LHWeaponStrengthenConfig.COMMON;
        return config.BLACK_FLAME_BASE_DAMAGE_PER_PULSE.get().floatValue()
                + maxHealth * config.BLACK_FLAME_MAX_HEALTH_FACTOR.get().floatValue();
    }

    public static int getMaxBuildup(float hp, float armor) {
        if (hp <= 20) return applyArmor(80, armor);

        int buildup = 80;
        if (hp > 30) buildup += 40;
        if (hp > 50) buildup += 35;

        int stages = Math.max(0, (int) ((hp - 60) / HEALTH_PER_STAGE));
        for (int i = 0; i < stages; i++) {
            buildup += Math.max(3, (HEALTH_PER_STAGE + 15) - ((i + 1) * 2));
        }
        return applyArmor(buildup, armor);
    }

    public static int getBurnMaxBuildup(float hp) {
        if (hp <= 20) return 14;

        int buildup = 14;
        int stages = Math.max(0, (int) ((hp - 20) / HEALTH_PER_STAGE));
        for (int i = 0; i < stages; i++) {
            buildup += Math.max(2, (HEALTH_PER_STAGE - 6) - ((i + 1) * 2));
        }
        return buildup;
    }

    private static int applyArmor(int buildup, float armor) {
        return Math.round(buildup * (1F + armor * 0.015F));
    }

    public static float abnormalBuildupRaise(float damage, LivingEntity source) {
        if (source instanceof Player player) {
            AttributeInstance abnormalAttributeInstance = player.getAttribute(LHWeaponStrengthenAttributes.ABNORMAL_BUILDUP);
            if (abnormalAttributeInstance != null) {
                damage = (float) (damage * abnormalAttributeInstance.getValue());
            }
        } else if (damage > 0 && source instanceof Mob mob && !GemTool.getInfusion(mob.getMainHandItem()).isEmpty()) {
            damage = INFUSED_MOB_BASE_BUILDUP * INFUSED_MOB_BUILDUP_MULTIPLIER;
        }

        return damage;
    }

    public static void setAbnormalBuildup(AbnormalType abnormalType, float abnormalValue, int maxBuildup, LivingEntity target, LivingEntity source) {
        target.getCapability(AbnormalProvider.CAPABILITY).ifPresent(cap -> {
            boolean triggered = cap.addBuildUp(source, target, abnormalType, abnormalValue, maxBuildup);
            SyncTool.abnormalSync(target, triggered ? abnormalType : null);
        });
    }

    public static void applyBlackFlame(LivingEntity target, LivingEntity source) {
        target.getCapability(AbnormalProvider.CAPABILITY).ifPresent(cap -> {
            boolean started = cap.applyBlackFlame(source, target);
            SyncTool.abnormalSync(target, started ? AbnormalType.BLACK_FLAME : null);
        });
    }

    public static boolean hurtWithoutImpact(LivingEntity target, DamageSource source, float damage) {
        NonImpactHit previous = NON_IMPACT_HIT.get();
        float health = target.getHealth();
        float absorption = target.getAbsorptionAmount();
        int hurtTime = target.hurtTime;
        int hurtDuration = target.hurtDuration;
        NON_IMPACT_HIT.set(new NonImpactHit(target, source));
        boolean accepted;
        try {
            accepted = LHWeaponStrengthenTool.hurtPreservingCooldown(target, source, damage);
        } finally {
            target.hurtTime = hurtTime;
            target.hurtDuration = hurtDuration;
            if (previous == null) NON_IMPACT_HIT.remove();
            else NON_IMPACT_HIT.set(previous);
        }

        if (accepted && (target.getHealth() < health || target.getAbsorptionAmount() < absorption)) {
            target.level().broadcastDamageEvent(target, source);
        }
        return accepted;
    }

    public static boolean isApplyingNonImpactDamage(LivingEntity target) {
        NonImpactHit hit = NON_IMPACT_HIT.get();
        return hit != null && hit.target() == target;
    }

    public static boolean isApplyingNonImpactDamage(Entity target, DamageSource source) {
        NonImpactHit hit = NON_IMPACT_HIT.get();
        return hit != null && hit.target() == target && hit.source() == source;
    }

    public static void attackAbnormalBuildup(LivingEntity target, LivingEntity source, DustInfusion.Coating dust) {
        float bleed = (float) DustInfusion.attackAttribute(source, LHWeaponStrengthenAttributes.ABNORMAL_BLEED_BUILDUP, dust);
        float frost = (float) DustInfusion.attackAttribute(source, LHWeaponStrengthenAttributes.ABNORMAL_FROST_BUILDUP, dust);
        float poison = (float) DustInfusion.attackAttribute(source, LHWeaponStrengthenAttributes.ABNORMAL_POISON_BUILDUP, dust);
        float sakura = (float) DustInfusion.attackAttribute(source, LHWeaponStrengthenAttributes.ABNORMAL_SAKURA_SLASH_BUILDUP, dust);

        applyAttackBuildup(AbnormalType.BLEED, bleed, target, source);
        applyAttackBuildup(AbnormalType.FROST, frost, target, source);
        applyAttackBuildup(AbnormalType.POISON, poison, target, source);
        applyAttackBuildup(AbnormalType.SAKURA_SLASH, sakura, target, source);
    }

    private static void applyAttackBuildup(AbnormalType type, float amount, LivingEntity target, LivingEntity source) {
        if (!(amount > 0) || (type == AbnormalType.SAKURA_SLASH && (!Float.isFinite(amount) || !target.isAlive()))) {
            return;
        }

        if (type == AbnormalType.SAKURA_SLASH && target.level() instanceof ServerLevel level) {
            ParticleTool.spawnSakuraPetals(level, target);
        }
        float buildup = abnormalBuildupRaise(amount, source);
        int maximum = getMaxBuildup(target.getMaxHealth(), target.getArmorValue());
        setAbnormalBuildup(type, buildup, maximum, target, source);
    }

    public static void attackAbnormalBurnBuildup(LivingEntity target, LivingEntity source, float amount) {
        if (!(amount > 0)) return;

        if (source instanceof Player player) {
            AttributeInstance burn = player.getAttribute(LHWeaponStrengthenAttributes.ABNORMAL_BURN_BUILDUP);
            if (burn != null) {
                float multiplier = (float) ((AttributeInstanceAccess) burn).lh_miracle_road$computeIncreasedValueForInitial(1);
                amount *= multiplier;
            }
        }

        float buildup = abnormalBuildupRaise(amount, source);
        int maximum = getBurnMaxBuildup(target.getMaxHealth());
        setAbnormalBuildup(AbnormalType.BURN, buildup, maximum, target, source);
    }

    public static boolean isAbnormalDamageTypes(DamageSource damageSource) {
        return damageSource.is(SpellDamageTypes.ABNORMAL_BLEED)
                || damageSource.is(SpellDamageTypes.ABNORMAL_FROST)
                || damageSource.is(SpellDamageTypes.ABNORMAL_POISON)
                || isTimedDamage(damageSource);
    }

    public static boolean isTimedDamage(DamageSource source) {
        return source.is(SpellDamageTypes.ABNORMAL_BURN) || source.is(SpellDamageTypes.ABNORMAL_BLACK_FLAME)
                || source.is(SpellDamageTypes.ABNORMAL_SAKURA_SLASH);
    }

    public static double damageMultiplier(Player player, DamageSource source) {
        if (!isAbnormalDamageTypes(source)) return 1.0;

        Attribute specific = null;
        if (source.is(SpellDamageTypes.ABNORMAL_BLEED)) specific = LHWeaponStrengthenAttributes.ABNORMAL_BLEED_DAMAGE;
        else if (source.is(SpellDamageTypes.ABNORMAL_FROST)) specific = LHWeaponStrengthenAttributes.ABNORMAL_FROST_DAMAGE;
        else if (source.is(SpellDamageTypes.ABNORMAL_POISON)) specific = LHWeaponStrengthenAttributes.ABNORMAL_POISON_DAMAGE;
        else if (source.is(SpellDamageTypes.ABNORMAL_BURN)) specific = LHWeaponStrengthenAttributes.ABNORMAL_BURN_DAMAGE;

        double general = player.getAttributeValue(LHWeaponStrengthenAttributes.ABNORMAL_DAMAGE);
        return specific == null ? general : general * player.getAttributeValue(specific);
    }

    public static void abnormalAddParticle(LivingEntity target, float damage, String abnormal) {
        float width = target.getBbWidth();
        float height = target.getBbHeight();
        Vec3 position = target.position().add(0.0F, height / 2.0F, 0.0F);
        int particleCount = (int) Math.max(10.0F * width * height + Math.min(damage, 30), 12);

        switch (abnormal) {
            case NameTool.BLOOD -> spawnParticles(target.level(), (SimpleParticleType) ParticleRegistry.BLEED.get(),
                    position, particleCount, width / 3.0F, height / 8.0F, 0.1);
            case NameTool.ICE -> {
                spawnParticles(target.level(), ParticleRegistry.FROST.get(),
                        position, particleCount, width / 5.0F, height / 5.0F, 0.075);
                spawnParticles(target.level(), (SimpleParticleType) ParticleRegistry.SNOW_FLAKE.get(),
                        position, particleCount / 2, width / 5.0F, height / 5.0F, 0.035);
            }
        }
    }

    public static void abnormalSustainParticle(LivingEntity target, int particleCount, String abnormal) {
        float width = target.getBbWidth();
        float height = target.getBbHeight();
        Vec3 position = target.position().add(0.0F, height / 2.0F, 0.0F);
        int count = (int) Math.min(Math.max(particleCount * width * height, particleCount), 30);

        switch (abnormal) {
            case NameTool.ICE -> {
                int snow = count / 5 + (target.getRandom().nextInt(5) < count % 5 ? 1 : 0);
                spawnParticles(target.level(), ParticleRegistry.FROST.get(),
                        position, count - snow, width / 5.0F, height / 5.0F, 0.035);
                if (snow > 0) spawnParticles(target.level(), (SimpleParticleType) ParticleRegistry.SNOW_FLAKE.get(),
                        position, snow, width / 5.0F, height / 5.0F, 0.035);
            }
            case NameTool.POISON -> spawnParticles(target.level(), (SimpleParticleType) ParticleRegistry.POISON.get(),
                    position, count, width / 5.0F, height / 5.0F, 0.03);
            case NameTool.FLAME -> spawnParticles(target.level(), (SimpleParticleType) ParticleRegistry.FIRE_PARTICLE.get(),
                    position, count, width / 4.0F, height / 5.0F, 0.05);
            case NameTool.BLACK_FLAME -> spawnParticles(target.level(), ParticleRegistry.BLOCK_FIRE.get(),
                    position, count, width / 4.0F, height / 5.0F, 0.05);
        }
    }

    private static void spawnParticles(Level level, ParticleOptions particle, Vec3 position, int count,
                                       float horizontalSpread, float verticalSpread, double speed) {
        ParticleTool.spawnServerParticles(level, particle, true, position.x, position.y, position.z,
                count, horizontalSpread, verticalSpread, horizontalSpread, speed);
    }
}
