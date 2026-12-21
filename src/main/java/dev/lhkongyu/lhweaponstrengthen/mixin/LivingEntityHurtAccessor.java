package dev.lhkongyu.lhweaponstrengthen.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityHurtAccessor {
    @Accessor("lastHurt")
    float lh_miracle_road$getLastHurt();

    @Accessor("lastHurt")
    void lh_miracle_road$setLastHurt(float amount);
}
