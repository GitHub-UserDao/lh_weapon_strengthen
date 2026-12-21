package dev.lhkongyu.lhweaponstrengthen.registry;

import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class TagsRegistry {

    public static final TagKey<Item> ADVANCED_GEM =
            ItemTags.create(LHWeaponStrengthenTool.resourceLocationId("advanced_gem"));

    public static final TagKey<Item> GEM =
            ItemTags.create(LHWeaponStrengthenTool.resourceLocationId("gem"));

    public static final TagKey<Item> STRENGTHEN_GEM =
            ItemTags.create(LHWeaponStrengthenTool.resourceLocationId("strengthen_gem"));

    public static final TagKey<Item> HAMMERS =
            ItemTags.create(LHWeaponStrengthenTool.resourceLocationId("hammers"));

    // 保留此标签以兼容旧数据包，强化时的武器识别由 WeaponTypeConfig 负责。
    public static final TagKey<Item> WEAPONS =
            ItemTags.create(LHWeaponStrengthenTool.resourceLocationId("weapons"));

    public static final TagKey<Item> RANGED_WEAPONS =
            ItemTags.create(LHWeaponStrengthenTool.resourceLocationId("ranged_weapons"));

    public static final TagKey<Item> MAGIC_STAFF =
            ItemTags.create(LHWeaponStrengthenTool.resourceLocationId("magic_staff"));
}
