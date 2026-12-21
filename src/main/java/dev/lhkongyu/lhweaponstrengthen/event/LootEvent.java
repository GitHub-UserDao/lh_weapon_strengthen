package dev.lhkongyu.lhweaponstrengthen.event;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.registry.ItemsRegistry;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID)
public class LootEvent {

    private static final String lootEntityPrefix = "entities/";

    @SubscribeEvent
    public static void modifyVanillaLootPools(final LootTableLoadEvent event) {
        var params = event.getTable().getParamSet();
        String path = "/" + event.getName().getPath() + "/";
        if (params == LootContextParamSets.CHEST || (params == LootContextParamSets.ALL_PARAMS
                && (path.contains("/chests/") || path.contains("/chest/")))) {
            commonLootTable(event);
            meteoricIronLoot(event);
        }
        if (event.getName().equals(BuiltInLootTables.ANCIENT_CITY)) {
            //远古核心
            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(0.015f))
                    .add(LootItem.lootTableItem(ItemsRegistry.ANCIENT_CORE.get()))
                    .build());
        }
    }

    private static void commonLootTable(final LootTableLoadEvent event){
        var config = LHWeaponStrengthenConfig.COMMON;
        float powderChance = LHWeaponStrengthenConfig.COMMON.COMMON_POWDER_CHANCE.get().floatValue();
        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(powderChance))
                .setRolls(UniformGenerator.between(1, 3))
                .add(LootItem.lootTableItem(ItemsRegistry.FLAME_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.LIGHTNING_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.DARK_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.BLOOD_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.ICE_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.POISON_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.HOLY_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.SOUL_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.SAKURA_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.REPAIR_LIGHT_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.BLACK_FLAME_DUST.get()).setWeight(5))
                .build());

        var gemPool = LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(config.COMMON_GEM_CHANCE.get().floatValue()))
                .setRolls(ConstantValue.exactly(1));
        for (var gem : List.of(
                ItemsRegistry.FLAME_GEM, ItemsRegistry.LIGHTNING_GEM, ItemsRegistry.DARK_GEM,
                ItemsRegistry.BLOOD_GEM, ItemsRegistry.ICE_GEM, ItemsRegistry.HOLY_GEM,
                ItemsRegistry.SOUL_GEM, ItemsRegistry.HEAVY_GEM, ItemsRegistry.POISON_GEM,
                ItemsRegistry.SHARP_GEM)) {
            gemPool.add(LootItem.lootTableItem(gem.get()).setWeight(1));
        }
        event.getTable().addPool(gemPool.build());
    }
    private static void meteoricIronLoot(final LootTableLoadEvent event) {
        // 每张宝箱表只判定一次。命中后独立抽取，高阶强化石权重较低。
        float chance = LHWeaponStrengthenConfig.COMMON.METEORIC_FRAGMENT_CHANCE.get().floatValue();
        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(chance))
                .setRolls(UniformGenerator.between(1, 3))
                .add(LootItem.lootTableItem(ItemsRegistry.METEORIC_IRON_FRAGMENT.get()).setWeight(50))
                .add(LootItem.lootTableItem(ItemsRegistry.METEORIC_IRON_BIG_FRAGMENT.get()).setWeight(25))
                .add(LootItem.lootTableItem(ItemsRegistry.METEORIC_IRON_GRAVEL.get()).setWeight(15))
                .add(LootItem.lootTableItem(ItemsRegistry.METEORIC_IRON_BLOCK.get()).setWeight(8))
                .add(LootItem.lootTableItem(ItemsRegistry.METEORIC_IRON_GEM.get()).setWeight(4))
                .add(LootItem.lootTableItem(ItemsRegistry.METEORITE_DISK.get()).setWeight(2))
                .build());
    }

}
