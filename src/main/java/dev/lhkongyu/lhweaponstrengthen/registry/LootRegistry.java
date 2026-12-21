package dev.lhkongyu.lhweaponstrengthen.registry;

import com.mojang.serialization.Codec;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.data.loot.RandomizeEquipmentLoot;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class LootRegistry {

    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, LHWeaponStrengthen.MODID);

    static {
        LOOT_MODIFIERS.register("randomize_equipment", () -> RandomizeEquipmentLoot.CODEC);
    }

    public static void registerModifiers(IEventBus eventBus) {
        LOOT_MODIFIERS.register(eventBus);
    }
}
