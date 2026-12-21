package dev.lhkongyu.lhweaponstrengthen.items.gem;

import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig.Category;
import dev.lhkongyu.lhweaponstrengthen.registry.ItemsRegistry;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig.MAX_LEVEL;

public class StrengthenGem {
    private static final int[] COSTS = {1, 3, 5, 8};
    private static final ResourceLocation SPELL_POWER = new ResourceLocation("irons_spellbooks:spell_power");
    private static final ResourceLocation ARS_DAMAGE = new ResourceLocation("ars_nouveau:ars_nouveau.perk.spell_damage");

    public static ItemStack strengthen(ItemStack stack) {
        CompoundTag tag = stack.getTagElement("lh_gem");
        return strengthenTo(stack, tag == null ? 1 : tag.getInt("strengthen_lv") + 1);
    }

    public static ItemStack strengthenTo(ItemStack stack, int targetLevel) {
        CompoundTag tag = stack.getTagElement("lh_gem");
        int current = tag == null ? 0 : Math.max(0, tag.getInt("strengthen_lv"));
        if (targetLevel <= current || targetLevel > MAX_LEVEL) return stack;

        ItemStack out = stack.copy();
        CompoundTag upgraded = out.getOrCreateTagElement("lh_gem");
        // 先去掉旧版写入的耐久上限，用物品自身的耐久作为基数。逐级和直接强化只在最后取整一次。
        upgraded.remove("max_durability");
        int base = out.getMaxDamage();
        Category type = durabilityCategory(stack);
        if (base > 0 && type != null) {
            double multiplier = 1;
            for (int lv = 1; lv <= targetLevel; lv++) {
                multiplier += StrengthenConfig.level(type, lv).durabilityBonus();
            }
            int maximum = (int) Math.min(Integer.MAX_VALUE, Math.round(base * multiplier));
            upgraded.putInt("max_durability", maximum);
            // 旧版叠乘后的上限可能高于新值，换算磨损比例避免升级后直接损坏。
            int previous = stack.getMaxDamage();
            if (previous > maximum) {
                out.setDamageValue((int) ((long) stack.getDamageValue() * maximum / previous));
            }
        }
        upgraded.putInt("strengthen_lv", targetLevel);
        return out;
    }

    private static Category durabilityCategory(ItemStack stack) {
        if (LHWeaponStrengthenTool.itemIsWeapons(stack)) return Category.MELEE;
        if (LHWeaponStrengthenTool.itemIsRangedWeapons(stack)) return Category.RANGED;
        if (LHWeaponStrengthenTool.itemIsArmors(stack)) return Category.ARMOR;
        if (LHWeaponStrengthenTool.itemIsTool(stack)) return Category.TOOL;
        if (LHWeaponStrengthenTool.itemIsMagicStaff(stack)) return Category.MAGIC_STAFF;
        return null;
    }

    // 入参是强化前的等级，+24 到 +25 只需一颗核心。
    public static Integer getStrengthenGemCount(ItemStack material, int current) {
        if (current < 0 || current >= MAX_LEVEL) return null;
        var required = switch (current / COSTS.length) {
            case 0 -> ItemsRegistry.METEORIC_IRON_FRAGMENT;
            case 1 -> ItemsRegistry.METEORIC_IRON_BIG_FRAGMENT;
            case 2 -> ItemsRegistry.METEORIC_IRON_GRAVEL;
            case 3 -> ItemsRegistry.METEORIC_IRON_BLOCK;
            case 4 -> ItemsRegistry.METEORIC_IRON_GEM;
            case 5 -> ItemsRegistry.METEORITE_DISK;
            case 6 -> ItemsRegistry.METEORITE_CORE;
            default -> throw new IllegalStateException("Unknown upgrade material");
        };
        return material.is(required.get()) ? COSTS[current % COSTS.length] : null;
    }

    private record Key(Attribute attribute, Operation operation) {}

    // 仅合并本模组普通强化产生的数值，不改变原武器、粉末或其他模组的修饰符。
    private static void add(Map<Key, Double> bonuses, Attribute attribute, Operation operation, double value) {
        if (attribute != null && operation != null && Double.isFinite(value) && value != 0) {
            bonuses.merge(new Key(attribute, operation), value, Double::sum);
        }
    }

    public static void applyAttributes(ItemAttributeModifierEvent event, CompoundTag tag) {
        ItemStack stack = event.getItemStack();
        int level = Math.min(MAX_LEVEL, tag.getInt("strengthen_lv"));
        boolean armor = event.getSlotType().getType() == EquipmentSlot.Type.ARMOR;
        boolean melee = !armor && LHWeaponStrengthenTool.itemIsWeapons(stack);
        boolean ranged = !armor && LHWeaponStrengthenTool.itemIsRangedWeapons(stack);
        boolean tool = !armor && LHWeaponStrengthenTool.itemIsTool(stack);
        boolean staff = !armor && LHWeaponStrengthenTool.itemIsMagicStaff(stack);
        Map<Key, Double> bonuses = new LinkedHashMap<>();
        if (tag.contains("type")) {
            double attack = AttributeGem.setAttackType(stack);
            if (melee) add(bonuses, Attributes.ATTACK_DAMAGE, Operation.ADDITION, attack);
            if (ranged) add(bonuses, LHWeaponStrengthenAttributes.RANGED_DAMAGE, Operation.MULTIPLY_TOTAL, attack * 0.1);
        }
        Attribute spellPower = staff ? ForgeRegistries.ATTRIBUTES.getValue(SPELL_POWER) : null;
        Attribute arsDamage = staff ? ForgeRegistries.ATTRIBUTES.getValue(ARS_DAMAGE) : null;
        for (int lv = 1; lv <= level; lv++) {
            if (armor) {
                var row = StrengthenConfig.getArmor(lv);
                add(bonuses, Attributes.ARMOR, Operation.ADDITION, row.getArmor());
                add(bonuses, Attributes.ARMOR_TOUGHNESS, Operation.ADDITION, row.getArmor_toughness());
                addMilestones(bonuses, row);
            }
            if (melee) {
                var row = StrengthenConfig.getWeapon(lv);
                add(bonuses, Attributes.ATTACK_DAMAGE, Operation.ADDITION, row.getAttack());
                add(bonuses, Attributes.ATTACK_SPEED, Operation.ADDITION, row.getAttack_speed());
                addMilestones(bonuses, row);
            }
            if (ranged) {
                var row = StrengthenConfig.getRangedWeapon(lv);
                add(bonuses, LHWeaponStrengthenAttributes.RANGED_DAMAGE, Operation.MULTIPLY_TOTAL, row.getRanged_attack());
                addMilestones(bonuses, row);
            }
            if (tool) {
                var row = StrengthenConfig.getTool(lv);
                add(bonuses, LHWeaponStrengthenAttributes.MINING_SPEED, Operation.MULTIPLY_TOTAL, row.getMining_speed());
                addMilestones(bonuses, row);
            }
            if (staff) {
                var row = StrengthenConfig.getMagicStaff(lv);
                add(bonuses, spellPower, Operation.MULTIPLY_TOTAL, row.getMagic_damage());
                add(bonuses, arsDamage, Operation.ADDITION, row.getArsSpellDamage());
                addMilestones(bonuses, row);
            }
        }
        bonuses.forEach((key, amount) -> {
            if (amount == 0 || !Double.isFinite(amount)) return;
            String id = "lhweaponstrengthen/normal_strengthen/" + event.getSlotType().getName() + "/"
                    + ForgeRegistries.ATTRIBUTES.getKey(key.attribute()) + "/" + key.operation();
            UUID uuid = UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8));
            // 质变计算异常累积时需要排除强化攻速。
            String name = key.attribute() == Attributes.ATTACK_SPEED ? "lh_gem_attack_speed" : "lh_gem_strengthen";
            event.addModifier(key.attribute(), new AttributeModifier(uuid, name, amount, key.operation()));
        });
    }

    private static void addMilestones(Map<Key, Double> bonuses, StrengthenConfig.StrengthenLevel row) {
        for (var entry : row.extraAttributes()) {
            if (entry == null) continue;
            add(bonuses, LHWeaponStrengthenTool.stringConversionAttribute(entry.attribute_id()),
                    LHWeaponStrengthenTool.stringConversionOperation(entry.operation()), entry.value());
        }
    }
}
