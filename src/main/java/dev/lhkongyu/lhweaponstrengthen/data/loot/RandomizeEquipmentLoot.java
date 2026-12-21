package dev.lhkongyu.lhweaponstrengthen.data.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

public final class RandomizeEquipmentLoot extends LootModifier {
    public static final Codec<RandomizeEquipmentLoot> CODEC = RecordCodecBuilder.create(instance ->
            codecStart(instance).apply(instance, RandomizeEquipmentLoot::new));

    private RandomizeEquipmentLoot(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        // 破坏容器或展示方块时取回的装备不参与新战利品的随机加成。
        if (context.hasParam(LootContextParams.BLOCK_STATE)) return loot;
        for (int i = 0; i < loot.size(); i++) {
            loot.set(i, LootEquipmentUpgrades.apply(loot.get(i), context.getRandom(), context.getLuck()));
        }
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
