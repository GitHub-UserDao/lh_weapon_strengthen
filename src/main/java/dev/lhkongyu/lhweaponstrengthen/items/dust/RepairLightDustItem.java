package dev.lhkongyu.lhweaponstrengthen.items.dust;

import dev.lhkongyu.lhweaponstrengthen.tool.NameTool;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public final class RepairLightDustItem extends HandAppliedDustItem {
    private static final int REPAIR_PERCENT = 50;

    public RepairLightDustItem(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean canApply(ItemStack target, long gameTime) {
        return target.isDamaged() && target.getMaxDamage() > 0;
    }

    @Override
    protected void apply(ItemStack target, long gameTime) {
        int recovered = (int) ((target.getMaxDamage() * (long) REPAIR_PERCENT + 99) / 100);
        target.setDamageValue(Math.max(0, target.getDamageValue() - recovered));
    }

    @Override
    protected String animationColorKey() {
        return NameTool.REPAIR_LIGHT;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.lhweaponstrengthen.repair_light_dust", skillKey(), REPAIR_PERCENT));
        tooltip.add(Component.translatable("tooltip.lhweaponstrengthen.dust_inventory"));
    }
}
