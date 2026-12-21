package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.client.render.EpicFightCoatingPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 史诗战斗的两种渲染器都会在计算蒙皮矩阵前采样此姿势。 */
@Pseudo
@Mixin(targets = "yesman.epicfight.api.client.animation.ClientAnimator", remap = false)
public abstract class EpicFightDustCoatingMixin {
    @Inject(method = "getPose(F)Lyesman/epicfight/api/animation/Pose;", at = @At("RETURN"), require = 0)
    private void lh_miracle_road$coat(float partialTick, CallbackInfoReturnable<Object> cir) {
        EpicFightCoatingPose.apply(this, cir.getReturnValue(), partialTick);
    }
}
