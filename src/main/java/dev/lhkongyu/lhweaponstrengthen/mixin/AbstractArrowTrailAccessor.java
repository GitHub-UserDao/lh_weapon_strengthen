package dev.lhkongyu.lhweaponstrengthen.mixin;

import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractArrow.class)
public interface AbstractArrowTrailAccessor {
    @Accessor("inGround")
    boolean lh_miracle_road$isInGround();
}
