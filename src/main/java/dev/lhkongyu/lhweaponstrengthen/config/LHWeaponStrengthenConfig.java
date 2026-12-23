package dev.lhkongyu.lhweaponstrengthen.config;

import dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig;
import com.google.common.collect.Lists;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalTool;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.List;

public class LHWeaponStrengthenConfig {

    public enum AbnormalHudAnchor { TOP_RIGHT, TOP, CROSSHAIR, LEFT, RIGHT }
    public enum SoulHudAnchor {
        TOP_LEFT, TOP_CENTER, TOP_RIGHT,
        CENTER_LEFT, CENTER, CENTER_RIGHT,
        BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT
    }

    public static class Client {
        public final ForgeConfigSpec.BooleanValue ABNORMAL_HUD_ENABLED;
        public final ForgeConfigSpec.EnumValue<AbnormalHudAnchor> ABNORMAL_HUD_ANCHOR;
        public final ForgeConfigSpec.IntValue ABNORMAL_HUD_OFFSET_X;
        public final ForgeConfigSpec.IntValue ABNORMAL_HUD_OFFSET_Y;
        public final ForgeConfigSpec.BooleanValue PLAYER_ABNORMAL_HUD_ENABLED;
        public final ForgeConfigSpec.IntValue PLAYER_ABNORMAL_HUD_OFFSET_X;
        public final ForgeConfigSpec.IntValue PLAYER_ABNORMAL_HUD_OFFSET_Y;

        private Client(ForgeConfigSpec.Builder builder) {
            builder.push("abnormal_hud");
            ABNORMAL_HUD_ENABLED = builder.comment("Show the aimed target's abnormal buildup HUD.")
                    .define("enabled", true);
            ABNORMAL_HUD_ANCHOR = builder.comment("Place the HUD at the top right, top center, near the crosshair, or on either edge.")
                    .defineEnum("anchor", AbnormalHudAnchor.TOP_RIGHT);
            ABNORMAL_HUD_OFFSET_X = builder.comment("Horizontal offset in GUI pixels; positive moves right.")
                    .defineInRange("offset_x", 0, -2048, 2048);
            ABNORMAL_HUD_OFFSET_Y = builder.comment("Vertical offset in GUI pixels; positive moves down.")
                    .defineInRange("offset_y", 0, -2048, 2048);
            builder.pop();

            builder.push("player_abnormal_hud");
            PLAYER_ABNORMAL_HUD_ENABLED = builder.comment("Show your own buildup, active status icons and trigger messages.")
                    .define("enabled", true);
            PLAYER_ABNORMAL_HUD_OFFSET_X = builder.comment("Horizontal offset of your status bar in GUI pixels.")
                    .defineInRange("offset_x", 0, -2048, 2048);
            PLAYER_ABNORMAL_HUD_OFFSET_Y = builder.comment("Vertical offset of your status bar in GUI pixels.")
                    .defineInRange("offset_y", 0, -2048, 2048);
            builder.pop();

        }
    }

    public static class Common {

        public final ForgeConfigSpec.BooleanValue AUTO_SWITCH_SOULS;
        public final ForgeConfigSpec.BooleanValue ENABLE_BLADE_TRAIL_PARTICLES;
        public final ForgeConfigSpec.BooleanValue ENABLE_WEAPON_COATING_PARTICLES;
        public final ForgeConfigSpec.BooleanValue ENABLE_LOOT_EQUIPMENT_UPGRADES;
        public final ForgeConfigSpec.BooleanValue ENABLE_LOOT_STRENGTHEN;
        public final ForgeConfigSpec.BooleanValue ENABLE_LOOT_INFUSION;
        public final ForgeConfigSpec.DoubleValue LOOT_WEAPON_STRENGTHEN_CHANCE;
        public final ForgeConfigSpec.DoubleValue LOOT_EQUIPMENT_STRENGTHEN_CHANCE;
        public final ForgeConfigSpec.DoubleValue LOOT_INFUSION_CHANCE;
        public final ForgeConfigSpec.IntValue LOOT_STRENGTHEN_MIN;
        public final ForgeConfigSpec.IntValue LOOT_STRENGTHEN_MAX;

        public final ForgeConfigSpec.BooleanValue ENABLE_MOB_WEAPON_STRENGTHEN;
        public final ForgeConfigSpec.BooleanValue ENABLE_MOB_WEAPON_INFUSION;
        public final ForgeConfigSpec.DoubleValue MOB_WEAPON_STRENGTHEN_CHANCE;
        public final ForgeConfigSpec.DoubleValue MOB_WEAPON_INFUSION_CHANCE;
        public final ForgeConfigSpec.BooleanValue ENABLE_MOB_WEAPON_POWDER;
        public final ForgeConfigSpec.DoubleValue MOB_WEAPON_POWDER_CHANCE;
        public final ForgeConfigSpec.IntValue MOB_STRENGTHEN_MIN;
        public final ForgeConfigSpec.IntValue MOB_STRENGTHEN_MAX;


//        public final ForgeConfigSpec.DoubleValue EMPIRICAL_BASE_MULTIPLIER;

        public final ForgeConfigSpec.DoubleValue COMMON_POWDER_CHANCE;
        public final ForgeConfigSpec.DoubleValue COMMON_GEM_CHANCE;
        public final ForgeConfigSpec.DoubleValue METEORIC_FRAGMENT_CHANCE;

        public final ForgeConfigSpec.DoubleValue IRONS_FIRE_BUILDUP_MULTIPLIER;
        public final ForgeConfigSpec.DoubleValue IRONS_ICE_BUILDUP_MULTIPLIER;
        public final ForgeConfigSpec.DoubleValue IRONS_NATURE_BUILDUP_MULTIPLIER;
        public final ForgeConfigSpec.DoubleValue IRONS_BLOOD_BUILDUP_MULTIPLIER;

        public final ForgeConfigSpec.DoubleValue BLEED_BASE_DAMAGE;
        public final ForgeConfigSpec.DoubleValue BLEED_MAX_HEALTH_FACTOR;
        public final ForgeConfigSpec.DoubleValue BLEED_CURRENT_HEALTH_FACTOR;
        public final ForgeConfigSpec.DoubleValue BLEED_CURRENT_HEALTH_DAMAGE_CAP;
        public final ForgeConfigSpec.DoubleValue FROST_BASE_DAMAGE;
        public final ForgeConfigSpec.DoubleValue FROST_MAX_HEALTH_FACTOR;
        public final ForgeConfigSpec.DoubleValue BURN_DAMAGE_PER_PULSE;
        public final ForgeConfigSpec.DoubleValue POISON_BASE_DAMAGE_PER_PULSE;
        public final ForgeConfigSpec.DoubleValue POISON_MAX_HEALTH_FACTOR;
        public final ForgeConfigSpec.DoubleValue SAKURA_SLASH_BASE_DAMAGE_PER_PULSE;
        public final ForgeConfigSpec.DoubleValue SAKURA_SLASH_ATTACK_DAMAGE_FACTOR;
        public final ForgeConfigSpec.DoubleValue BLACK_FLAME_BASE_DAMAGE_PER_PULSE;
        public final ForgeConfigSpec.DoubleValue BLACK_FLAME_MAX_HEALTH_FACTOR;

        public final ForgeConfigSpec.IntValue POWDER_DURATION_SECONDS;
        public final ForgeConfigSpec.DoubleValue POWDER_MAGIC_DAMAGE;
        public final ForgeConfigSpec.DoubleValue POWDER_STATUS_BUILDUP;
        public final ForgeConfigSpec.DoubleValue POWDER_ATTACK_BONUS;
        public final ForgeConfigSpec.DoubleValue POWDER_RANGED_BONUS;
        public final ForgeConfigSpec.DoubleValue POWDER_MATCHING_GEM_BONUS_MULTIPLIER;

        public final ForgeConfigSpec.DoubleValue HOLY_STRIKE_DAMAGE_MULTIPLIER;
        public final ForgeConfigSpec.DoubleValue LIGHTNING_BOLT_BASE_CHANCE;
        public final ForgeConfigSpec.DoubleValue LIGHTNING_BOLT_DAMAGE_MULTIPLIER;
        public final ForgeConfigSpec.DoubleValue LIGHTNING_ARMOR_BONUS_PER_POINT;
        public final ForgeConfigSpec.DoubleValue LIGHTNING_ARMOR_BONUS_CAP;
        public final ForgeConfigSpec.DoubleValue DARK_CURRENT_HEALTH_BONUS_FACTOR;
        public final ForgeConfigSpec.DoubleValue SOUL_PLAYER_BONUS_PER_LEVEL;
        public final ForgeConfigSpec.DoubleValue SOUL_PLAYER_BONUS_PER_SOUL;
        public final ForgeConfigSpec.DoubleValue SOUL_NON_PLAYER_BONUS_PER_SOUL;
        public final ForgeConfigSpec.DoubleValue SOUL_NON_PLAYER_BONUS_CAP;

        public Common(ForgeConfigSpec.Builder builder) {
            builder.push("base");
            AUTO_SWITCH_SOULS = builder.comment("Use souls at the weapon podium when LH Miracle Road is installed. Disable to always use experience levels.")
                    .define("auto_switch_souls", true);
            ENABLE_BLADE_TRAIL_PARTICLES = builder.comment("Show infusion particles along Epic Fight weapon trails.")
                    .define("enable_blade_trail_particles", true);
            ENABLE_WEAPON_COATING_PARTICLES = builder.comment("Show particles attached to held weapons with active powder coatings.")
                    .define("enable_weapon_coating_particles", true);
            builder.pop();

            builder.push("loot_equipment");
            ENABLE_LOOT_EQUIPMENT_UPGRADES = builder.comment("Master switch for random bonuses, strengthening and gem infusions in chests and loot bags. Existing items are unaffected.")
                    .define("enable_loot_equipment_upgrades", true);
            ENABLE_LOOT_STRENGTHEN = builder.comment("Roll strengthening on loot.")
                    .define("enable_loot_strengthen", true);
            ENABLE_LOOT_INFUSION = builder.comment("Roll gem infusions on loot.")
                    .define("enable_loot_infusion", true);
            LOOT_WEAPON_STRENGTHEN_CHANCE = builder.comment("Base weapon strengthening chance before luck (0 to 1).")
                    .defineInRange("loot_weapon_strengthen_chance", 0.15, 0.0, 1.0);
            LOOT_EQUIPMENT_STRENGTHEN_CHANCE = builder.comment("Base equipment strengthening chance before luck (0 to 1).")
                    .defineInRange("loot_equipment_strengthen_chance", 0.10, 0.0, 1.0);
            LOOT_INFUSION_CHANCE = builder.comment("Base gem infusion chance before luck (0 to 1).")
                    .defineInRange("loot_infusion_chance", 0.06, 0.0, 1.0);
            LOOT_STRENGTHEN_MIN = builder.comment("Minimum loot strengthening level.")
                    .defineInRange("loot_strengthen_min", 1, 1, StrengthenConfig.MAX_LEVEL);
            LOOT_STRENGTHEN_MAX = builder.comment("Maximum loot strengthening level.")
                    .defineInRange("loot_strengthen_max", 9, 1, StrengthenConfig.MAX_LEVEL);
            builder.pop();

            builder.comment("Independent rolls for each weapon carried by a newly spawned mob.")
                    .push("mob_equipment");
            ENABLE_MOB_WEAPON_STRENGTHEN = builder.comment("Allow mob weapons to spawn strengthened.")
                    .define("enable_mob_weapon_strengthen", true);
            MOB_WEAPON_STRENGTHEN_CHANCE = builder.comment("Strengthening chance per weapon (0 to 1).")
                    .defineInRange("mob_weapon_strengthen_chance", 0.20, 0.0, 1.0);
            MOB_STRENGTHEN_MIN = builder.comment("Minimum strengthening level for mob weapons.")
                    .defineInRange("mob_strengthen_min", 1, 1, StrengthenConfig.MAX_LEVEL);
            MOB_STRENGTHEN_MAX = builder.comment("Maximum strengthening level for mob weapons.")
                    .defineInRange("mob_strengthen_max", 9, 1, StrengthenConfig.MAX_LEVEL);
            ENABLE_MOB_WEAPON_INFUSION = builder.comment("Allow mob weapons to spawn with a gem infusion.")
                    .define("enable_mob_weapon_infusion", true);
            MOB_WEAPON_INFUSION_CHANCE = builder.comment("Gem infusion chance per weapon (0 to 1).")
                    .defineInRange("mob_weapon_infusion_chance", 0.15, 0.0, 1.0);
            ENABLE_MOB_WEAPON_POWDER = builder.comment("Allow mob weapons to spawn with a permanent powder coating.")
                    .define("enable_mob_weapon_powder", true);
            MOB_WEAPON_POWDER_CHANCE = builder.comment("Independent powder chance per spawn weapon (0 to 1).")
                    .defineInRange("mob_weapon_powder_chance", 0.10, 0.0, 1.0);
            builder.pop();

            builder.push("items loot probability");
            builder.comment("Chance to draw one common curio per chest loot table. Creed Talisman has weight 5, all others 10. Defaults to 0.02 (2%).");
            COMMON_POWDER_CHANCE = builder.comment("Chance to draw 1 to 3 powders per chest loot table. Black flame has weight 5, all others 10. Defaults to 0.04 (4%).")
                    .defineInRange("common_powder_chance", 0.04, 0.0, 1.0);
            COMMON_GEM_CHANCE = builder.comment("Chance per chest loot table to draw one of ten equally weighted gems. Defaults to 0.0025 (0.25%).")
                    .defineInRange("common_gem_chance", 0.0025, 0.0, 1.0);
            METEORIC_FRAGMENT_CHANCE = builder.comment("Chest chance for 1-3 weighted normal upgrade stone rolls (tiers 1-6, weights 50/25/15/8/4/2).")
                    .defineInRange("meteoric_fragment_chance", 0.01, 0.0, 1.0);
            builder.pop();

            builder.comment("Iron's Spells 'n Spellbooks damage-to-buildup multipliers. Set a multiplier to 0 to disable that buildup.")
                    .push("irons_spellbooks");
            IRONS_FIRE_BUILDUP_MULTIPLIER = builder.comment("Fire spell damage to burn buildup.")
                    .defineInRange("fire_buildup_multiplier", 1.5, 0.0, 100.0);
            IRONS_ICE_BUILDUP_MULTIPLIER = builder.comment("Ice spell damage to frost buildup.")
                    .defineInRange("ice_buildup_multiplier", 2.5, 0.0, 100.0);
            IRONS_NATURE_BUILDUP_MULTIPLIER = builder.comment("Nature spell damage to poison buildup.")
                    .defineInRange("nature_buildup_multiplier", 2.5, 0.0, 100.0);
            IRONS_BLOOD_BUILDUP_MULTIPLIER = builder.comment("Blood spell damage to bleed buildup.")
                    .defineInRange("blood_buildup_multiplier", 2.5, 0.0, 100.0);
            builder.pop();

            builder.comment("Abnormal status damage. Multipliers are decimal fractions, so 0.055 means 5.5%.")
                    .push("abnormal_damage");
            BLEED_BASE_DAMAGE = builder.comment("Flat damage when bleed triggers.")
                    .defineInRange("bleed_base_damage", AbnormalTool.DEFAULT_BLEED_BASE_DAMAGE, 0.0, Float.MAX_VALUE);
            BLEED_MAX_HEALTH_FACTOR = builder.comment("Fraction of the target's maximum health added to bleed damage.")
                    .defineInRange("bleed_max_health_factor", AbnormalTool.DEFAULT_BLEED_MAX_HEALTH_FACTOR, 0.0, Float.MAX_VALUE);
            BLEED_CURRENT_HEALTH_FACTOR = builder.comment("Fraction of the target's current health added to bleed damage, subject to the cap below.")
                    .defineInRange("bleed_current_health_factor", AbnormalTool.DEFAULT_BLEED_CURRENT_HEALTH_FACTOR, 0.0, Float.MAX_VALUE);
            BLEED_CURRENT_HEALTH_DAMAGE_CAP = builder.comment("Maximum damage from the current-health term of bleed.")
                    .defineInRange("bleed_current_health_damage_cap", AbnormalTool.DEFAULT_BLEED_CURRENT_HEALTH_DAMAGE_CAP, 0.0, Float.MAX_VALUE);
            FROST_BASE_DAMAGE = builder.comment("Flat damage when frost triggers.")
                    .defineInRange("frost_base_damage", AbnormalTool.DEFAULT_FROST_BASE_DAMAGE, 0.0, Float.MAX_VALUE);
            FROST_MAX_HEALTH_FACTOR = builder.comment("Fraction of the target's maximum health added to frost damage.")
                    .defineInRange("frost_max_health_factor", AbnormalTool.DEFAULT_FROST_MAX_HEALTH_FACTOR, 0.0, Float.MAX_VALUE);
            BURN_DAMAGE_PER_PULSE = builder.comment("Base damage per burn pulse before adding 10% of the attacker's flame damage.")
                    .defineInRange("burn_damage_per_pulse", AbnormalTool.DEFAULT_BURN_DAMAGE_PER_PULSE, 0.0, Float.MAX_VALUE);
            POISON_BASE_DAMAGE_PER_PULSE = builder.comment("Flat damage per poison pulse.")
                    .defineInRange("poison_base_damage_per_pulse", AbnormalTool.DEFAULT_POISON_BASE_DAMAGE_PER_PULSE, 0.0, Float.MAX_VALUE);
            POISON_MAX_HEALTH_FACTOR = builder.comment("Fraction of the target's maximum health added to each poison pulse.")
                    .defineInRange("poison_max_health_factor", AbnormalTool.DEFAULT_POISON_MAX_HEALTH_FACTOR, 0.0, Float.MAX_VALUE);
            SAKURA_SLASH_BASE_DAMAGE_PER_PULSE = builder.comment("Flat damage per sakura slash pulse.")
                    .defineInRange("sakura_slash_base_damage_per_pulse", AbnormalTool.DEFAULT_SAKURA_SLASH_BASE_DAMAGE_PER_PULSE, 0.0, Float.MAX_VALUE);
            SAKURA_SLASH_ATTACK_DAMAGE_FACTOR = builder.comment("Fraction of the attacker's attack damage added to each sakura slash pulse.")
                    .defineInRange("sakura_slash_attack_damage_factor", AbnormalTool.DEFAULT_SAKURA_SLASH_ATTACK_DAMAGE_FACTOR, 0.0, Float.MAX_VALUE);
            BLACK_FLAME_BASE_DAMAGE_PER_PULSE = builder.comment("Flat damage per black flame pulse.")
                    .defineInRange("black_flame_base_damage_per_pulse", AbnormalTool.DEFAULT_BLACK_FLAME_BASE_DAMAGE_PER_PULSE, 0.0, Float.MAX_VALUE);
            BLACK_FLAME_MAX_HEALTH_FACTOR = builder.comment("Fraction of the target's maximum health added to each black flame pulse.")
                    .defineInRange("black_flame_max_health_factor", AbnormalTool.DEFAULT_BLACK_FLAME_MAX_HEALTH_FACTOR, 0.0, Float.MAX_VALUE);
            builder.pop();

            builder.push("weapon_powder");
            POWDER_DURATION_SECONDS = builder.comment("Player-applied powder duration in seconds. Mob spawn coatings are permanent.")
                    .defineInRange("duration_seconds", DustInfusion.DEFAULT_DURATION_SECONDS, 1, Integer.MAX_VALUE / 20);
            POWDER_MAGIC_DAMAGE = builder.comment("Bonus elemental damage from damage powders.")
                    .defineInRange("powder_magic_damage", DustInfusion.DEFAULT_MAGIC_DAMAGE, 0.0, Float.MAX_VALUE);
            POWDER_STATUS_BUILDUP = builder.comment("Status buildup from ice, blood, poison and sakura powders.")
                    .defineInRange("powder_status_buildup", DustInfusion.DEFAULT_STATUS_BUILDUP, 0.0, Float.MAX_VALUE);
            POWDER_ATTACK_BONUS = builder.comment("Extra melee attack damage from ice, blood, poison and sakura powders only.")
                    .defineInRange("powder_attack_bonus", DustInfusion.DEFAULT_ATTACK_BONUS, 0.0, Float.MAX_VALUE);
            POWDER_RANGED_BONUS = builder.comment("Ranged damage bonus from ice, blood, poison and sakura powders. 0.1 means 10%.")
                    .defineInRange("powder_ranged_bonus", DustInfusion.DEFAULT_RANGED_BONUS, 0.0, Float.MAX_VALUE);
            POWDER_MATCHING_GEM_BONUS_MULTIPLIER = builder.comment("Fraction of the powder's usual bonus applied to weapons upgraded with a matching gem. 0.5 means 50%.")
                    .defineInRange("matching_gem_bonus_multiplier", DustInfusion.DEFAULT_MATCHING_GEM_BONUS_MULTIPLIER, 0.0, Float.MAX_VALUE);
            builder.pop();

            builder.push("elemental_damage");
            HOLY_STRIKE_DAMAGE_MULTIPLIER = builder.comment("Multiplier applied to the attacker's holy damage attribute to determine Holy Strike base damage. 0.25 means one quarter.")
                    .defineInRange("holy_strike_damage_multiplier", 0.25, 0.0, Float.MAX_VALUE);
            LIGHTNING_BOLT_BASE_CHANCE = builder.comment("Base bolt chance on lightning damage. Defaults to 0.10 (10%). Each luck point adds 1.5 percentage points for the first 10 points, then half as much every 10 points.")
                    .defineInRange("lightning_bolt_base_chance", 0.10, 0.0, 1.0);
            LIGHTNING_BOLT_DAMAGE_MULTIPLIER = builder.comment("Multiplier applied to the attacker's lightning damage attribute to determine bolt base damage.")
                    .defineInRange("lightning_bolt_damage_multiplier", 1.5, 0.0, Float.MAX_VALUE);
            LIGHTNING_ARMOR_BONUS_PER_POINT = builder.comment("Extra lightning damage as a fraction of base damage per whole point of the target's armor. Applies to lightning damage and triggered bolts.")
                    .defineInRange("lightning_armor_bonus_per_point", 0.01, 0.0, Float.MAX_VALUE);
            LIGHTNING_ARMOR_BONUS_CAP = builder.comment("Maximum extra lightning damage from armor as a multiplier of base damage. 1.0 caps the bonus at one additional base hit.")
                    .defineInRange("lightning_armor_bonus_cap", 100.0, 0.0, Float.MAX_VALUE);
            DARK_CURRENT_HEALTH_BONUS_FACTOR = builder.comment("Fraction of the target's current health added to dark damage. 0.04 means four percent.")
                    .defineInRange("dark_current_health_bonus_factor", 0.025, 0.0, Float.MAX_VALUE);
            SOUL_PLAYER_BONUS_PER_LEVEL = builder.comment("Extra soul damage per vanilla experience level without LH Miracle Road. 0.002 means 0.2% per level.")
                    .defineInRange("soul_player_bonus_per_level", 0.002, 0.0, Float.MAX_VALUE);
            SOUL_PLAYER_BONUS_PER_SOUL = builder.comment("Extra soul damage as a fraction of base damage per soul held by the attacking player.")
                    .defineInRange("soul_player_bonus_per_soul", 0.0000002, 0.0, Float.MAX_VALUE);
            SOUL_NON_PLAYER_BONUS_PER_SOUL = builder.comment("Extra soul damage as a fraction of base damage per estimated soul reward of the target when the attacker is not a player.")
                    .defineInRange("soul_non_player_bonus_per_soul", 0.000005, 0.0, Float.MAX_VALUE);
            SOUL_NON_PLAYER_BONUS_CAP = builder.comment("Maximum extra soul damage for non-player attacks as a multiplier of base damage. 1.0 caps the bonus at one additional base hit.")
                    .defineInRange("soul_non_player_bonus_cap", 100.0, 0.0, Float.MAX_VALUE);

            builder.pop();
        }

        private static List<String> initLiegeMobList(){
            List<String> liegeMobList = Lists.newArrayList();
            liegeMobList.add("wither");
            liegeMobList.add("ender_dragon");
            liegeMobList.add("dead_king");
            return liegeMobList;
        }

        private static List<String> initSpecialEliteMobList(){
            List<String> specialEliteMobList = Lists.newArrayList();
            specialEliteMobList.add("warden");
            return specialEliteMobList;
        }

        private static List<String> initEliteMobList(){
            List<String> eliteMobList = Lists.newArrayList();
            eliteMobList.add("piglin_brute");
            eliteMobList.add("evoker");
            eliteMobList.add("elder_guardian");
            eliteMobList.add("ravager");
            eliteMobList.add("cryomancer");
            eliteMobList.add("pyromancer");
            eliteMobList.add("priest");
            eliteMobList.add("archevoker");
            eliteMobList.add("apothecarist");
            eliteMobList.add("keeper");
            return eliteMobList;
        }

        private static List<String> initOrdinaryMobList(){
            List<String> ordinaryMobList = Lists.newArrayList();
            ordinaryMobList.add("zombie");
            ordinaryMobList.add("zombie_villager");
            ordinaryMobList.add("zombified_piglin");
            ordinaryMobList.add("skeleton");
            ordinaryMobList.add("wither_skeleton");
            ordinaryMobList.add("stray");
            ordinaryMobList.add("drowned");
            ordinaryMobList.add("witch");
            ordinaryMobList.add("husk");
            ordinaryMobList.add("guardian");
            ordinaryMobList.add("spider");
            ordinaryMobList.add("cave_spider");
            ordinaryMobList.add("creeper");
            ordinaryMobList.add("pillager");
            ordinaryMobList.add("enderman");
            ordinaryMobList.add("blaze");
            ordinaryMobList.add("necromancer");
            return ordinaryMobList;
        }
    }

    public static final ForgeConfigSpec COMMON_SPEC;
    public static final Common COMMON;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    static {
        final Pair<Common, ForgeConfigSpec> common = new ForgeConfigSpec.Builder().configure(Common::new);
        COMMON_SPEC = common.getRight();
        COMMON = common.getLeft();
        final Pair<Client, ForgeConfigSpec> client = new ForgeConfigSpec.Builder().configure(Client::new);
        CLIENT_SPEC = client.getRight();
        CLIENT = client.getLeft();
    }
}
