package dev.lhkongyu.lhweaponstrengthen.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lhkongyu.lhweaponstrengthen.client.render.WeaponCoatingRenderer;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.LHInternalShaders;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.OutlineShaderPack;
import dev.lhkongyu.lhweaponstrengthen.renderType.CustomItemOutlines;
import dev.lhkongyu.lhweaponstrengthen.renderType.ItemOutlineColor;
import dev.lhkongyu.lhweaponstrengthen.renderType.ItemOutlineRenderType;
import dev.lhkongyu.lhweaponstrengthen.renderType.ItemOutlineVertexConsumer;
import dev.lhkongyu.lhweaponstrengthen.renderType.DeferredItemOutlines;
import dev.lhkongyu.lhweaponstrengthen.renderType.PowderOutline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import java.util.List;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class ItemOutlineRendererMixin {

    @Unique
    private static final float LH_MIRACLE_ROAD_OUTLINE_SCALE = 1F;

    @Unique
    private static final float LH_MIRACLE_ROAD_OUTLINE_PIXEL = 0.2F / 16.0F;

    @Unique
    private static final float[][] LH_MIRACLE_ROAD_OUTLINE_OFFSETS = new float[][]{
            {-LH_MIRACLE_ROAD_OUTLINE_PIXEL, 0.0F, 0.0F},
            {LH_MIRACLE_ROAD_OUTLINE_PIXEL, 0.0F, 0.0F},
            {0.0F, -LH_MIRACLE_ROAD_OUTLINE_PIXEL, 0.0F},
            {0.0F, LH_MIRACLE_ROAD_OUTLINE_PIXEL, 0.0F},
            {-LH_MIRACLE_ROAD_OUTLINE_PIXEL, -LH_MIRACLE_ROAD_OUTLINE_PIXEL, 0.0F},
            {-LH_MIRACLE_ROAD_OUTLINE_PIXEL, LH_MIRACLE_ROAD_OUTLINE_PIXEL, 0.0F},
            {LH_MIRACLE_ROAD_OUTLINE_PIXEL, -LH_MIRACLE_ROAD_OUTLINE_PIXEL, 0.0F},
            {LH_MIRACLE_ROAD_OUTLINE_PIXEL, LH_MIRACLE_ROAD_OUTLINE_PIXEL, 0.0F}
    };

    @Shadow
    public abstract void renderModelLists(BakedModel model, ItemStack stack, int packedLight, int packedOverlay, PoseStack poseStack, VertexConsumer buffer);

    // 在普通模型获取顶点缓冲区前绘制描边，保留原模型的渲染调用。
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/model/BakedModel;getRenderPasses(Lnet/minecraft/world/item/ItemStack;Z)Ljava/util/List;",
            remap = false), require = 0)
    private void lh_miracle_road$renderOutline(ItemStack stack, ItemDisplayContext context, boolean leftHand,
                                               PoseStack poseStack, MultiBufferSource buffers, int packedLight,
                                               int packedOverlay, BakedModel model, CallbackInfo ci) {
        // BEWLR 有时会委托普通物品渲染器绘制零件，整件武器由外层统一描边。
        if (buffers instanceof CustomItemOutlines) return;
        var level = Minecraft.getInstance().level;
        int[] outlineColors = ItemOutlineColor.getColors(stack, level);
        if (!ItemOutlineColor.hasOutline(outlineColors)) return;
        var pack = OutlineShaderPack.current(context == ItemDisplayContext.GUI);
        if (pack == OutlineShaderPack.SHADOW) return;

        boolean directBuffer = true;
        if (context != ItemDisplayContext.GUI && !context.firstPerson() && stack.getItem() instanceof BlockItem blockItem) {
            var block = blockItem.getBlock();
            directBuffer = !(block instanceof HalfTransparentBlock || block instanceof StainedGlassPaneBlock);
        }

        boolean direct = directBuffer;
        var visiblePasses = model.getRenderPasses(stack, direct).stream()
                .filter(pass -> !pass.getRenderTypes(stack, direct).isEmpty()).toList();
        if (visiblePasses.isEmpty() || LHInternalShaders.getRenderTypeItemOutline() == null) return;
        boolean powder = PowderOutline.isActive(stack, level);
        if (DeferredItemOutlines.shouldDefer(pack, context == ItemDisplayContext.GUI)) {
            DeferredItemOutlines.enqueue(poseStack, context.firstPerson(), pack, (pose, output) ->
                    lh_miracle_road$drawLayers(visiblePasses, stack, pose, output, packedOverlay, outlineColors, powder));
        } else {
            lh_miracle_road$drawLayers(visiblePasses, stack, poseStack, buffers, packedOverlay, outlineColors, powder);
        }
        if (WeaponCoatingRenderer.held(context)) {
            WeaponCoatingRenderer.render(stack, level, leftHand, packedLight, buffers, vertices -> {
                for (BakedModel pass : visiblePasses) {
                    renderModelLists(pass, stack, packedLight, packedOverlay, poseStack, vertices);
                }
            });
        }
    }

    @Unique
    private void lh_miracle_road$drawLayers(List<BakedModel> visiblePasses, ItemStack stack, PoseStack poseStack,
                                            MultiBufferSource buffers, int packedOverlay, int[] outlineColors,
                                            boolean powder) {
        boolean ready = PowderOutline.prepareOutline(poseStack.last().pose(), buffers, false, outlineColors[0], powder, vertices -> {
            for (BakedModel pass : visiblePasses) {
                this.renderModelLists(pass, stack, LightTexture.FULL_BRIGHT, packedOverlay, poseStack, vertices);
            }
        });
        if (!ready) return;

        for (BakedModel pass : visiblePasses) {
            lh_miracle_road$renderGemOutline(pass, stack, poseStack, buffers, packedOverlay, outlineColors);
            if (DeferredItemOutlines.drawing()) continue; // 轮廓绘制阶段已完成着色。
            VertexConsumer tint = buffers.getBuffer(ItemOutlineRenderType.getTintRenderType());
            this.renderModelLists(pass, stack, LightTexture.FULL_BRIGHT, packedOverlay, poseStack,
                    new ItemOutlineVertexConsumer(tint, outlineColors[0]));
        }
    }

    @Unique
    private void lh_miracle_road$renderGemOutline(BakedModel model, ItemStack stack, PoseStack poses,
                                                MultiBufferSource buffers, int overlay, int[] colors) {
        Vector3f viewOffset = new Vector3f();
        VertexConsumer outlineVertices = buffers.getBuffer(ItemOutlineRenderType.getRenderType());
        for (int i = 0; i < LH_MIRACLE_ROAD_OUTLINE_OFFSETS.length; i++) {
            float[] offset = LH_MIRACLE_ROAD_OUTLINE_OFFSETS[i];
            poses.last().pose().transformDirection(offset[0], offset[1], offset[2], viewOffset);
            VertexConsumer outlineBuffer = ItemOutlineVertexConsumer.forOutline(outlineVertices,
                    colors[i % colors.length], viewOffset.x, viewOffset.y);
            poses.pushPose();
            try {
                poses.translate(offset[0], offset[1], offset[2]);
                poses.scale(LH_MIRACLE_ROAD_OUTLINE_SCALE, LH_MIRACLE_ROAD_OUTLINE_SCALE, LH_MIRACLE_ROAD_OUTLINE_SCALE);
                this.renderModelLists(model, stack, LightTexture.FULL_BRIGHT, overlay, poses, outlineBuffer);
            } finally {
                poses.popPose();
            }
        }
    }
}
