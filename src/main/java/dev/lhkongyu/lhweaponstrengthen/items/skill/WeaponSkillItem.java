package dev.lhkongyu.lhweaponstrengthen.items.skill;

import dev.lhkongyu.lhweaponstrengthen.api.*;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface WeaponSkillItem {
    // 保留原按键 ID，继续使用 options.txt 中已有的自定义键位。
    String KEY_ID = "key.lhmiracleroad.hammer_slam";

    /** 客户端和服务端都要检查该武器的技能释放条件。 */
    default boolean canUseSkill(Player player, ItemStack stack) {
        return true;
    }

    /** 服务端验证主手物品后执行技能。 */
    void useSkill(ServerPlayer player, ItemStack stack);

    static boolean canActivate(Player player) {
        ItemStack stack = player.getMainHandItem();
        WeaponSkillItem skill = SkillRegistry.find(stack);
        return skill != null && canActivate(player, stack, skill);
    }

    static void activate(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        WeaponSkillItem skill = SkillRegistry.find(stack);
        if (skill != null && canActivate(player, stack, skill)) {
            skill.useSkill(player, stack);
        }
    }

    private static boolean canActivate(Player player, ItemStack stack, WeaponSkillItem skill) {
        return player.isAlive() && !player.isSpectator() && !player.isUsingItem()
                && !player.getCooldowns().isOnCooldown(stack.getItem()) && skill.canUseSkill(player, stack);
    }
}
