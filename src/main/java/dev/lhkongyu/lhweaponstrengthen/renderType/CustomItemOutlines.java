package dev.lhkongyu.lhweaponstrengthen.renderType;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import dev.lhkongyu.lhweaponstrengthen.client.render.WeaponCoatingRenderer;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.LHInternalShaders;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.OutlineShaderPack;
import dev.lhkongyu.lhweaponstrengthen.mixin.CustomItemLayerAccessor;
import dev.lhkongyu.lhweaponstrengthen.mixin.CustomItemStateAccessor;
import dev.lhkongyu.lhweaponstrengthen.mixin.CustomItemTextureAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 仅在 BEWLR 调用期间旁路记录顶点，不再次驱动骨骼动画或重放第三方渲染逻辑。 */
public final class CustomItemOutlines implements MultiBufferSource {
    private final MultiBufferSource delegate;
    private final Map<RenderType, CustomItemMesh> meshes = new LinkedHashMap<>();
    private boolean finished;

    private CustomItemOutlines(MultiBufferSource delegate) {
        this.delegate = delegate;
    }

    private static boolean dedicated(ItemStack stack) {
        if (stack.is(Items.TRIDENT)) return true;
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && "efn".equals(id.getNamespace());
    }

    public static void render(BlockEntityWithoutLevelRenderer renderer, ItemStack stack, ItemDisplayContext context,
                              PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        var level = Minecraft.getInstance().level;
        int[] colors = ItemOutlineColor.getColors(stack, level);
        if (!ItemOutlineColor.hasOutline(colors) || dedicated(stack)
                || buffers instanceof CustomItemOutlines
                || buffers instanceof NightfallOutlines.Capture || DeferredItemOutlines.drawing()) {
            renderer.renderByItem(stack, context, poses, buffers, light, overlay);
            return;
        }

        boolean gui = context == ItemDisplayContext.GUI;
        var pack = OutlineShaderPack.current(gui);
        if (pack == OutlineShaderPack.SHADOW) {
            renderer.renderByItem(stack, context, poses, buffers, light, overlay);
            return;
        }
        var capture = new CustomItemOutlines(buffers);
        renderer.renderByItem(stack, context, poses, capture, light, overlay);
        capture.finish(stack, context, poses, light, pack, colors[0]);
    }

    private void finish(ItemStack stack, ItemDisplayContext context, PoseStack poses, int light,
                        OutlineShaderPack pack, int color) {
        finished = true;
        var level = Minecraft.getInstance().level;
        boolean gui = context == ItemDisplayContext.GUI;
        var buffers = delegate;
        var parts = meshes.values().stream().filter(CustomItemMesh::complete).toList();
        if (parts.isEmpty()) return;

        if (LHInternalShaders.getRenderTypeItemOutline() != null && PowderRimRenderer.isReady()) {
            boolean powder = PowderOutline.isActive(stack, level);
            if (DeferredItemOutlines.shouldDefer(pack, gui)) {
                // 延迟任务只保留顶点快照，不持有原渲染器及其缓冲区。
                DeferredItemOutlines.enqueue(poses, context.firstPerson(), pack,
                        (pose, output) -> draw(parts, pose, output, color, powder));
            } else if (pack == OutlineShaderPack.VANILLA && buffers instanceof BufferSource source) {
                // 自定义模型已提交。先完成它使用的材质层，再用遮罩裁去模型内部的描边。
                meshes.keySet().forEach(source::endBatch);
                draw(parts, poses, source, color, powder);
            }
        }
        if (WeaponCoatingRenderer.held(context)) {
            boolean left = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                    || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            WeaponCoatingRenderer.render(stack, level, left, light, buffers, vertices -> {
                for (var part : parts) part.emit(vertices, 0, 0);
            });
        }
    }

    @Override public VertexConsumer getBuffer(RenderType type) {
        var original = delegate.getBuffer(type);
        if (finished || type.isOutline() || type.format() != DefaultVertexFormat.NEW_ENTITY
                && type.format() != DefaultVertexFormat.BLOCK) return original;
        int corners = type.mode() == VertexFormat.Mode.QUADS ? 4 : type.mode() == VertexFormat.Mode.TRIANGLES ? 3 : 0;
        if (corners == 0 || !(type instanceof CustomItemLayerAccessor layer)) return original;
        if (!((Object) layer.lh_miracle_road$state() instanceof CustomItemStateAccessor state)
                || ItemOutlineRenderType.isEffectShader(state.lh_miracle_road$shaderState())
                || !(state.lh_miracle_road$textureState() instanceof CustomItemTextureAccessor texture)) return original;
        var location = texture.lh_miracle_road$texture().orElse(null);
        if (location == null) return original;
        var mesh = meshes.computeIfAbsent(type, ignored -> new CustomItemMesh(location, corners));
        return VertexMultiConsumer.create(original, mesh);
    }

    private static void draw(List<CustomItemMesh> parts, PoseStack poses, MultiBufferSource buffers,
                             int color, boolean powder) {
        if (!(buffers instanceof BufferSource source)) return;
        var model = poses.last().pose();
        if (!model.isFinite() || Math.abs(model.determinant3x3()) < 1.0E-8F) return;
        int savedMask = RenderSystem.getShaderTexture(4);
        PowderRimRenderer.resetOutlineMask();
        try {
            if (parts.size() == 1) {
                var part = parts.get(0);
                PowderRimRenderer.render(source, part.layers().mask(), color, powder, true,
                        vertices -> part.emit(vertices, 0, 0));
            } else {
                PowderRimRenderer.renderParts(source, color, powder, parts);
            }
            if (!PowderRimRenderer.hasOutlineMask()) return;
            var projection = RenderSystem.getProjectionMatrix();
            var transform = new Matrix4f(projection).mul(RenderSystem.getModelViewMatrix());
            var inverse = new Matrix4f(model).invert();
            float limit = 0.0065F / Math.max(0.001F, Math.abs(projection.m11()));
            var scale = model.getScale(new Vector3f());
            float width = 0.0125F * Math.max(scale.x, Math.max(scale.y, scale.z));
            for (var part : parts) {
                part.measureWidths(transform, limit, width);
                var outline = part.layers().outline();
                var target = ItemOutlineVertexConsumer.forModel(source.getBuffer(outline), color, inverse, 0, 0);
                for (int y = -1; y <= 1; y++) {
                    for (int x = -1; x <= 1; x++) {
                        if (x != 0 || y != 0) part.emit(target, x, y);
                    }
                }
                source.endBatch(outline);
            }
        } finally {
            PowderRimRenderer.resetOutlineMask();
            RenderSystem.setShaderTexture(4, savedMask);
        }
    }
}
