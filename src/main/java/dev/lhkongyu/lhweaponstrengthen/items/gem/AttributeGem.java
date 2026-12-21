package dev.lhkongyu.lhweaponstrengthen.items.gem;

import dev.lhkongyu.lhweaponstrengthen.api.*;

import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalTool;
import dev.lhkongyu.lhweaponstrengthen.abnormal.BlackFlameDamageSource;

import com.google.common.collect.Multimap;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhweaponstrengthen.client.particle.soul.SoulParticleOption;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import dev.lhkongyu.lhweaponstrengthen.registry.ItemsRegistry;
import dev.lhkongyu.lhweaponstrengthen.registry.ParticleRegistry;
import dev.lhkongyu.lhweaponstrengthen.tool.*;
import dev.lhkongyu.lhweaponstrengthen.tool.particle.ParticleTool;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ItemAttributeModifierEvent;

import java.util.Map;
import java.util.UUID;

public class AttributeGem {
    public static final UUID DAMAGE_MODIFIER_ID = UUID.fromString("4f45d87b-87c7-a2e3-8a92-7647175709c8");
    public static final UUID BUILDUP_MODIFIER_ID = UUID.fromString("4f57bcf7-9775-4176-984b-b59786d16b10");

    public static ItemStack attributeStrengthen(ItemStack baseItemStack, ItemStack gemItemStack){
        if (GemTool.hasFixedInfusion(baseItemStack) || LHWeaponStrengthenTool.itemIsMagicStaff(baseItemStack)) return ItemStack.EMPTY;
        CompoundTag tag = baseItemStack.getTagElement("lh_gem");
        ItemStack out = baseItemStack.copy();
        //如果存在质变的tag，就可以使用砥石清除质变
        if (tag != null && tag.contains("type")) {
            if (gemItemStack.is(ItemsRegistry.WHETSTONE.get())) {
                out.getOrCreateTagElement("lh_gem").remove("type");
            }
            return out;
        }

        String type = GemTool.getGemType(gemItemStack);
        if (type == null) return ItemStack.EMPTY;
        out.getOrCreateTagElement("lh_gem").putString("type", type);
        return out;
    }

    private static void setAttribute(ItemAttributeModifierEvent event,double bonusAttack,double attack,
                                        UUID attributeUUID,UUID attackUUID,String name,Attribute attribute){
        if (LHWeaponStrengthenTool.itemIsRangedWeapons(event.getItemStack())) {
           bonusAttack = bonusAttack + 3;
            event.addModifier(attribute,
                    new AttributeModifier(attributeUUID, "lh_gem_" + name, bonusAttack, AttributeModifier.Operation.ADDITION));
        }else {
           bonusAttack += attack;
           if (bonusAttack <= 0) return;
           event.addModifier(attribute,
                   new AttributeModifier(attributeUUID, "lh_gem_" + name, bonusAttack, AttributeModifier.Operation.ADDITION));
           event.addModifier(Attributes.ATTACK_DAMAGE,
                   new AttributeModifier(attackUUID, "lh_gem_attack_" + name, -attack, AttributeModifier.Operation.ADDITION));
       }
    }

    private static void setAbnormal(ItemAttributeModifierEvent event,double abnormalValue,
                                     UUID abnormalUUID,UUID attackUUID,String name,Attribute attribute){;
        if (LHWeaponStrengthenTool.itemIsRangedWeapons(event.getItemStack())) {
            event.addModifier(attribute,
                    new AttributeModifier(abnormalUUID, "lh_gem_" + name, abnormalValue, AttributeModifier.Operation.ADDITION));
            event.addModifier(LHWeaponStrengthenAttributes.RANGED_DAMAGE,
                    new AttributeModifier(attackUUID, "lh_gem_ranged_" + name, -0.1, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }else {
            event.addModifier(attribute, new AttributeModifier(abnormalUUID, "lh_gem_" + name, abnormalValue, AttributeModifier.Operation.ADDITION));
            event.addModifier(Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(attackUUID, "lh_gem_attack_" + name, -1, AttributeModifier.Operation.ADDITION));
        }
    }

    /**
     * 根据攻击速度计算异常状态积累值
     * @param attackSpeed 攻击速度值
     * @return 异常状态积累值
     */
    private static int calculateAbnormalValue(double attackSpeed,ItemStack itemStack) {
        // 基准满性能值
        int fullPerformance = 38;
        if (LHWeaponStrengthenTool.itemIsRangedWeapons(itemStack)) return (int) (fullPerformance * 0.85);
        if (attackSpeed <= 0.6){
            // 0.6 及以下：更高性能
            return 42;
        } else if (attackSpeed <= 1) {
            // 0.6 - 1 满性能
            return fullPerformance;
        } else if (attackSpeed <= 1.6) {
            // 1 - 1.6：性能下降 15%
            return (int) (fullPerformance * 0.85);
        }else if (attackSpeed <= 2.0){
            // 1.6 - 2.0：性能下降 25%
            return (int) (fullPerformance * 0.75);
        }else if (attackSpeed <= 2.4){
            // 2.0 - 2.4：性能下降 40%
            return (int) (fullPerformance * 0.6);
        }else if (attackSpeed <= 3.0) {
            // 2.4 - 3.0：性能下降 50%
            return (int) (fullPerformance * 0.5);
        } else {
            // 超过 3.0：值为 12
            return 12;
        }
    }

    public static void setAttributeStrengthen(CompoundTag gemTag,ItemAttributeModifierEvent event){
        if (GemTool.hasFixedInfusion(event.getItemStack()) || LHWeaponStrengthenTool.itemIsMagicStaff(event.getItemStack())) return;
        String type = gemTag.getString("type");
        if (type.isEmpty()) return;
        UUID attributeUUID = DAMAGE_MODIFIER_ID;
        UUID attackUUID = UUID.fromString("c074f091-6cf0-4540-8e3f-ffb1571e0adf");
        UUID abnormalUUID = BUILDUP_MODIFIER_ID;

        double convertValue = 1;
        double bonusAttack =  2;
        double baseAttackSpeed = 4;

        Multimap<Attribute, AttributeModifier> modifiers = event.getModifiers();
        for (Map.Entry<Attribute, AttributeModifier> entry : modifiers.entries()) {
            Attribute attribute = entry.getKey();
            if (attribute == Attributes.ATTACK_DAMAGE){
                AttributeModifier modifier = entry.getValue();
                if (modifier.getOperation().equals(AttributeModifier.Operation.ADDITION)) {
                    double amount = modifier.getAmount();
                    if (amount > 0) convertValue += amount;
                }
            }else if (attribute == Attributes.ATTACK_SPEED){
                AttributeModifier modifier = entry.getValue();
                if (modifier.getName().equals("lh_gem_attack_" + NameTool.SHARP) || modifier.getName().equals("lh_gem_attack_speed")) continue;
                if (modifier.getOperation().equals(AttributeModifier.Operation.ADDITION)) {
                    double amount = modifier.getAmount();
                    baseAttackSpeed += amount;
                }
            }
        }

        int abnormalValue = calculateAbnormalValue(baseAttackSpeed,event.getItemStack());
        double attack = convertValue / 2;
        switch (type){
            case NameTool.FLAME -> setAttribute(event,bonusAttack,attack,attributeUUID,attackUUID,
                    NameTool.FLAME_ATTRIBUTE_DAMAGE,LHWeaponStrengthenAttributes.FLAME_ATTRIBUTE_DAMAGE);
            case NameTool.LIGHTNING -> setAttribute(event,bonusAttack,attack,attributeUUID,attackUUID,
                    NameTool.LIGHTNING_ATTRIBUTE_DAMAGE,LHWeaponStrengthenAttributes.LIGHTNING_ATTRIBUTE_DAMAGE);
            case NameTool.DARK -> setAttribute(event,bonusAttack,attack,attributeUUID,attackUUID,
                    NameTool.DARK_ATTRIBUTE_DAMAGE,LHWeaponStrengthenAttributes.DARK_ATTRIBUTE_DAMAGE);
            case NameTool.BLOOD -> setAbnormal(event,abnormalValue,abnormalUUID,attackUUID,
                    NameTool.ABNORMAL_BLEED_BUILDUP,LHWeaponStrengthenAttributes.ABNORMAL_BLEED_BUILDUP);
            case NameTool.POISON -> setAbnormal(event,abnormalValue,abnormalUUID,attackUUID,
                    NameTool.ABNORMAL_POISON_BUILDUP,LHWeaponStrengthenAttributes.ABNORMAL_POISON_BUILDUP);
            case NameTool.ICE -> setAbnormal(event,abnormalValue,abnormalUUID,attackUUID,
                    NameTool.ABNORMAL_FROST_BUILDUP,LHWeaponStrengthenAttributes.ABNORMAL_FROST_BUILDUP);
            case NameTool.HOLY -> setAttribute(event,bonusAttack,attack,attributeUUID,attackUUID,
                    NameTool.HOLY_ATTRIBUTE_DAMAGE,LHWeaponStrengthenAttributes.HOLY_ATTRIBUTE_DAMAGE);
            case NameTool.SOUL -> setAttribute(event,bonusAttack,attack,attributeUUID,attackUUID,
                    NameTool.SOUL_ATTRIBUTE_DAMAGE,LHWeaponStrengthenAttributes.SOUL_ATTRIBUTE_DAMAGE);
            case NameTool.HEAVY -> event.addModifier(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(attackUUID, "lh_gem_attack_" + NameTool.HEAVY, 0.2, AttributeModifier.Operation.MULTIPLY_BASE));
            case NameTool.SHARP ->{
//                event.addModifier(Attributes.ATTACK_SPEED,
//                        new AttributeModifier(attackUUID, "lh_gem_attack_" + NameTool.SHARP, 0.2, AttributeModifier.Operation.MULTIPLY_BASE));
                event.addModifier(LHWeaponStrengthenAttributes.ARMOR_PENETRATION,
                        new AttributeModifier(UUID.fromString("51a1025f-9761-45a1-a7df-af693c77b858"), "lh_gem_armor_penetration_" + NameTool.SHARP, 0.3, AttributeModifier.Operation.MULTIPLY_BASE));
            }
        }
    }

    public static double setAttackType(ItemStack stack){
        return switch (GemTool.getInfusion(stack)) {
            case NameTool.SHARP -> 3;
            case NameTool.HEAVY -> 2;
            default -> 0;
        };
    }

    public static void getAttributeDamage(LivingEntity source, LivingEntity target, DustInfusion.Coating dust, float hitDamage) {
        double attackDamage = LHWeaponStrengthenTool.getAttributeValue(source.getAttribute(Attributes.ATTACK_DAMAGE));
        float damageScale = attributeDamageScale(hitDamage, attackDamage);
        if (damageScale <= 0.0F) return;

        getAttributeDamage(source,target,LHWeaponStrengthenAttributes.FLAME_ATTRIBUTE_DAMAGE, SpellDamageTypes.FLAME_MAGIC, dust, damageScale);
        float blackFlame = (float) DustInfusion.attackAttribute(source, LHWeaponStrengthenAttributes.BLACK_FLAME_ATTRIBUTE_DAMAGE, dust);
        if (blackFlame > 0.0F && Float.isFinite(blackFlame) && target.isAlive()
                && target.hurt(new BlackFlameDamageSource(source), blackFlame * damageScale)
                && target.isAlive()) {
            AbnormalTool.applyBlackFlame(target, source);
        }
        getAttributeDamage(source,target,LHWeaponStrengthenAttributes.LIGHTNING_ATTRIBUTE_DAMAGE, SpellDamageTypes.LIGHTNING_MAGIC, dust, damageScale);
        getAttributeDamage(source,target,LHWeaponStrengthenAttributes.DARK_ATTRIBUTE_DAMAGE, SpellDamageTypes.DARK_MAGIC, dust, damageScale);
        getAttributeDamage(source,target,LHWeaponStrengthenAttributes.HOLY_ATTRIBUTE_DAMAGE, SpellDamageTypes.HOLY_MAGIC, dust, damageScale);
        getAttributeDamage(source,target,LHWeaponStrengthenAttributes.MAGIC_ATTRIBUTE_DAMAGE, SpellDamageTypes.MAGIC, dust, damageScale);
        getAttributeDamage(source,target,LHWeaponStrengthenAttributes.SOUL_ATTRIBUTE_DAMAGE, SpellDamageTypes.SOUL_MAGIC, dust, damageScale);
    }

    // 这段附伤已经包含魔法属性及其修饰符，区别于同伤害类型的独立法术。
    public static final class MagicAttributeSource extends DamageSource {
        private MagicAttributeSource(LivingEntity attacker) {
            super(attacker.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(SpellDamageTypes.MAGIC), attacker);
        }
    }

    static float attributeDamageScale(float hitDamage, double attackDamage) {
        if (!(hitDamage > 0.0F) || !Float.isFinite(hitDamage)) return 0.0F;
        if (!(attackDamage > 0.0) || !Double.isFinite(attackDamage)) return 1.0F;
        return (float) Math.min(2.0, hitDamage / attackDamage);
    }

    // 每 10 点幸运为一档，整档加成按等比数列求和，未满一档的部分逐点计算。
    static double lightningBoltChance(double baseChance, double luck) {
        if (!(luck > 0) || !Double.isFinite(luck)) return baseChance;
        int tiers = (int) (luck / 10.0);
        double factor = Math.scalb(1.0, -tiers);
        double bonus = 0.30 * (1.0 - factor) + (luck % 10.0) * 0.015 * factor;
        return Math.min(1.0, baseChance + bonus);
    }

    private static void getAttributeDamage(LivingEntity source, LivingEntity target, Attribute attributeDamage,
                                           ResourceKey<DamageType> resourceKey, DustInfusion.Coating dust, float damageScale) {
        float attributeInstanceDamage = (float) DustInfusion.attackAttribute(source, attributeDamage, dust);

        if (attributeInstanceDamage > 0) {
//            hurtEvent.invulnerableTime = 0;
            if (resourceKey.equals(SpellDamageTypes.FLAME_MAGIC)){
                target.setRemainingFireTicks(10);
            }
            if (resourceKey.equals(SpellDamageTypes.MAGIC)) {
                target.hurt(new MagicAttributeSource(source), attributeInstanceDamage * damageScale);
            } else {
                LHWeaponStrengthenTool.attackMagicHurt(source, target, resourceKey, attributeInstanceDamage, damageScale);
            }

            if (resourceKey.equals(SpellDamageTypes.LIGHTNING_MAGIC)){
                double luck = source instanceof Player player ? player.getLuck() : 0.0;
                double baseChance = LHWeaponStrengthenConfig.COMMON.LIGHTNING_BOLT_BASE_CHANCE.get();
                if (source.getRandom().nextDouble() < lightningBoltChance(baseChance, luck)) {
                    float damageMultiplier = LHWeaponStrengthenConfig.COMMON.LIGHTNING_BOLT_DAMAGE_MULTIPLIER.get().floatValue();
                    MagicRelease.createLightningBolt(source.level(), source, target.position(), attributeInstanceDamage * damageMultiplier, 3);
                }
            }
        }
    }

    public static void attackParticleSpecialEffects(LivingEntity source, LivingEntity target, DustInfusion.Coating dust){
        attackParticleSpecialEffects(source, target, dust, "");
    }

    public static void attackParticleSpecialEffects(LivingEntity source, LivingEntity target,
                                                     DustInfusion.Coating dust, String projectileGem) {
        String type = projectileGem;
        if (type.isEmpty()) type = dust == null ? GemTool.getInfusion(source.getMainHandItem()) : dust.type().gem();
        if (!type.isEmpty()) {
            float width = target.getBbWidth();
            float height = target.getBbHeight();
            Vec3 position = target.position().add(0.0F, (height / 2.0F), 0.0F);
            int particleCount = (int)Math.min(Math.max(8.0F * width * height,5),50);
            switch (type){
                case NameTool.FLAME:
                    ParticleTool.spawnServerParticles(source.level(),
                            (SimpleParticleType)ParticleRegistry.FIRE_PARTICLE.get(),
                            true,
                            position.x, position.y, position.z,
                            particleCount,
                            width / 4.0F, height / 5.0F, width / 4.0F,
                            0.05);
                break;
                case NameTool.LIGHTNING:
                    ParticleTool.spawnServerParticles(source.level(),
                            ParticleRegistry.RANDOM_LIGHTNING_ARC.get(),
                            true,
                            position.x, position.y, position.z,
                            particleCount,
                            width / 5.0F, height / 5.0F, width / 5.0F,
                            0.05);
                    break;
                case NameTool.DARK:
                    ParticleTool.spawnServerParticles(source.level(),
                            (SimpleParticleType)ParticleRegistry.DARK.get(),
                            true,
                            position.x, position.y, position.z,
                            particleCount,
                            width / 5.0F, height / 5.0F, width / 5.0F,
                            0.035);
                    break;
                case NameTool.BLOOD:
                    ParticleTool.spawnServerParticles(source.level(),
                            (SimpleParticleType) ParticleRegistry.BLEED.get(),
                            true,
                            position.x, position.y, position.z,
                            5,
                            width / 3.0F, height / 8.0F, width / 3.0F,
                            0.1);
                    break;
                case NameTool.HOLY:
                    ParticleTool.spawnServerParticles(target.level(),
                            ParticleRegistry.HOLY.get(),
                            true,
                            position.x, position.y, position.z,
                            particleCount,
                            width / 5.0F, height / 5.0F, width / 5.0F,
                            0.075);
                    break;
                case NameTool.POISON:
                    ParticleTool.spawnServerParticles(source.level(),
                            (SimpleParticleType)ParticleRegistry.POISON.get(),
                            true,
                            position.x, position.y, position.z,
                            Math.max(particleCount / 2,6),
                            width / 5.0F, height / 5.0F, width / 5.0F,
                            0.03);
                    break;
                case NameTool.ICE:
                    ParticleTool.spawnServerParticles(source.level(),
                            ParticleRegistry.FROST.get(),
                            true,
                            position.x, position.y, position.z,
                            Math.max(particleCount / 2,5),
                            width / 5.0F, height / 5.0F, width / 5.0F,
                            0.035);
                    break;
                case NameTool.SOUL:
                    ParticleTool.spawnServerParticles(target.level(),
                            new SoulParticleOption(source.getId()),
                            true,
                            position.x, position.y, position.z,
                            particleCount / 2,
                            0.1, 0.1, 0.1,
                            .075f);
                    break;
            }
        }
    }

    /**
     * 高级属性附加伤害效果
     */
    public static float attributeAdditionalDamage(float amount, DamageSource damageSource, LivingEntity target, LivingEntity source) {
        return attributeAdditionalDamage(amount, damageSource, target, source, 1.0F);
    }

    public static float attributeAdditionalDamage(float amount, DamageSource damageSource, LivingEntity target,
                                                  LivingEntity source, float damageScale) {
        float damage = amount * damageScale;
        var config = LHWeaponStrengthenConfig.COMMON;
        if (damageSource.is(SpellDamageTypes.DARK_MAGIC)){
            damage += target.getHealth() * config.DARK_CURRENT_HEALTH_BONUS_FACTOR.get().floatValue();
        }else if (damageSource.is(SpellDamageTypes.HOLY_MAGIC)){
            if (target.getMobType() == MobType.UNDEAD) damage += amount * 0.5F;
        }else if (damageSource.is(SpellDamageTypes.SOUL_MAGIC)){
            if (source instanceof ServerPlayer player){
                long soulCount = PodiumApi.currency().balance(player);
                float bonus = soulCount * config.SOUL_PLAYER_BONUS_PER_SOUL.get().floatValue();
                damage += amount * bonus;
            }else {
                int hp = (int) LHWeaponStrengthenTool.getAttributeValue(target.getAttribute(Attributes.MAX_HEALTH));
                int atk = (int) LHWeaponStrengthenTool.getAttributeValue(target.getAttribute(Attributes.ATTACK_DAMAGE));
                int arm = (int) LHWeaponStrengthenTool.getAttributeValue(target.getAttribute(Attributes.ARMOR));
                int atou = (int) LHWeaponStrengthenTool.getAttributeValue(target.getAttribute(Attributes.ARMOR_TOUGHNESS));
                int buff = (int) target.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(MobEffect::isBeneficial).count();
                int entityDroppedXp = target.getExperienceReward();
                entityDroppedXp = Math.max(entityDroppedXp,15);
                int expValue = LHWeaponStrengthenTool.evaluateSoulReward(entityDroppedXp, hp, atk, arm, atou, buff);
                float bonus = expValue * config.SOUL_NON_PLAYER_BONUS_PER_SOUL.get().floatValue();
                damage += amount * Math.min(bonus, config.SOUL_NON_PLAYER_BONUS_CAP.get().floatValue());
            }
        }else if (damageSource.is(SpellDamageTypes.LIGHTNING_MAGIC)){
            int arm = (int) LHWeaponStrengthenTool.getAttributeValue(target.getAttribute(Attributes.ARMOR));
            float bonus = arm * config.LIGHTNING_ARMOR_BONUS_PER_POINT.get().floatValue();
            damage += amount * Math.min(bonus, config.LIGHTNING_ARMOR_BONUS_CAP.get().floatValue());
        }

        return damage;
    }

}
