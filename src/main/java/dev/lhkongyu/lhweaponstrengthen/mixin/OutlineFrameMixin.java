package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.renderType.DeferredItemOutlines;
import dev.lhkongyu.lhweaponstrengthen.client.render.WeaponParticleRelease;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class OutlineFrameMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void lh_miracle_road$beginLevel(CallbackInfo ci) {
        DeferredItemOutlines.beginLevel();
    }

    // Oculus 会重定向 renderHandsWithItems，因此改在随后的光照贴图调用处处理。
    // 此时原版手部已绘制完成，火焰、水下和窒息遮罩尚未绘制。
    @Inject(method = "renderItemInHand", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LightTexture;turnOffLightLayer()V"), require = 0)
    private void lh_miracle_road$finishHands(CallbackInfo ci) {
        DeferredItemOutlines.flush();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void lh_miracle_road$endLevel(CallbackInfo ci) {
        WeaponParticleRelease.endLevel();
        DeferredItemOutlines.endLevel();
    }
}
