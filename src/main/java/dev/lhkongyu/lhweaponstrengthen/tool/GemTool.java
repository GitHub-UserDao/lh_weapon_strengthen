package dev.lhkongyu.lhweaponstrengthen.tool;

import dev.lhkongyu.lhweaponstrengthen.api.*;

import dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import dev.lhkongyu.lhweaponstrengthen.items.sword.HeavyHammerItem;
import dev.lhkongyu.lhweaponstrengthen.registry.ItemsRegistry;
import dev.lhkongyu.lhweaponstrengthen.registry.TagsRegistry;
import dev.lhkongyu.lhweaponstrengthen.renderType.ItemOutlineColor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public class GemTool {

    public static boolean hasFixedInfusion(ItemStack stack) {
        return stack.getItem() instanceof HeavyHammerItem hammer && hammer.hasFixedFrostInfusion();
    }

    public static String getInfusion(ItemStack stack) {
        if (hasFixedInfusion(stack)) return NameTool.ICE;
        CompoundTag tag = stack.getTagElement("lh_gem");
        return tag == null || LHWeaponStrengthenTool.itemIsMagicStaff(stack) ? "" : tag.getString("type");
    }

    public static String getVisualInfusion(ItemStack stack, long gameTime) {
        DustInfusion.Coating dust = DustInfusion.getActive(stack, gameTime);
        return dust == null ? getInfusion(stack) : dust.type().gem();
    }

    public static String getGemType(ItemStack itemStack){
        if (itemStack.is(ItemsRegistry.FLAME_GEM.get())){
            return NameTool.FLAME;
        }else if (itemStack.is(ItemsRegistry.LIGHTNING_GEM.get())){
            return NameTool.LIGHTNING;
        }else if (itemStack.is(ItemsRegistry.DARK_GEM.get())){
            return NameTool.DARK;
        }else if (itemStack.is(ItemsRegistry.BLOOD_GEM.get())){
            return NameTool.BLOOD;
        }else if (itemStack.is(ItemsRegistry.SHARP_GEM.get())){
            return NameTool.SHARP;
        }else if (itemStack.is(ItemsRegistry.ICE_GEM.get())){
            return NameTool.ICE;
        }else if (itemStack.is(ItemsRegistry.POISON_GEM.get())){
            return NameTool.POISON;
        }else if (itemStack.is(ItemsRegistry.SOUL_GEM.get())){
            return NameTool.SOUL;
        }else if (itemStack.is(ItemsRegistry.HOLY_GEM.get())){
            return NameTool.HOLY;
        }else if (itemStack.is(ItemsRegistry.HEAVY_GEM.get())){
            return NameTool.HEAVY;
        }

        if (!itemStack.is(TagsRegistry.GEM) || itemStack.is(ItemsRegistry.WHETSTONE.get())) return null;
        var id = ForgeRegistries.ITEMS.getKey(itemStack.getItem());
        if (id == null) return null;
        String gem = id.toString();
        return ItemOutlineColor.getColor(gem) != 0 ? gem : null;
    }

    public static String getGemName(String gemType,int lv){
        String name = "tooltip.lhweaponstrengthen.gem.name.";

        if (lv <= 0 && !gemType.isEmpty()) return " " + Component.translatable(name+gemType).getString();
        else if (lv > 0 && !gemType.isEmpty())return " " + Component.translatable(name+gemType).getString() + " +" + lv;
        else if (lv > 0) return " +" + lv;
        return "";
    }

    public static int getAttributeGemSoulCount(ItemStack gemItemStack){
        if (gemItemStack.is(ItemsRegistry.WHETSTONE.get())) return 2500;
        else return 5000;
    }

    public static int getStrengthenGemSoulCount(int strengthenLV){
        return StrengthenConfig.soulCost(strengthenLV + 1);
    }

    public static boolean cannotAfford(Player player,int soulCount){
        return !PodiumApi.currency().canPay(player, soulCount);
    }
    public static void payCost(Player player,int soulCount){
        if (player instanceof ServerPlayer server) PodiumApi.currency().pay(server, soulCount);
    }
}
