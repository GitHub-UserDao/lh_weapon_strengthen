package dev.lhkongyu.lhweaponstrengthen.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lhkongyu.lhweaponstrengthen.renderType.CustomItemOutlines;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 只包围 Forge 自定义物品渲染调用，不进入普通 BakedModel 分支。 */
@Mixin(value = ItemRenderer.class, priority = 900)
public abstract class CustomItemRenderMixin {
    @Redirect(method = "render", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/BlockEntityWithoutLevelRenderer;renderByItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"))
    private void lh_miracle_road$customItem(BlockEntityWithoutLevelRenderer renderer, ItemStack stack,
                                           ItemDisplayContext context, PoseStack poses, MultiBufferSource buffers,
                                           int light, int overlay) {
        CustomItemOutlines.render(renderer, stack, context, poses, buffers, light, overlay);
    }
}
