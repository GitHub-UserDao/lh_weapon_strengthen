package dev.lhkongyu.lhweaponstrengthen.api;

import dev.lhkongyu.lhweaponstrengthen.items.skill.WeaponSkillItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.concurrent.ConcurrentHashMap;

public final class SkillRegistry {
    private static final ConcurrentHashMap<ResourceLocation, WeaponSkillItem> SKILLS = new ConcurrentHashMap<>();

    /** 两端在模组初始化时按物品 ID 绑定技能，服务端仍会核对主手、使用状态和冷却。 */
    public static void register(ResourceLocation item, WeaponSkillItem skill) {
        if (SKILLS.putIfAbsent(item, skill) != null) throw new IllegalStateException("Duplicate skill: " + item);
    }

    public static WeaponSkillItem find(ItemStack stack) {
        if (stack.isEmpty()) return null;
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        var registered = id == null ? null : SKILLS.get(id);
        return registered != null ? registered : stack.getItem() instanceof WeaponSkillItem skill ? skill : null;
    }
}
