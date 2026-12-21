package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.event.ProjectileTrailEvents;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BowItem.class)
public abstract class BowTrailMixin {
    @ModifyVariable(method = "releaseUsing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
            ordinal = 0, require = 0)
    private AbstractArrow lh_miracle_road$attachProjectileGem(AbstractArrow projectile, ItemStack weapon) {
        ProjectileTrailEvents.attachGem(projectile, weapon);
        return projectile;
    }
}
