package dev.lhkongyu.lhweaponstrengthen.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lhkongyu.lhweaponstrengthen.renderType.NightfallOutlines;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "yesman.epicfight.api.client.model.SkinnedMesh", remap = false)
public abstract class NightfallSkinnedMeshMixin {
    // 只捕获到骨架参数，最后一个参数是随史诗战斗版本变化的矩阵数组。
    @ModifyVariable(method = NightfallOutlines.DRAW, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private MultiBufferSource lh_miracle_road$bind(MultiBufferSource source, PoseStack poses, MultiBufferSource buffers,
                                                 RenderType type, int light, float r, float g, float b, float a,
                                                 int overlay, @Coerce Object armature) {
        return source instanceof NightfallOutlines.Capture capture ? capture.bind(this, poses, armature, light) : source;
    }
}
