package dev.lhkongyu.lhweaponstrengthen.items.dust;

import dev.lhkongyu.lhweaponstrengthen.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhweaponstrengthen.items.gem.AttributeGem;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.tool.GemTool;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import dev.lhkongyu.lhweaponstrengthen.tool.NameTool;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;

import java.util.UUID;
import java.util.function.Supplier;

public final class DustInfusion {
    public static final int DEFAULT_DURATION_SECONDS = 90;
    public static final double DEFAULT_MAGIC_DAMAGE = 3.0;
    public static final double DEFAULT_STATUS_BUILDUP = 28.0;
    public static final double DEFAULT_ATTACK_BONUS = 1.0;
    public static final double DEFAULT_RANGED_BONUS = 0.1;
    private static final UUID RANGED_BONUS_ID = UUID.fromString("6d3e30fa-2376-4bfc-a0ab-d0ad89e746fb");
    private static final UUID ATTACK_BONUS_ID = UUID.fromString("0665fb59-0794-42ed-842b-9a06416f5ed9");
    public static final double DEFAULT_MATCHING_GEM_BONUS_MULTIPLIER = 0.5;
    public static final String TAG = "lh_dust";
    private static final String PROJECTILE_TAG = "lhweaponstrengthen:projectile_dust";
    private static final UUID MODIFIER_ID = UUID.fromString("6b004e6c-3a03-4c0e-b3db-93a7dd247d54");

    private DustInfusion() {}

    public enum Type {
        FLAME(NameTool.FLAME, () -> LHWeaponStrengthenAttributes.FLAME_ATTRIBUTE_DAMAGE, false),
        LIGHTNING(NameTool.LIGHTNING, () -> LHWeaponStrengthenAttributes.LIGHTNING_ATTRIBUTE_DAMAGE, false),
        DARK(NameTool.DARK, () -> LHWeaponStrengthenAttributes.DARK_ATTRIBUTE_DAMAGE, false),
        BLOOD(NameTool.BLOOD, () -> LHWeaponStrengthenAttributes.ABNORMAL_BLEED_BUILDUP, true),
        POISON(NameTool.POISON, () -> LHWeaponStrengthenAttributes.ABNORMAL_POISON_BUILDUP, true),
        ICE(NameTool.ICE, () -> LHWeaponStrengthenAttributes.ABNORMAL_FROST_BUILDUP, true),
        HOLY(NameTool.HOLY, () -> LHWeaponStrengthenAttributes.HOLY_ATTRIBUTE_DAMAGE, false),
        SOUL(NameTool.SOUL, () -> LHWeaponStrengthenAttributes.SOUL_ATTRIBUTE_DAMAGE, false),
        BLACK_FLAME(NameTool.BLACK_FLAME, () -> LHWeaponStrengthenAttributes.BLACK_FLAME_ATTRIBUTE_DAMAGE, false),
        SAKURA(NameTool.SAKURA, () -> LHWeaponStrengthenAttributes.ABNORMAL_SAKURA_SLASH_BUILDUP, true);

        private final String gem;
        private final Supplier<Attribute> attribute;
        private final boolean buildup;

        Type(String gem, Supplier<Attribute> attribute, boolean buildup) {
            this.gem = gem;
            this.attribute = attribute;
            this.buildup = buildup;
        }

        public String gem() {
            return gem;
        }

        private static Type byGem(String gem) {
            return switch (gem) {
                case NameTool.FLAME -> FLAME;
                case NameTool.LIGHTNING -> LIGHTNING;
                case NameTool.DARK -> DARK;
                case NameTool.BLOOD -> BLOOD;
                case NameTool.POISON -> POISON;
                case NameTool.ICE -> ICE;
                case NameTool.HOLY -> HOLY;
                case NameTool.SOUL -> SOUL;
                case NameTool.BLACK_FLAME -> BLACK_FLAME;
                case NameTool.SAKURA -> SAKURA;
                default -> null;
            };
        }
    }

    public record Coating(Type type, long endTick, int durationTicks,
                          double matchingGemBonusMultiplier, boolean matchingGem,
                          double baseAmount, double baseAttack, double baseRanged) {
        // 武器 NBT 和投射物快照使用相同的粉末到期时间。
        public boolean permanent() {
            return endTick == Long.MAX_VALUE;
        }

        private boolean activeAt(long gameTime) {
            return permanent() || gameTime < endTick;
        }

        private double scaled(double value) {
            return matchingGem ? value * matchingGemBonusMultiplier : value;
        }

        private double amount() {
            return scaled(baseAmount);
        }

        public float remainingFraction(long gameTime, float partialTick) {
            if (permanent()) return 1.0F;
            double remaining = (double) endTick - gameTime - partialTick;
            return (float) Math.max(0.0, Math.min(1.0, remaining / durationTicks));
        }

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("type", type.gem());
            tag.putLong("end_tick", endTick);
            tag.putInt("duration_ticks", durationTicks);
            tag.putDouble("matching_gem_bonus_multiplier", matchingGemBonusMultiplier);
            tag.putDouble("base_amount", baseAmount);
            if (type.buildup) {
                tag.putDouble("base_attack", baseAttack);
                tag.putDouble("base_ranged", baseRanged);
            }
            if (matchingGem) tag.putBoolean("reduced", true);
            return tag;
        }

        private static Coating load(CompoundTag tag) {
            if (tag == null || !tag.contains("end_tick", Tag.TAG_LONG)) return null;
            Type type = Type.byGem(tag.getString("type"));
            if (type == null) return null;
            int durationTicks = tag.getInt("duration_ticks");
            long endTick = tag.getLong("end_tick");
            if (durationTicks <= 0 && endTick != Long.MAX_VALUE) durationTicks = DEFAULT_DURATION_SECONDS * 20;
            double matchingGemBonusMultiplier = tag.contains("matching_gem_bonus_multiplier", Tag.TAG_DOUBLE)
                    ? tag.getDouble("matching_gem_bonus_multiplier") : DEFAULT_MATCHING_GEM_BONUS_MULTIPLIER;
            double amount = tag.contains("base_amount", Tag.TAG_DOUBLE) ? tag.getDouble("base_amount")
                    : (type.buildup ? DEFAULT_STATUS_BUILDUP : DEFAULT_MAGIC_DAMAGE);
            double attack = tag.contains("base_attack", Tag.TAG_DOUBLE) ? tag.getDouble("base_attack")
                    : (type.buildup ? DEFAULT_ATTACK_BONUS : 0.0);
            return new Coating(type, endTick, durationTicks, matchingGemBonusMultiplier,
                    tag.getBoolean("reduced"), amount, attack, tag.getDouble("base_ranged"));
        }
    }

    static boolean canApply(ItemStack weapon, Type type, long gameTime) {
        if (weapon.isEmpty() || !LHWeaponStrengthenTool.canInfuseWeapon(weapon) || !matchesGem(weapon, type)) {
            return false;
        }
        Coating current = getActive(weapon, gameTime);
        return current == null || current.type() != type;
    }

    public static ItemStack coatSpawnWeapon(ItemStack weapon, RandomSource random, long gameTime) {
        if (getActive(weapon, gameTime) != null) return weapon;
        String gem = GemTool.getInfusion(weapon);
        Type type = gem.isEmpty() ? net.minecraft.Util.getRandom(Type.values(), random) : Type.byGem(gem);
        if (type == null || !canApply(weapon, type, gameTime)) return weapon;
        ItemStack coated = weapon.copy();
        writeCoating(coated, type, Long.MAX_VALUE, 0);
        return coated;
    }

    static void apply(ItemStack weapon, Type type, long gameTime) {
        int durationTicks = LHWeaponStrengthenConfig.COMMON.POWDER_DURATION_SECONDS.get() * 20;
        writeCoating(weapon, type, gameTime + durationTicks, durationTicks);
    }

    private static void writeCoating(ItemStack weapon, Type type, long endTick, int durationTicks) {
        var config = LHWeaponStrengthenConfig.COMMON;
        double matchingGemBonusMultiplier = config.POWDER_MATCHING_GEM_BONUS_MULTIPLIER.get();
        // 武器、客户端提示和已发射的投射物使用同一组粉末加成数值。
        double amount = type.buildup ? config.POWDER_STATUS_BUILDUP.get() : config.POWDER_MAGIC_DAMAGE.get();
        double attack = type.buildup && LHWeaponStrengthenTool.itemIsWeapons(weapon)
                ? config.POWDER_ATTACK_BONUS.get() : 0.0;
        double ranged = type.buildup && LHWeaponStrengthenTool.itemIsRangedWeapons(weapon)
                ? config.POWDER_RANGED_BONUS.get() : 0.0;
        weapon.addTagElement(TAG, new Coating(type, endTick, durationTicks,
                matchingGemBonusMultiplier, false, amount, attack, ranged).save());
    }

    private static boolean matchesGem(ItemStack weapon, Type type) {
        String gem = GemTool.getInfusion(weapon);
        return gem.isEmpty() || gem.equals(type.gem());
    }

    private static Coating getWeaponCoating(ItemStack weapon) {
        CompoundTag tag = weapon.getTagElement(TAG);
        if (tag != null && LHWeaponStrengthenTool.itemIsMagicStaff(weapon)) return null;
        Coating coating = Coating.load(tag);
        if (coating == null) return null;

        String gem = GemTool.getInfusion(weapon);
        if (!gem.isEmpty() && !gem.equals(coating.type().gem())) return null;
        boolean matchingGem = !gem.isEmpty() && !GemTool.hasFixedInfusion(weapon);
        double attack = coating.baseAttack();
        double ranged = coating.baseRanged();
        // 旧版未区分近战和远程加成，弓也会获得近战攻击力。
        if (coating.type().buildup && !tag.contains("base_ranged")) {
            if (!LHWeaponStrengthenTool.itemIsWeapons(weapon)) attack = 0;
            if (LHWeaponStrengthenTool.itemIsRangedWeapons(weapon)) ranged = DEFAULT_RANGED_BONUS;
        }
        return new Coating(coating.type(), coating.endTick(), coating.durationTicks(),
                coating.matchingGemBonusMultiplier(), matchingGem, coating.baseAmount(), attack, ranged);
    }

    public static boolean hasPermanentCoating(ItemStack weapon) {
        CompoundTag tag = weapon.getTagElement(TAG);
        return tag != null && tag.getLong("end_tick") == Long.MAX_VALUE;
    }

    public static Coating getActive(ItemStack weapon, long gameTime) {
        Coating coating = getWeaponCoating(weapon);
        return coating != null && coating.activeAt(gameTime) ? coating : null;
    }

    public static void removeExpired(ItemStack weapon, long gameTime) {
        if (weapon.getTagElement(TAG) != null && getActive(weapon, gameTime) == null) {
            weapon.removeTagKey(TAG);
        }
    }

    public static void addModifier(ItemAttributeModifierEvent event) {
        Coating coating = getWeaponCoating(event.getItemStack());
        if (coating == null) return;
        // 粉末到期时，装备更新逻辑需要从旧物品标签中找到并移除对应的属性修饰符。
        Type type = coating.type();
        if (coating.amount() > 0) {
            event.addModifier(type.attribute.get(), new AttributeModifier(MODIFIER_ID,
                    "lh_dust_" + type.gem(), coating.amount(), AttributeModifier.Operation.ADDITION));
        }
        double attack = coating.scaled(coating.baseAttack());
        if (type.buildup && attack > 0) {
            event.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(ATTACK_BONUS_ID,
                    "lh_dust_attack", attack, AttributeModifier.Operation.ADDITION));
        }
        double ranged = coating.scaled(coating.baseRanged());
        if (type.buildup && ranged > 0) {
            event.addModifier(LHWeaponStrengthenAttributes.RANGED_DAMAGE, new AttributeModifier(RANGED_BONUS_ID,
                    "lh_dust_ranged", ranged, AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    // 仅将当前手持武器的粉末倍率替换为射手发射时的倍率。
    public static double rangedAdjustment(Player player, Entity directEntity) {
        if (!(directEntity instanceof Projectile shot)
                || !shot.getPersistentData().contains(PROJECTILE_TAG, Tag.TAG_COMPOUND)) return 0;
        var instance = player.getAttribute(LHWeaponStrengthenAttributes.RANGED_DAMAGE);
        var held = instance == null ? null : instance.getModifier(RANGED_BONUS_ID);
        Coating launched = getAttackCoating(player, shot);
        double bonus = launched == null ? 0 : launched.scaled(launched.baseRanged());
        return bonus - (held == null ? 0 : held.getAmount());
    }

    public static void snapshotProjectile(Projectile projectile, Coating coating) {
        // 空快照表示发射时没有涂抹粉末，避免误用射手当前武器的效果。
        projectile.getPersistentData().put(PROJECTILE_TAG, coating == null ? new CompoundTag() : coating.save());
    }

    public static Coating getAttackCoating(LivingEntity attacker, Entity directEntity) {
        long gameTime = attacker.level().getGameTime();
        if (directEntity instanceof Projectile projectile
                && projectile.getPersistentData().contains(PROJECTILE_TAG, Tag.TAG_COMPOUND)) {
            Coating launched = Coating.load(projectile.getPersistentData().getCompound(PROJECTILE_TAG));
            return launched != null && launched.activeAt(gameTime) ? launched : null;
        }
        return getActive(attacker.getMainHandItem(), gameTime);
    }

    public static double attackAttribute(LivingEntity attacker, Attribute attribute, Coating coating) {
        var instance = attacker.getAttribute(attribute);
        double gemBonus = 0;
        if (!(attacker instanceof Player)) {
            // 生物刚换装时，主手宝石修饰符可能还没有写入实体属性。
            ItemStack weapon = attacker.getMainHandItem();
            Type gem = Type.byGem(GemTool.getInfusion(weapon));
            if (gem != null && gem.attribute.get() == attribute && !GemTool.hasFixedInfusion(weapon)
                    && (instance == null || (instance.getModifier(AttributeGem.DAMAGE_MODIFIER_ID) == null
                    && instance.getModifier(AttributeGem.BUILDUP_MODIFIER_ID) == null))) {
                for (AttributeModifier modifier : weapon.getAttributeModifiers(EquipmentSlot.MAINHAND).get(attribute)) {
                    if (modifier.getId().equals(AttributeGem.DAMAGE_MODIFIER_ID)
                            || modifier.getId().equals(AttributeGem.BUILDUP_MODIFIER_ID)) {
                        gemBonus = modifier.getAmount();
                        break;
                    }
                }
            }
        }
        if (instance == null) return gemBonus;
        var heldModifier = instance.getModifier(MODIFIER_ID);
        double actualBonus = coating != null && coating.type().attribute.get() == attribute ? coating.amount() : 0;
        double adjustment = gemBonus + actualBonus - (heldModifier == null ? 0 : heldModifier.getAmount());
        return adjustment == 0 ? instance.getValue()
                : ((AttributeInstanceAccess) instance).lh_miracle_road$computeIncreasedValueForInitial(adjustment);
    }
}
