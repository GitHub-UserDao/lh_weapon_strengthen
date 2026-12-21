package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.event.ProjectileTrailEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(CrossbowItem.class)
public abstract class CrossbowTrailMixin {
    @ModifyVariable(method = "shootProjectile", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
            ordinal = 0, require = 0)
    private static Projectile lh_miracle_road$attachProjectileGem(Projectile projectile, Level level,
                                                                  LivingEntity owner, InteractionHand hand,
                                                                  ItemStack weapon) {
        ProjectileTrailEvents.attachGem(projectile, weapon);
        return projectile;
    }
}
