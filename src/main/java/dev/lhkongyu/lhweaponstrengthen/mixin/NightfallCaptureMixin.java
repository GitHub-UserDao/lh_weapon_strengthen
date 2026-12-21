package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.renderType.NightfallOutlines;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = {
        "com.merlin204.avalon.entity.client.renderer.patch.item.RenderMeshItem",
        "com.merlin204.avalon.entity.client.renderer.patch.item.RenderAnimationItem",
        "com.hm.efn.client.renderer.RenderMurasama",
        "com.hm.efn.client.renderer.RenderFalchion",
        "com.hm.efn.client.renderer.RenderYamato_DMC",
        "com.hm.efn.client.renderer.RenderMortalBlade"
}, remap = false)
public abstract class NightfallCaptureMixin {
    @ModifyVariable(method = "renderItemInHand", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private MultiBufferSource lh_miracle_road$heldBuffers(MultiBufferSource buffers, ItemStack stack, @Coerce Object patch) {
        return NightfallOutlines.begin(buffers, stack, patch);
    }

    @ModifyVariable(method = "renderAnimationItem", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private MultiBufferSource lh_miracle_road$animatedBuffers(MultiBufferSource buffers, @Coerce Object patch) {
        return NightfallOutlines.begin(buffers, null, patch);
    }
}
