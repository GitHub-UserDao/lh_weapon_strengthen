package dev.lhkongyu.lhweaponstrengthen.event;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalData;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalType;
import dev.lhkongyu.lhweaponstrengthen.abnormal.BlackFlameDamageSource;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalTool;
import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.AbnormalProvider;
import dev.lhkongyu.lhweaponstrengthen.compat.IronsSpellbooksCompat;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.data.loot.LootEquipmentUpgrades;
import dev.lhkongyu.lhweaponstrengthen.data.loot.MobWeaponBinding;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import dev.lhkongyu.lhweaponstrengthen.items.gem.AttributeGem;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import dev.lhkongyu.lhweaponstrengthen.tool.NameTool;
import dev.lhkongyu.lhweaponstrengthen.tool.SyncTool;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID,bus = Mod.EventBusSubscriber.Bus.FORGE)
public class EntityEvent {

    private static final String SPAWN_WEAPONS_HANDLED = LHWeaponStrengthen.MODID + ":spawn_weapons_handled";

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMobJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) return;
        if (event.getEntity() instanceof ItemEntity drop) {
            MobWeaponBinding.release(drop.getItem());
            return;
        }
        if (!(event.getEntity() instanceof Mob mob)) return;
        MobWeaponBinding.restoreHand(mob, mob.getMainHandItem());
        MobWeaponBinding.restoreHand(mob, mob.getOffhandItem());
        // 包括空手出生的生物，避免以后跨维度时把捡来的武器当作出生装备。
        CompoundTag data = mob.getPersistentData();
        if (data.getBoolean(SPAWN_WEAPONS_HANDLED)) return;
        data.putBoolean(SPAWN_WEAPONS_HANDLED, true);
        if (event.loadedFromDisk() || mob.getSpawnType() == MobSpawnType.CONVERSION) return;

        prepareSpawnWeapon(mob, EquipmentSlot.MAINHAND);
        prepareSpawnWeapon(mob, EquipmentSlot.OFFHAND);
    }

    private static void prepareSpawnWeapon(Mob mob, EquipmentSlot slot) {
        ItemStack weapon = mob.getItemBySlot(slot);
        if (weapon.isEmpty() || !LHWeaponStrengthenTool.itemIsWeaponsAll(weapon)) return;
        ItemStack result = LootEquipmentUpgrades.rollSpawnWeapon(weapon, mob.getRandom());
        var config = LHWeaponStrengthenConfig.COMMON;
        if (config.ENABLE_MOB_WEAPON_POWDER.get()
                && mob.getRandom().nextDouble() < config.MOB_WEAPON_POWDER_CHANCE.get()) {
            result = DustInfusion.coatSpawnWeapon(result, mob.getRandom(), mob.level().getGameTime());
        }
        if (result != weapon) {
            MobWeaponBinding.bind(mob, result);
            mob.setItemSlot(slot, result);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void cleanSpawnWeaponDrops(LivingDropsEvent event) {
        if (event.getEntity().level().isClientSide) return;
        for (ItemEntity drop : event.getDrops()) MobWeaponBinding.release(drop.getItem());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
//        entity.invulnerableTime = 0;
        if (event.getSource().getEntity() instanceof LivingEntity source){
            if (!(event.getSource() instanceof BlackFlameDamageSource) && !AbnormalTool.isTimedDamage(event.getSource())
                    && (event.getSource().is(DamageTypes.MOB_ATTACK) || event.getSource().is(DamageTypes.MOB_ATTACK_NO_AGGRO)
                    || event.getSource().is(DamageTypes.PLAYER_ATTACK)
                    || event.getSource().is(DamageTypeTags.IS_PROJECTILE))) {
                DustInfusion.Coating dust = DustInfusion.getAttackCoating(source, event.getSource().getDirectEntity());
                AttributeGem.getAttributeDamage(source, target, dust, event.getAmount());
                AbnormalTool.attackAbnormalBuildup(target, source, dust);
                AttributeGem.attackParticleSpecialEffects(source, target, dust,
                        ProjectileTrailEvents.visualGem(event.getSource().getDirectEntity()));
            }

            if (event.getSource().is(SpellDamageTypes.FLAME_MAGIC)
                    && !(event.getSource() instanceof BlackFlameDamageSource) && !(source instanceof Player)) {
                AbnormalTool.attackAbnormalBurnBuildup(target,source,event.getAmount());
            }
        }

        target.getCapability(AbnormalProvider.CAPABILITY).ifPresent(cap -> {
            DamageSource damageSource = event.getSource();
            AbnormalData burn = cap.get(AbnormalType.BURN);
            if (burn.active && target.level().getGameTime() < burn.activeUntilTick
                    && !damageSource.is(SpellDamageTypes.ABNORMAL_BURN)
                    && (damageSource.is(SpellDamageTypes.FLAME_MAGIC) || damageSource.is(DamageTypeTags.IS_FIRE)
                    || IronsSpellbooksCompat.isFireDamage(damageSource))) {
                event.setAmount(event.getAmount() * 1.20F);
            }

            AbnormalData frost = cap.get(AbnormalType.FROST);
            if (frost.active) {
                event.setAmount(event.getAmount() * 1.15F);
                if (event.getSource().is(SpellDamageTypes.FLAME_MAGIC) ||
                        event.getSource().is(DamageTypes.IN_FIRE) ||
                        event.getSource().is(DamageTypes.ON_FIRE) ||
                        IronsSpellbooksCompat.isFireDamage(event.getSource())){

                    frost.active = false;
                    frost.buildup = 0;
                    frost.lastAttackTime = 0;
                    frost.lastAttacker = null;
                    SyncTool.abnormalSync(target);
                }
            }
        });
    }

//    /**
//     * 生物掉落经验时触发
//     * @param event
//     */
//    @SubscribeEvent(priority = EventPriority.LOWEST)
//    public static void onExperienceDrop(LivingExperienceDropEvent event){
//        Entity target = event.getEntity();
//        Player player = event.getAttackingPlayer();
//        if (player == null) return;
//        int levelExperience = event.getDroppedExperience();
//        LHWeaponStrengthenTool.getSoulParticle((ServerLevel) player.level(), (ServerPlayer) player,levelExperience,150,2,10,target);
//    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();

        entity.getCapability(AbnormalProvider.CAPABILITY).ifPresent(cap -> {
            cap.tick(entity);
        });

        if (entity.level().isClientSide())  return;

        if (entity.tickCount % 100 != 0) return;

        ItemStack stack = entity.getMainHandItem();

        if (stack.isEmpty())  return;

        if (!NameTool.HOLY.equals(dev.lhkongyu.lhweaponstrengthen.tool.GemTool.getInfusion(stack))) return;

        // 回复血量
        if (entity.getHealth() < entity.getMaxHealth()) {
            entity.heal(2.0F + Math.max((float) ((int) entity.getMaxHealth() * 0.05),1f));
        }
    }

    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {

        LivingEntity target = event.getEntity();

        if (AbnormalTool.isApplyingNonImpactDamage(target)) {
            event.setCanceled(true);
            return;
        }
        DamageSource source = target.getLastDamageSource();

        if (source == null || AbnormalTool.isTimedDamage(source)) {
            return;
        }

        if (LHWeaponStrengthenTool.isMagicDamage(source) || AbnormalTool.isAbnormalDamageTypes(source)) {
            event.setCanceled(true);
        }
    }
}
