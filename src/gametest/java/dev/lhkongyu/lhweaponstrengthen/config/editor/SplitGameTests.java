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
        player.experienceLevel = 10;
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
        test.succeed();
    }
}
