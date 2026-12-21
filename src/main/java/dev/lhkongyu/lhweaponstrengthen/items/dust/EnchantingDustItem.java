package dev.lhkongyu.lhweaponstrengthen.items.dust;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public final class EnchantingDustItem extends HandAppliedDustItem {
    private final DustInfusion.Type type;

    public EnchantingDustItem(Properties properties, DustInfusion.Type type) {
        super(properties);
        this.type = type;
    }

    @Override
    protected boolean canApply(ItemStack target, long gameTime) {
        return DustInfusion.canApply(target, type, gameTime);
    }

    @Override
    protected void apply(ItemStack target, long gameTime) {
        DustInfusion.apply(target, type, gameTime);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip.details", skillKey()));
        tooltip.add(Component.translatable("tooltip.lhweaponstrengthen.dust_inventory"));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    protected String animationColorKey() {
        return type.gem();
    }
}
