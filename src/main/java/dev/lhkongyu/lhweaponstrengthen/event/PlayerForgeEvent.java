package dev.lhkongyu.lhweaponstrengthen.event;

import dev.lhkongyu.lhweaponstrengthen.api.*;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalTool;
import dev.lhkongyu.lhweaponstrengthen.abnormal.BlackFlameDamageSource;
import dev.lhkongyu.lhweaponstrengthen.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhweaponstrengthen.attributes.DamageResistance;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import dev.lhkongyu.lhweaponstrengthen.items.gem.AttributeGem;
import dev.lhkongyu.lhweaponstrengthen.registry.ItemsRegistry;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import dev.lhkongyu.lhweaponstrengthen.tool.particle.ParticleTool;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * player event 玩家事件
 */
@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID,bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PlayerForgeEvent {
    private static double attributeMultiplier(Player player, DamageSource source) {
        double multiplier = player.getAttributeValue(LHWeaponStrengthenAttributes.DAMAGE_ADDITION);
        if (LHWeaponStrengthenTool.isMagicDamageTypes(source)) {
            AttributeInstance magic = player.getAttribute(LHWeaponStrengthenAttributes.MAGIC_DAMAGE_ADDITION);
            if (magic != null) {
                multiplier *= ((AttributeInstanceAccess) magic)
                        .lh_miracle_road$computeIncreasedValueForInitial(magic.getBaseValue() > 0 ? 0 : 1);
            }
        }
        return multiplier * AbnormalTool.damageMultiplier(player, source);
    }

    private static double criticalMultiplier(Player player, LivingEntity target, DamageSource source) {
        if (AbnormalTool.isAbnormalDamageTypes(source)) return 1.0;
        double damage = player.getAttributeValue(LHWeaponStrengthenAttributes.CRITICAL_HIT_DAMAGE);
        boolean falling = player.fallDistance > 0.0F && !player.onGround() && !player.isInWater()
                && !player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) && !player.isPassenger();
        if (falling && !LHWeaponStrengthenTool.isMagicDamageTypes(source)) {
            ItemStack weapon = player.getMainHandItem();
            if (weapon.is(ItemsRegistry.HAMMER_IRON.get()) || weapon.is(ItemsRegistry.HAMMER_NETHERITE.get())
                    || weapon.is(ItemsRegistry.HAMMER_ANCIENT.get())) {
                damage += 0.5;
            }
            // 沿用原版下落暴击的倍率补偿。
            return damage / 1.5;
        }
        if (!LHWeaponStrengthenTool.percentageProbability(player.getAttributeValue(LHWeaponStrengthenAttributes.CRITICAL_HIT_RATE))) {
            return 1.0;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            ParticleTool.spawnCriticalHit(serverPlayer, target, source);
            serverPlayer.serverLevel().playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.5F, 1.0F);
        }
        return damage;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damageAddition(LivingDamageEvent event) {
        if (event.isCanceled()) return;
        DamageSource source = event.getSource();
        LivingEntity target = event.getEntity();
        if (source.getEntity() instanceof Player player) {
            double current = event.getAmount();
            // 固定魔法伤害先计入基数，宝石附伤已在生成时计算过该属性。
            if (LHWeaponStrengthenTool.isMagic(source) && !(source instanceof AttributeGem.MagicAttributeSource)) {
                AttributeInstance magic = player.getAttribute(LHWeaponStrengthenAttributes.MAGIC_ATTRIBUTE_DAMAGE);
                if (magic != null) {
                    current = ((AttributeInstanceAccess) magic).lh_miracle_road$computeIncreasedValueForInitial(current);
                }
            }

            double attributes = attributeMultiplier(player, source);
            double curios = CombatHooks.multiplier(player, target, source);
            double critical = criticalMultiplier(player, target, source);
            event.setAmount((float) (current * attributes * curios * critical));
            CombatHooks.afterAttack(player, event);

            if (event.getSource().is(SpellDamageTypes.FLAME_MAGIC) && !(event.getSource() instanceof BlackFlameDamageSource)) {
                AbnormalTool.attackAbnormalBurnBuildup(target, player,event.getAmount());
            }

        }

        event.setAmount(DamageResistance.reduce(target, event.getSource(), event.getAmount()));

        //玩家受到伤害最后计算
        if (target instanceof ServerPlayer player) {
            AttributeInstance attributeInstance = player.getAttribute(LHWeaponStrengthenAttributes.DAMAGE_REDUCTION);
            if (attributeInstance != null) {
                double damageReduction = Math.max(1 - attributeInstance.getValue() + 1,0.1);
                float damage = (float) (event.getAmount() * damageReduction);
                event.setAmount(damage);
            }
        }
        CombatHooks.afterDefense(event);
        CombatHooks.rewardSoulExperience(event);
    }
}
