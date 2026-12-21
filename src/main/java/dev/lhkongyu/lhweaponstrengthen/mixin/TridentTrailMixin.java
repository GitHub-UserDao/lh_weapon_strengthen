package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.event.ProjectileTrailEvents;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(TridentItem.class)
public abstract class TridentTrailMixin {
    @ModifyVariable(method = "releaseUsing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
            ordinal = 0, require = 0)
    private ThrownTrident lh_miracle_road$attachProjectileGem(ThrownTrident projectile, ItemStack weapon) {
        ProjectileTrailEvents.attachGem(projectile, weapon);
        return projectile;
    }
}
