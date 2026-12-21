package dev.lhkongyu.lhweaponstrengthen.items.sword;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhweaponstrengthen.entity.hammer.HammerSlamEntity;
import dev.lhkongyu.lhweaponstrengthen.entity.hammer.HammerSlamPattern.Profile;
import dev.lhkongyu.lhweaponstrengthen.items.skill.WeaponSkillItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.common.ForgeMod;

import java.util.Map;
import java.util.UUID;

public class HeavyHammerItem extends TieredItem implements WeaponSkillItem {
    public static final UUID ANCIENT_FROST_MODIFIER_ID = UUID.fromString("796f45e6-9900-4c42-9068-48f2c6c60650");

    private final Multimap<Attribute, AttributeModifier> attributes;
    private final Profile slamProfile;

    public HeavyHammerItem(Tier tier, int damage, float speed, Profile slamProfile, Properties props) {
        super(tier, props);
        this.slamProfile = slamProfile;

        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder =
                ImmutableMultimap.builder();

        // 攻击伤害
        builder.put(
                Attributes.ATTACK_DAMAGE,
                new AttributeModifier(
                        BASE_ATTACK_DAMAGE_UUID,
                        "Weapon modifier",
                        damage-1,
                        AttributeModifier.Operation.ADDITION
                )
        );

        // 攻速
        builder.put(
                Attributes.ATTACK_SPEED,
                new AttributeModifier(
                        BASE_ATTACK_SPEED_UUID,
                        "Weapon modifier",
                        speed,
                        AttributeModifier.Operation.ADDITION
                )
        );

        // 攻击距离
        builder.put(
                ForgeMod.BLOCK_REACH.get(),
                new AttributeModifier(
                        java.util.UUID.randomUUID(),
                        "Reach modifier",
                        1.0,
                        AttributeModifier.Operation.ADDITION
                )
        );

        if (hasFixedFrostInfusion()) {
            builder.put(LHWeaponStrengthenAttributes.ABNORMAL_FROST_BUILDUP, new AttributeModifier(ANCIENT_FROST_MODIFIER_ID,
                    "Ancient hammer frost buildup", 42.0, AttributeModifier.Operation.ADDITION));
        }
        this.attributes = builder.build();
    }

    public final boolean hasFixedFrostInfusion() {
        return slamProfile == Profile.ANCIENT;
    }

    @Override
    public boolean canUseSkill(Player player, ItemStack stack) {
        return player.onGround();
    }

    @Override
    public void useSkill(ServerPlayer player, ItemStack stack) {
        ServerLevel level = player.serverLevel();
        if (!HammerSlamEntity.spawn(level, player, slamProfile)) return;

        player.getCooldowns().addCooldown(this, slamProfile.cooldown());
        stack.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        player.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {

        return slot == EquipmentSlot.MAINHAND
                ? this.attributes
                : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {

        // 通用允许
        if (enchantment == Enchantments.MENDING) {
            return true;
        }

        if (enchantment == Enchantments.UNBREAKING) {
            return true;
        }

        if (enchantment == Enchantments.MOB_LOOTING) {
            return true;
        }

        if (enchantment == Enchantments.FIRE_ASPECT) {
            return true;
        }

        if (enchantment == Enchantments.KNOCKBACK) {
            return true;
        }

        if (enchantment == Enchantments.SHARPNESS) {
            return true;
        }

        if (enchantment == Enchantments.SMITE) {
            return true;
        }

        return enchantment == Enchantments.BANE_OF_ARTHROPODS;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {

        Map<Enchantment, Integer> enchants =
                EnchantmentHelper.getEnchantments(book);

        for (Enchantment enchantment : enchants.keySet()) {

//            && enchantment != EnchantmentRegistry.SHOCKWAVE.get()
            if (enchantment != Enchantments.MENDING
                    && enchantment != Enchantments.UNBREAKING
                    && enchantment != Enchantments.MOB_LOOTING
                    && enchantment != Enchantments.FIRE_ASPECT
                    && enchantment != Enchantments.KNOCKBACK
                    && enchantment != Enchantments.SHARPNESS
                    && enchantment != Enchantments.SMITE
                    && enchantment != Enchantments.BANE_OF_ARTHROPODS) {
                return false;
            }
        }

        return true;
    }
}
