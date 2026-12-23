package dev.lhkongyu.lhweaponstrengthen.registry;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.items.CommonItem;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import dev.lhkongyu.lhweaponstrengthen.items.dust.EnchantingDustItem;
import dev.lhkongyu.lhweaponstrengthen.items.dust.RepairLightDustItem;
import dev.lhkongyu.lhweaponstrengthen.entity.hammer.HammerSlamPattern.Profile;
import dev.lhkongyu.lhweaponstrengthen.items.sword.HeavyHammerItem;
import dev.lhkongyu.lhweaponstrengthen.block.tiers.ModTiers;
import net.minecraft.world.item.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ItemsRegistry {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LHWeaponStrengthen.MODID);
    public static final RegistryObject<Item> FLAME_GEM = ITEMS.register("flame_gem", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> LIGHTNING_GEM = ITEMS.register("lightning_gem", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> DARK_GEM = ITEMS.register("dark_gem", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> BLOOD_GEM = ITEMS.register("blood_gem", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> ICE_GEM = ITEMS.register("ice_gem", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> HOLY_GEM = ITEMS.register("holy_gem", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SOUL_GEM = ITEMS.register("soul_gem", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> HEAVY_GEM = ITEMS.register("heavy_gem", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> POISON_GEM = ITEMS.register("poison_gem", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SHARP_GEM = ITEMS.register("sharp_gem", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> WHETSTONE = ITEMS.register("whetstone", () -> new CommonItem(new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> METEORIC_IRON_FRAGMENT = ITEMS.register("meteoric_iron_fragment", () -> new CommonItem(new Item.Properties().rarity(Rarity.COMMON)));
    public static final RegistryObject<Item> METEORIC_IRON_BIG_FRAGMENT = ITEMS.register("meteoric_iron_big_fragment", () -> new CommonItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> METEORIC_IRON_GRAVEL = ITEMS.register("meteoric_iron_gravel", () -> new CommonItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> METEORIC_IRON_BLOCK = ITEMS.register("meteoric_iron_block", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> METEORIC_IRON_GEM = ITEMS.register("meteoric_iron_gem", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> METEORITE_DISK = ITEMS.register("meteorite_disk", () -> new CommonItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> METEORITE_CORE = ITEMS.register("meteorite_core", () -> new CommonItem(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> FLAME_DUST = registerDust("flame_dust", DustInfusion.Type.FLAME);
    public static final RegistryObject<Item> LIGHTNING_DUST = registerDust("lightning_dust", DustInfusion.Type.LIGHTNING);
    public static final RegistryObject<Item> DARK_DUST = registerDust("dark_dust", DustInfusion.Type.DARK);
    public static final RegistryObject<Item> BLOOD_DUST = registerDust("blood_dust", DustInfusion.Type.BLOOD);
    public static final RegistryObject<Item> ICE_DUST = registerDust("ice_dust", DustInfusion.Type.ICE);
    public static final RegistryObject<Item> POISON_DUST = registerDust("poison_dust", DustInfusion.Type.POISON);
    public static final RegistryObject<Item> HOLY_DUST = registerDust("holy_dust", DustInfusion.Type.HOLY);
    public static final RegistryObject<Item> SOUL_DUST = registerDust("soul_dust", DustInfusion.Type.SOUL);
    public static final RegistryObject<Item> REPAIR_LIGHT_DUST = ITEMS.register("repair_light_dust",
            () -> new RepairLightDustItem(new Item.Properties()));
    public static final RegistryObject<Item> SAKURA_DUST = registerDust("sakura_dust", DustInfusion.Type.SAKURA);
    public static final RegistryObject<Item> BLACK_FLAME_DUST = registerDust("black_flame_dust", DustInfusion.Type.BLACK_FLAME);

// 武器
    public static final RegistryObject<Item> HAMMER_IRON = ITEMS.register("hammer_iron", () -> new HeavyHammerItem(ModTiers.HAMMER_IRON, 9, -3.4F, Profile.IRON, new Item.Properties()));
    public static final RegistryObject<Item> HAMMER_NETHERITE = ITEMS.register("hammer_netherite", () -> new HeavyHammerItem(ModTiers.HAMMER_NETHERITE, 10, -3.3F, Profile.NETHERITE, new Item.Properties()));
    public static final RegistryObject<Item> HAMMER_ANCIENT = ITEMS.register("hammer_ancient", () -> new HeavyHammerItem(ModTiers.HAMMER_ANCIENT, 10, -3.2F, Profile.ANCIENT, new Item.Properties()));
    public static final RegistryObject<Item> ANCIENT_CORE = ITEMS.register("ancient_core", () -> new CommonItem(new Item.Properties().rarity(Rarity.UNCOMMON)));

    private static RegistryObject<Item> registerDust(String id, DustInfusion.Type type) {
        return ITEMS.register(id, () -> new EnchantingDustItem(new Item.Properties(), type));
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
