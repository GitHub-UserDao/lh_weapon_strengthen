package dev.lhkongyu.lhweaponstrengthen.data.loot;

import dev.lhkongyu.lhweaponstrengthen.api.*;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

/** 只绑定出生时获得加成的武器，生物后来捡起的装备不参与绑定。 */
public final class MobWeaponBinding {
    private static final String OWNER = LHWeaponStrengthen.MODID + ":spawn_weapon_owner";

    private MobWeaponBinding() {}

    public static void bind(Mob mob, ItemStack stack) {
        stack.getOrCreateTag().putUUID(OWNER, mob.getUUID());
    }

    public static void checkHand(LivingEntity holder, ItemStack stack) {
        var tag = stack.getTag();
        if (tag == null || !tag.contains(OWNER)) return;
        if (!(holder instanceof Mob) || !tag.hasUUID(OWNER) || !holder.getUUID().equals(tag.getUUID(OWNER))) {
            release(stack);
        }
    }

    public static void restoreHand(Mob mob, ItemStack stack) {
        // 旧版没有记录绑定者，只有出生武器能获得永久粉末，可据此识别。
        if (stack.getTag() != null && !stack.getTag().contains(OWNER) && DustInfusion.hasPermanentCoating(stack)) {
            bind(mob, stack);
        } else {
            checkHand(mob, stack);
        }
    }

    public static void release(ItemStack stack) {
        var tag = stack.getTag();
        if (tag == null || (!tag.contains(OWNER) && !DustInfusion.hasPermanentCoating(stack))) return;
        stack.removeTagKey(OWNER);
        stack.removeTagKey("lh_gem");
        stack.removeTagKey(DustInfusion.TAG);
        PodiumApi.clean(stack);
    }
}
