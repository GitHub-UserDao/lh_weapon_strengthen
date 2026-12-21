package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.renderType.NightfallOutlines;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "com.merlin204.avalon.entity.client.renderer.patch.item.RenderMeshItem", remap = false)
public abstract class NightfallMeshMixin {
    @Shadow @Final private ResourceLocation texture;

    // 只有首次绘制使用基础贴图，跳过后续的自发光绘制。
    @ModifyVariable(method = "renderItemInHand", argsOnly = true, at = @At(value = "INVOKE", ordinal = 0,
            target = NightfallOutlines.DRAW_MESH, shift = At.Shift.AFTER), ordinal = 0, require = 0)
    private MultiBufferSource lh_miracle_road$outline(MultiBufferSource buffers) {
        return NightfallOutlines.finish(buffers, texture);
    }
}
