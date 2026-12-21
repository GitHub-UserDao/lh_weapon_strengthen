package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.client.render.EpicFightCoatingPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "yesman.epicfight.client.renderer.patched.layer.PatchedItemInHandLayer", remap = false)
public abstract class EpicFightCoatingItemsMixin {
    // 此处只调整副手的显示条件，战斗判定仍遵循史诗战斗的副手规则。
    @Redirect(method = "renderLayer", at = @At(value = "INVOKE",
            target = "Lyesman/epicfight/world/capabilities/entitypatch/LivingEntityPatch;isOffhandItemValid()Z"),
            require = 0)
    private boolean lh_miracle_road$showCoatingItem(@Coerce Object patch) {
        return ((EpicFightOffhandInvoker) patch).lh_miracle_road$validOffhand()
                || EpicFightCoatingPose.isCoating(patch);
    }
}
