package dev.lhkongyu.lhweaponstrengthen.data.loot;

import dev.lhkongyu.lhweaponstrengthen.api.*;

import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.items.gem.AttributeGem;
import dev.lhkongyu.lhweaponstrengthen.items.gem.StrengthenGem;
import dev.lhkongyu.lhweaponstrengthen.registry.TagsRegistry;
import dev.lhkongyu.lhweaponstrengthen.tool.GemTool;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class LootEquipmentUpgrades {

    private LootEquipmentUpgrades() {}

    public static ItemStack apply(ItemStack stack, RandomSource random, float luck) {
        if (stack.isEmpty() || !LHWeaponStrengthenConfig.COMMON.ENABLE_LOOT_EQUIPMENT_UPGRADES.get()
                || !LHWeaponStrengthenTool.itemIsWeaponsAndEquipmentAll(stack)) return stack;

        var config = LHWeaponStrengthenConfig.COMMON;
        boolean weapon = LHWeaponStrengthenTool.itemIsWeaponsAll(stack);
        double strengthenChance = config.ENABLE_LOOT_STRENGTHEN.get()
                ? chance(weapon ? config.LOOT_WEAPON_STRENGTHEN_CHANCE.get()
                        : config.LOOT_EQUIPMENT_STRENGTHEN_CHANCE.get(), luck) : 0.0;
        double infusionChance = weapon && config.ENABLE_LOOT_INFUSION.get()
                ? chance(config.LOOT_INFUSION_CHANCE.get(), luck) : 0.0;
        ItemStack result = rollUpgrades(stack, random, strengthenChance, infusionChance,
                config.LOOT_STRENGTHEN_MIN.get(), config.LOOT_STRENGTHEN_MAX.get());
        return PodiumApi.modifyLoot(result, random, luck);
    }

    public static ItemStack rollSpawnWeapon(ItemStack stack, RandomSource random) {
        // 出生武器独立判定，不受战利品开关、幸运值和职业词条影响。
        var config = LHWeaponStrengthenConfig.COMMON;
        return rollUpgrades(stack, random,
                config.ENABLE_MOB_WEAPON_STRENGTHEN.get() ? config.MOB_WEAPON_STRENGTHEN_CHANCE.get() : 0.0,
                config.ENABLE_MOB_WEAPON_INFUSION.get() ? config.MOB_WEAPON_INFUSION_CHANCE.get() : 0.0,
                config.MOB_STRENGTHEN_MIN.get(), config.MOB_STRENGTHEN_MAX.get());
    }

    private static ItemStack rollUpgrades(ItemStack stack, RandomSource random, double strengthenChance,
                                          double infusionChance, int minLevel, int maxLevel) {
        var gemTag = stack.getTagElement("lh_gem");
        boolean strengthen = strengthenChance > 0 && (gemTag == null || gemTag.getInt("strengthen_lv") <= 0)
                && random.nextDouble() < strengthenChance;
        boolean infuse = infusionChance > 0 && LHWeaponStrengthenTool.canInfuseWeapon(stack) && GemTool.getInfusion(stack).isEmpty()
                && random.nextDouble() < infusionChance;

        ItemStack result = strengthen ? StrengthenGem.strengthenTo(stack, rollLevel(random, minLevel, maxLevel)) : stack;
        if (infuse) {
            var gems = BuiltInRegistries.ITEM.getTag(TagsRegistry.GEM).stream()
                    .flatMap(group -> group.stream()).map(Holder::value).map(Item::getDefaultInstance)
                    .filter(gem -> GemTool.getGemType(gem) != null).toList();
            if (!gems.isEmpty()) {
                ItemStack infused = AttributeGem.attributeStrengthen(result, gems.get(random.nextInt(gems.size())));
                if (!infused.isEmpty()) result = infused;
            }
        }
        return result;
    }

    static double chance(double base, float luck) {
        float finiteLuck = Float.isFinite(luck) ? luck : 0.0F;
        return Mth.clamp(base + LHWeaponStrengthenTool.getLuckBonus(2 * base, finiteLuck), 0.0, 1.0);
    }

    static int rollLevel(RandomSource random, int first, int second) {
        int size = Math.abs(first - second) + 1;
        int roll = random.nextInt(size * (size + 1) / 2);
        int level = Math.min(first, second);
        for (int weight = size; roll >= weight; weight--) {
            roll -= weight;
            level++;
        }
        return level;
    }
}
