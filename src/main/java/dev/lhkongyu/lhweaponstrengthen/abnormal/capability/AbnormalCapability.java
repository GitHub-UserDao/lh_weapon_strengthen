package dev.lhkongyu.lhweaponstrengthen.abnormal.capability;

import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalData;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalTool;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalType;
import dev.lhkongyu.lhweaponstrengthen.attributes.DamageResistance;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import dev.lhkongyu.lhweaponstrengthen.tool.NameTool;
import dev.lhkongyu.lhweaponstrengthen.tool.SyncTool;
import dev.lhkongyu.lhweaponstrengthen.tool.particle.ParticleTool;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.EnumMap;

public class AbnormalCapability implements IAbnormalCapability {

    private final EnumMap<AbnormalType, AbnormalData> map =
            new EnumMap<>(AbnormalType.class);

    private static final int FROST_TIME = 12;

    private static final int POISON_TIME = 25;

    private static final int DISSIPATE_TIME = 10;

    private static final float TICK_COUNT = 0.05f;

    public AbnormalCapability() {

        for (AbnormalType type : AbnormalType.values()) {
            map.put(type, new AbnormalData(type));
        }
    }

    @Override
    public AbnormalData get(AbnormalType type) {
        return map.get(type);
    }

    @Override
    public boolean addBuildUp(LivingEntity source,LivingEntity target, AbnormalType type, float value,int maxBuildup) {
        if (type == AbnormalType.BLACK_FLAME) return false;
        AbnormalData data = get(type);
        data.maxBuildup = maxBuildup;

        // 激活期间不再累计
        if (data.active)
            return false;

        long gameTime = target.level().getGameTime();
        float resisted = DamageResistance.reduceBuildup(target, type, value);
        data.buildup += data.applyFatigue(resisted, gameTime);

        data.lastAttacker = source.getUUID();
        data.lastAttackTime = System.currentTimeMillis();

        if (data.buildup >= data.maxBuildup) {
            data.buildup = data.maxBuildup;
            data.onBuildupTriggered(gameTime);
            trigger(type, source, target, data);
            return true;
        }
        return false;
    }

    @Override
    public boolean applyBlackFlame(LivingEntity source, LivingEntity target) {
        AbnormalData data = get(AbnormalType.BLACK_FLAME);
        long now = target.level().getGameTime();
        if (data.refreshTimedDamage(now)) return false;
        data.lastAttacker = source.getUUID();
        data.startTimedDamage(now);
        return true;
    }

    private void trigger(AbnormalType type, LivingEntity source,LivingEntity target, AbnormalData data) {
        data.active = true;

        switch (type) {
            case BLEED -> {
                float damage = AbnormalTool.bleedDamage(target.getMaxHealth(), target.getHealth());

                LHWeaponStrengthenTool.magicHurt(source,target,SpellDamageTypes.ABNORMAL_BLEED,damage);

                AbnormalTool.abnormalAddParticle(target,damage, NameTool.BLOOD);
                data.buildup = 0;
                data.active = false;
            }
            case FROST -> {
                float damage = AbnormalTool.frostDamage(target.getMaxHealth());
                LHWeaponStrengthenTool.magicHurt(source,target,SpellDamageTypes.ABNORMAL_FROST,damage);

                AbnormalTool.abnormalAddParticle(target,damage, NameTool.ICE);
            }
            case BURN, SAKURA_SLASH -> {
                data.lastAttackDamage = pulsePower(type, source);
                data.startTimedDamage(target.level().getGameTime());
            }
        }
    }

    @Override
    public void tick(LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive()) return;
        for (AbnormalType type : AbnormalType.values()) {
            AbnormalData data = get(type);
            if (type.hasTimedDamage() && data.active) {
                tickTimedDamage(level, target, type, data);
                continue;
            }
            long now = System.currentTimeMillis();
            long elapsed = now - data.lastAttackTime;
            if (elapsed > 5000 && data.lastAttacker != null && !data.active && data.buildup > 0) {
                int tickCount = (int)(DISSIPATE_TIME / TICK_COUNT);
                float reducePerTick = (float) data.maxBuildup / tickCount;
                data.buildup = Math.max(0.0F, data.buildup - Math.max(reducePerTick, 0.0F));

                if (data.buildup == 0 || target.tickCount % 10 == 0) {
                    SyncTool.abnormalSync(target);
                }
            }

            if (!data.active) continue;

            switch (type) {
                case FROST -> tickFrost(target,data);
                case POISON -> tickPoison(target, data);
            }

            if (data.buildup <= 0) {
                data.lastAttacker = null;
                data.lastAttackTime = 0;
                data.active = false;
                SyncTool.abnormalSync(target);
            }
        }
    }

    private static double pulsePower(AbnormalType type, LivingEntity source) {
        return LHWeaponStrengthenTool.getAttributeValue(source.getAttribute(
                type == AbnormalType.BURN ? LHWeaponStrengthenAttributes.FLAME_ATTRIBUTE_DAMAGE : Attributes.ATTACK_DAMAGE));
    }

    private void tickTimedDamage(ServerLevel level, LivingEntity target, AbnormalType type, AbnormalData data) {
        long now = level.getGameTime();
        if (target.isAlive() && data.takeDamageTick(now)) {
            Entity attacker = data.lastAttacker == null ? null : level.getEntity(data.lastAttacker);
            boolean blackFlame = type == AbnormalType.BLACK_FLAME;
            ResourceKey<DamageType> key = switch (type) {
                case BURN -> SpellDamageTypes.ABNORMAL_BURN;
                case BLACK_FLAME -> SpellDamageTypes.ABNORMAL_BLACK_FLAME;
                case SAKURA_SLASH -> SpellDamageTypes.ABNORMAL_SAKURA_SLASH;
                default -> throw new IllegalArgumentException("Unexpected timed effect: " + type);
            };
            if (!blackFlame && attacker instanceof LivingEntity living) {
                data.lastAttackDamage = pulsePower(type, living);
            }
            float damage = type.damagePerPulse(target.getMaxHealth(), data.lastAttackDamage);
            var holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
            boolean hit = AbnormalTool.hurtWithoutImpact(target, new DamageSource(holder, null, attacker), damage);
            if (type == AbnormalType.BURN) {
                AbnormalTool.abnormalSustainParticle(target, 4, NameTool.FLAME);
            } else if (blackFlame) {
                if (target.tickCount % 4 < 2) {
                    AbnormalTool.abnormalSustainParticle(target, 4, NameTool.BLACK_FLAME);
                }
            } else if (hit) {
                ParticleTool.spawnSakuraSlash(level, target);
            }
        }
        if (now >= data.activeUntilTick) {
            data.active = false;
            data.activeUntilTick = 0;
            data.nextDamageTick = 0;
            data.lastAttacker = null;
            data.lastAttackTime = 0;
            data.lastAttackDamage = 0;
            SyncTool.abnormalSync(target);
        } else if (target.tickCount % 10 == 0) {
            SyncTool.abnormalSync(target);
        }
    }

    private void tickFrost(LivingEntity target, AbnormalData data) {
        int tickCount = (int)(FROST_TIME / TICK_COUNT);
        float reducePerTick = (float) data.maxBuildup / tickCount;
        data.buildup -= Math.max(reducePerTick,0f);

        if (target.tickCount % 10 == 0) {
            SyncTool.abnormalSync(target);
            AbnormalTool.abnormalSustainParticle(target,3,NameTool.ICE);
        }
    }

    private void tickPoison(LivingEntity target, AbnormalData data) {
        int tickCount = (int)(POISON_TIME / TICK_COUNT);
        float reducePerTick = (float) data.maxBuildup / tickCount;
        data.buildup -= Math.max(reducePerTick,0f);

        if (target.tickCount % 10 == 0) {
            SyncTool.abnormalSync(target);
            AbnormalTool.abnormalSustainParticle(target,3,NameTool.POISON);
        }

        if (target.tickCount % 20 == 0) {
            if (data.lastAttacker == null) return;
            float damage = AbnormalTool.poisonDamagePerPulse(target.getMaxHealth());
            Entity source = ((ServerLevel)target.level()).getEntity(data.lastAttacker);
            if (source == null) return;
            if (source instanceof LivingEntity sourceLivingEntity) {
                DamageSource damageSource = LHWeaponStrengthenTool.getDamageSource(sourceLivingEntity, SpellDamageTypes.ABNORMAL_POISON);
                AbnormalTool.hurtWithoutImpact(target, damageSource, damage);
            }
        }
    }
}
