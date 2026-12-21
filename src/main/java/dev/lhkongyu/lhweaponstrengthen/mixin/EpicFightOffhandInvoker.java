package dev.lhkongyu.lhweaponstrengthen.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch", remap = false)
public interface EpicFightOffhandInvoker {
    @Invoker("isOffhandItemValid")
    boolean lh_miracle_road$validOffhand();
}
