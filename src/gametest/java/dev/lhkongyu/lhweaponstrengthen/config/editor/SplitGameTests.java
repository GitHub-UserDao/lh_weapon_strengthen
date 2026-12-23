package dev.lhkongyu.lhweaponstrengthen.config.editor;

import dev.lhkongyu.lhweaponstrengthen.api.*;
import dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.registry.ItemsRegistry;
import net.minecraft.gametest.framework.*;
import net.minecraftforge.gametest.*;
import net.minecraftforge.fml.loading.FMLPaths;

@GameTestHolder("lhweaponstrengthen")
@PrefixGameTestTemplate(false)
public class SplitGameTests {
    @GameTest(template = "empty")
    public static void verifySplit(GameTestHelper test) throws Exception {
        test.assertTrue(SkillRegistry.find(ItemsRegistry.HAMMER_IRON.get().getDefaultInstance()) != null, "Hammer skill");
        test.assertTrue(StrengthenConfig.soulCost(25) == 10000, "Default final upgrade cost");
        var root = FMLPaths.CONFIGDIR.get();
        for (var key : ConfigSection.values()) {
            if (!key.enabled() || key == ConfigSection.CLIENT) continue;
            var storage = new ConfigEditorStorage(key == ConfigSection.COMMON ? root : root.resolve("lhweaponstrengthen"));
            test.assertTrue(storage.read(key).document() != null, "Missing section " + key);
        }
        test.assertTrue(PodiumApi.currency().price(1001) == 2, "XP cost");
        test.assertTrue(!ConfigSection.OCCUPATION.enabled(), "Road sections leaked");
        var player = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(test.getLevel());
        for (int lv = 1; lv <= 25; lv++) {
            test.assertTrue(StrengthenConfig.experienceCost(lv) == (StrengthenConfig.soulCost(lv) + 499) / 500, "XP cost +" + lv);
        }
        player.experienceLevel = 10;
        player.experienceProgress = 0;
        var damage = dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool.getDamageSource(player,
                dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes.SOUL_MAGIC);
        float boosted = dev.lhkongyu.lhweaponstrengthen.items.gem.AttributeGem.attributeAdditionalDamage(10, damage, player, player, 1);
        test.assertTrue(Math.abs(boosted - 10.2F) < 0.0001F, "Ten levels add two percent");
        int before = player.totalExperience;
        var hit = new net.minecraftforge.event.entity.living.LivingDamageEvent(player, damage, 3.75F);
        CombatHooks.rewardSoulExperience(hit);
        test.assertTrue(player.totalExperience == before + 3, "Final soul damage grants whole XP");
        test.assertTrue(Math.abs(CombatHooks.soulDamageBonus(player) - 0.02) < 1E-8, "Partial XP bar adds no damage");
        hit.setCanceled(true);
        CombatHooks.rewardSoulExperience(hit);
        test.assertTrue(player.totalExperience == before + 3, "Canceled hits give no XP");
        var menu = new dev.lhkongyu.lhweaponstrengthen.client.screen.weaponPodium.WeaponPodiumMenu(
                1, player.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.NULL);
        menu.getSlot(0).set(net.minecraft.world.item.Items.IRON_SWORD.getDefaultInstance());
        menu.getSlot(1).set(ItemsRegistry.METEORIC_IRON_FRAGMENT.get().getDefaultInstance());
        menu.getSlot(2).set(ItemsRegistry.HAMMER_IRON.get().getDefaultInstance());
        menu.createResult();
        test.assertTrue(menu.getDisplayCost() == 1 && menu.getSlot(3).hasItem(), "XP preview " + menu.getError());
        menu.clicked(3, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        test.assertTrue(player.experienceLevel == 9 && !menu.getCarried().isEmpty(), "Taking +1 charges one level");
        test.assertTrue(!menu.getSlot(1).hasItem(), "Fragment spent");
        player.experienceLevel = 15;
        menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        menu.getSlot(0).set(net.minecraft.world.item.Items.IRON_SWORD.getDefaultInstance());
        menu.getSlot(2).set(ItemsRegistry.HAMMER_ANCIENT.get().getDefaultInstance());
        menu.getSlot(1).set(ItemsRegistry.FLAME_GEM.get().getDefaultInstance());
        menu.createResult();
        test.assertTrue(menu.getDisplayCost() == 10 && menu.getSlot(3).hasItem(), "Infusion preview");
        menu.clicked(3, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        test.assertTrue(player.experienceLevel == 5 && !menu.getCarried().isEmpty(), "Infusion costs 10 levels");
        menu.getSlot(0).set(menu.getCarried());
        menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        menu.getSlot(1).set(ItemsRegistry.WHETSTONE.get().getDefaultInstance());
        menu.createResult();
        test.assertTrue(menu.getDisplayCost() == 5 && menu.getSlot(3).hasItem(), "Whetstone preview");
        menu.clicked(3, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        test.assertTrue(player.experienceLevel == 0 && !menu.getCarried().isEmpty(), "Whetstone costs 5 levels");
        test.succeed();
    }
}
