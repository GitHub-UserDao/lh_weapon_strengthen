package dev.lhkongyu.lhweaponstrengthen.event;

import dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.data.loot.MobWeaponBinding;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import dev.lhkongyu.lhweaponstrengthen.items.gem.AttributeGem;
import dev.lhkongyu.lhweaponstrengthen.items.gem.StrengthenGem;
import dev.lhkongyu.lhweaponstrengthen.tool.*;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID,bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ItemEvent {

    /**
     * 鼠标移到物品显示文本事件
     * @param event
     */
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        updateShowName(event, stack);
    }

    private static void updateShowName(ItemTooltipEvent event,ItemStack stack){
        CompoundTag tag = stack.getTagElement("lh_gem");
        int strengthenLV = tag == null ? 0 : tag.getInt("strengthen_lv");
        String gemType = GemTool.getInfusion(stack);
        if (strengthenLV <= 0 && gemType.isEmpty()) return;

        List<Component> tooltip = event.getToolTip();
        Component nameComponent = tooltip.get(0);
        String name = nameComponent.getString();
        ChatFormatting color =
                strengthenLV >= StrengthenConfig.MAX_LEVEL ? ChatFormatting.GOLD :
                        strengthenLV >= 17 ? ChatFormatting.LIGHT_PURPLE :
                        strengthenLV >= 9 ? ChatFormatting.AQUA :
                        ChatFormatting.GREEN;
        MutableComponent newName = Component.literal(Component.translatable(name).getString() + GemTool.getGemName(gemType,strengthenLV))
                .withStyle(color);

        tooltip.set(0, newName);
    }

    /**
     * 物品属性注册事件
     * @param event
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void itemAttributeModifier(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        CompoundTag gemTag = stack.getTagElement("lh_gem");
        if (LHWeaponStrengthenTool.itemIsArmors(stack)) {
            if (LivingEntity.getEquipmentSlotForItem(stack) != event.getSlotType()) return;
            if (gemTag != null) StrengthenGem.applyAttributes(event, gemTag);
        } else if (event.getSlotType() == EquipmentSlot.MAINHAND) {
            if (gemTag != null) {
                // 质变读取合并后的强化值，包含已达到的所有阶段奖励。
                StrengthenGem.applyAttributes(event, gemTag);
                AttributeGem.setAttributeStrengthen(gemTag, event);
            }
            DustInfusion.addModifier(event);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void cleanPickedUpWeapon(EntityItemPickupEvent event) {
        if (!event.getEntity().level().isClientSide) MobWeaponBinding.release(event.getItem().getItem());
    }

    @SubscribeEvent
    public static void expireDust(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        long gameTime = entity.level().getGameTime();
        if (entity instanceof Player player) {
            for (ItemStack stack : player.getInventory().items) {
                MobWeaponBinding.release(stack);
                DustInfusion.removeExpired(stack, gameTime);
            }
            MobWeaponBinding.release(player.getOffhandItem());
            MobWeaponBinding.release(player.containerMenu.getCarried());
        } else {
            MobWeaponBinding.checkHand(entity, entity.getMainHandItem());
            MobWeaponBinding.checkHand(entity, entity.getOffhandItem());
            DustInfusion.removeExpired(entity.getMainHandItem(), gameTime);
        }
        DustInfusion.removeExpired(entity.getOffhandItem(), gameTime);
    }

}
