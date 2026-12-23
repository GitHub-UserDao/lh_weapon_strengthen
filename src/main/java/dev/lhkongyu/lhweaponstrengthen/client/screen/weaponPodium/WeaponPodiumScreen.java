package dev.lhkongyu.lhweaponstrengthen.client.screen.weaponPodium;


import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class WeaponPodiumScreen extends ItemCombinerScreen<WeaponPodiumMenu> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(
                    LHWeaponStrengthen.MODID,
                    "textures/gui/weapon_podium.png"
            );

    public WeaponPodiumScreen(WeaponPodiumMenu pMenu, Inventory pPlayerInventory, Component pTitle) {
        super(pMenu, pPlayerInventory, pTitle, TEXTURE);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float pPartialTick, int pX, int pY) {
        int leftPos = (this.width - this.imageWidth) / 2;
        int topPos = (this.height - this.imageHeight) / 2;

        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, this.imageWidth, this.imageHeight);
        for (var slot : menu.equipmentSlots()) {
            graphics.blit(TEXTURE, leftPos + slot.x - 1, topPos + slot.y - 1, 176, 37, 18, 18);
        }

        if (menu.getError() != WeaponPodiumError.NONE) {
            graphics.blit(TEXTURE, leftPos + 99, topPos + 38, this.imageWidth, 0, 28, 21);
        }

        if (menu.isProcessReady()) {
            graphics.pose().pushPose();
            graphics.pose().translate(leftPos + 141, topPos + 41, 0);
            graphics.pose().scale(1.75F, 1.75F, 1F);
            graphics.drawCenteredString(font, "?", 0, 0, 0xB9F6FF);
            graphics.pose().popPose();
        }

        // 武器槽空时
        if (menu.getSlot(0).getItem().isEmpty()) {
            graphics.blit(TEXTURE, leftPos + 26, topPos + 40,
                    176, 21, 16, 16
            );
        }

        // 宝石槽
        if (menu.getSlot(1).getItem().isEmpty()) {
            graphics.blit(TEXTURE, leftPos + 75, topPos + 40,
                    192, 21, 16, 16
            );
        }

        // 锤子槽
        if (menu.getSlot(2).getItem().isEmpty()) {
            graphics.blit(TEXTURE, leftPos + 51, topPos + 20,
                    208, 21, 16, 16
            );
        }
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        for (var slot : menu.equipmentSlots()) {
            if (isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) return false;
        }
        return super.hasClickedOutside(mouseX, mouseY, left, top, button);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {

        if (menu.isProcessReady() && isHovering(133, 40, 16, 16, mouseX, mouseY)) {
            graphics.renderTooltip(font, menu.processHint(), mouseX, mouseY);
            return;
        }

        super.renderTooltip(graphics, mouseX, mouseY);

        //武器槽
        if (isHovering(26, 40, 16, 16, mouseX, mouseY) && this.menu.getSlot(0).getItem().isEmpty()) {
            graphics.renderTooltip(this.font, Component.translatable("tooltip.hint.lhweaponstrengthen.weapon_podium.weapon"), mouseX, mouseY);
        }

        //宝石槽
        if (isHovering(75, 40, 16, 16, mouseX, mouseY) && this.menu.getSlot(1).getItem().isEmpty()) {
            graphics.renderTooltip(this.font, Component.translatable("tooltip.hint.lhweaponstrengthen.weapon_podium.gem"), mouseX, mouseY);
        }

        //锤子槽
        if (isHovering(51, 18, 16, 16, mouseX, mouseY) && this.menu.getSlot(2).getItem().isEmpty()) {
            graphics.renderTooltip(this.font, Component.translatable("tooltip.hint.lhweaponstrengthen.weapon_podium.hammer"), mouseX, mouseY);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
//        super.renderLabels(guiGraphics, mouseX, mouseY);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 4210752, false);

        // 与本次结算使用同一货币，兼容逐级强化、质变和砥石。
        var payment = menu.payment();
        if (payment.usesExperienceLevels()) {
            guiGraphics.blit(TEXTURE, 104, 24, 182, 64, 8, 8);
        } else {
            guiGraphics.blit(TEXTURE, 104, 24, 176, 64, 5, 7);
        }
        guiGraphics.drawString(this.font, payment.display(menu.getDisplayCost()), 112, 24, 4210752, false);

        Component msg = null;  // 使用 Component 类型
        switch (menu.getError()) {
            case HAMMER_LEVEL_LOW -> msg = Component.translatable("tooltip.lhweaponstrengthen.weapon_podium.hammer_level_low");
            case MAX_LEVEL -> msg = Component.translatable("tooltip.lhweaponstrengthen.weapon_podium.max_level");
            case STRENGTHEN_LV_DEFICIENCY -> msg = Component.translatable("tooltip.lhweaponstrengthen.weapon_podium.strengthen_lv_deficiency");
            case GEM_NOT_ENOUGH -> msg = Component.translatable("tooltip.lhweaponstrengthen.weapon_podium.gem_not_enough");
            case NOT_STRENGTHEN -> msg = Component.translatable("tooltip.lhweaponstrengthen.weapon_podium.not_strengthen");
            case NOT_METAMORPHOSIS -> msg = Component.translatable("tooltip.lhweaponstrengthen.weapon_podium.not_metamorphosis");
            case REPEAT_METAMORPHOSIS -> msg = Component.translatable("tooltip.lhweaponstrengthen.weapon_podium.repeat_metamorphosis");
            case SOUL_NOT_SUFFICIENT -> msg = menu.payment().insufficient();
            case HAMMER_NETHERITE -> msg = Component.translatable("tooltip.lhweaponstrengthen.weapon_podium.hammer_netherite");
            case HAS_OCCUPATION_BONUS -> msg = Component.translatable("tooltip.lhweaponstrengthen.weapon_podium.has_occupation_bonus");
            case NOTHING_TO_CLEAR -> msg = Component.translatable("tooltip.lhweaponstrengthen.weapon_podium.nothing_to_clear");
            case NONE -> {
                return;
            }
        }

        guiGraphics.drawString(this.font, msg, 30, 60, 0xff5555, false);
    }

    @Override
    protected void renderErrorIcon(GuiGraphics p_281990_, int p_266822_, int p_267045_) {
    }

}

