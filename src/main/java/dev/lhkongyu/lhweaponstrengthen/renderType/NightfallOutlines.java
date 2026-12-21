package dev.lhkongyu.lhweaponstrengthen.renderType;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import dev.lhkongyu.lhweaponstrengthen.client.render.WeaponCoatingRenderer;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.LHInternalShaders;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.OutlineShaderPack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.util.Arrays;

/** Nightfall 的手持模型绕过 ItemRenderer，使用独立贴图。 */
public final class NightfallOutlines {
    public static final String DRAW = "draw("
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "Lnet/minecraft/client/renderer/RenderType;IFFFFILyesman/epicfight/api/model/Armature;"
            + "[Lyesman/epicfight/api/utils/math/OpenMatrix4f;)V";
    public static final String DRAW_MESH = "Lyesman/epicfight/api/client/model/SkinnedMesh;" + DRAW;

    private static final Triangles IMMEDIATE = new Triangles();
    private static Api api;
    private static boolean unavailable;

    private NightfallOutlines() {}

    // 每次绘制独立保存状态，避免嵌套渲染或提前返回造成状态混用。
    public static final class Capture implements MultiBufferSource {
        private final MultiBufferSource source;
        private final ItemStack stack;
        private final boolean firstPerson;
        private Object mesh, armature;
        private PoseStack poses;
        private int packedLight;

        private Capture(MultiBufferSource source, ItemStack stack, boolean firstPerson) {
            this.source = source;
            this.stack = stack;
            this.firstPerson = firstPerson;
        }

        public MultiBufferSource bind(Object mesh, PoseStack poses, Object armature, int packedLight) {
            this.packedLight = packedLight;
            this.mesh = mesh;
            this.poses = poses;
            this.armature = armature;
            return source;
        }

        @Override public VertexConsumer getBuffer(RenderType type) {
            return source.getBuffer(type);
        }
    }

    public static MultiBufferSource begin(MultiBufferSource source, ItemStack stack, Object patch) {
        if (unavailable || source instanceof Capture || patch == null) return source;
        try {
            if (api == null) api = new Api();
            if (stack == null) {
                if (!(api.original.invoke(patch) instanceof LivingEntity entity)) return source;
                stack = entity.getMainHandItem();
            }
            if (!stack.hasTag()) return source;
            var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (id == null || !"efn".equals(id.getNamespace())) return source;
            return new Capture(source, stack, (boolean) api.firstPerson.invoke(patch));
        } catch (ReflectiveOperationException | LinkageError e) {
            unavailable = true;
            LogUtils.getLogger().warn("Nightfall skinned outline API unavailable", e);
            return source;
        }
    }

    public static MultiBufferSource finish(MultiBufferSource buffers, ResourceLocation texture) {
        if (!(buffers instanceof Capture c)) return buffers;
        render(c.stack, texture, c.poses, c.source, c.mesh, c.armature, c.firstPerson, c.packedLight);
        return c.source;
    }

    private static void render(ItemStack stack, ResourceLocation texture, PoseStack poses,
                              MultiBufferSource buffers, Object mesh, Object armature, boolean firstPerson, int packedLight) {
        if (unavailable || texture == null || !"efn".equals(texture.getNamespace())
                || mesh == null || armature == null || LHInternalShaders.getRenderTypeItemOutline() == null) return;
        var level = Minecraft.getInstance().level;
        int[] colors = ItemOutlineColor.getColors(stack, level);
        if (!ItemOutlineColor.hasOutline(colors)) return;
        var pack = OutlineShaderPack.current(false);
        if (pack == OutlineShaderPack.SHADOW) return;

        // 只采集一次模型快照，防止 Iris 合成前共享骨架已切换为其他玩家的姿势。
        boolean deferred = DeferredItemOutlines.shouldDefer(pack, false);
        var geometry = deferred ? new Triangles() : IMMEDIATE;
        geometry.size = 0;
        try {
            api.capture(mesh, armature, poses, geometry);
        } catch (ReflectiveOperationException | LinkageError e) {
            unavailable = true;
            LogUtils.getLogger().warn("Nightfall skinned outline API unavailable", e);
            return;
        }
        if (geometry.size == 0 || geometry.size % Triangles.TRIANGLE != 0) return;
        boolean powder = PowderOutline.isActive(stack, level);
        if (deferred) {
            DeferredItemOutlines.enqueue(poses, firstPerson, pack, (pose, output) ->
                    geometry.draw(texture, pose, output, colors[0], powder));
        } else {
            geometry.draw(texture, poses, buffers, colors[0], powder);
        }
        WeaponCoatingRenderer.render(stack, level, false, packedLight, buffers, vertices -> geometry.emit(vertices, 0, 0));
    }

    // 史诗战斗和 Avalon 均为可选依赖。启用 GPU 蒙皮时仍使用同一姿势下的模型。
    private static final class Api {
        private final Method original, firstPerson, matrices, drawPosed;
        private final Object drawing;

        Api() throws ReflectiveOperationException {
            var patch = Class.forName("yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch");
            original = patch.getMethod("getOriginal");
            firstPerson = patch.getMethod("isFirstPerson");
            var mesh = Class.forName("yesman.epicfight.api.client.model.SkinnedMesh");
            var function = Class.forName("yesman.epicfight.api.client.model.Mesh$DrawingFunction");
            var rig = Class.forName("yesman.epicfight.api.model.Armature");
            matrices = rig.getMethod("getPoseMatrices");
            drawing = function.getField("NEW_ENTITY").get(null);
            drawPosed = mesh.getMethod("drawPosed", PoseStack.class, VertexConsumer.class, function,
                    int.class, float.class, float.class, float.class, float.class, int.class, rig, matrices.getReturnType());
        }

        void capture(Object mesh, Object rig, PoseStack poses, VertexConsumer vertices) throws ReflectiveOperationException {
            drawPosed.invoke(mesh, poses, vertices, drawing, LightTexture.FULL_BRIGHT, 1f, 1f, 1f, 1f,
                    OverlayTexture.NO_OVERLAY, rig, matrices.invoke(rig));
        }
    }

    private static final class Triangles implements VertexConsumer {
        private static final int STRIDE = 6; // 视图空间 XYZ 坐标、UV 坐标、投影后的描边宽度
        private static final int TRIANGLE = STRIDE * 3;
        private float[] data = new float[STRIDE * 2048];
        private int size;

        @Override public VertexConsumer vertex(double x, double y, double z) {
            if (size + STRIDE > data.length) data = Arrays.copyOf(data, data.length * 2);
            data[size] = (float) x;
            data[size + 1] = (float) y;
            data[size + 2] = (float) z;
            return this;
        }

        @Override public VertexConsumer uv(float u, float v) {
            data[size + 3] = u;
            data[size + 4] = v;
            return this;
        }

        @Override public void endVertex() { size += STRIDE; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}

        private void measureWidths(float width) {
            // 刀刃穿过镜头时，限制模型空间偏移在屏幕上的放大幅度。
            // 保留裁剪空间 W 分量的符号，确保近裁剪面处的偏移插值正确。
            var projection = RenderSystem.getProjectionMatrix();
            var transform = new Matrix4f(projection).mul(RenderSystem.getModelViewMatrix());
            float limit = 0.0065F / Math.max(0.001F, Math.abs(projection.m11()));
            for (int i = 0; i < size; i += STRIDE) {
                float w = transform.m03() * data[i] + transform.m13() * data[i + 1]
                        + transform.m23() * data[i + 2] + transform.m33();
                data[i + 5] = Math.min(width, limit * w);
            }
        }

        private void emit(VertexConsumer target, int dx, int dy) {
            // 遮罩和描边缓冲区接收四边形，重复第三个顶点作为第四个顶点。
            for (int i = 0; i < size; i += TRIANGLE) {
                for (int corner = 0; corner < 4; corner++) {
                    int j = i + Math.min(corner, 2) * STRIDE;
                    float width = data[j + 5];
                    target.vertex(data[j] + dx * width, data[j + 1] + dy * width, data[j + 2],
                            1, 1, 1, 1, data[j + 3], data[j + 4], 0, 0, 0, 0, 1);
                }
            }
        }

        void draw(ResourceLocation texture, PoseStack poses, MultiBufferSource buffers, int color, boolean powder) {
            if (!(buffers instanceof MultiBufferSource.BufferSource source)) return;
            var model = poses.last().pose();
            if (Math.abs(model.determinant3x3()) < 1.0E-8F) return;
            var layers = ItemOutlineRenderType.MESH_LAYERS.apply(texture);
            int savedMask = RenderSystem.getShaderTexture(4);
            PowderRimRenderer.resetOutlineMask();
            try {
                var scale = model.getScale(new Vector3f());
                measureWidths(0.0125F * Math.max(scale.x, Math.max(scale.y, scale.z)));
                PowderRimRenderer.render(source, layers.mask(), color, powder, true, vertices -> emit(vertices, 0, 0));
                if (!PowderRimRenderer.hasOutlineMask()) return;
                var inverse = new Matrix4f(model).invert();
                var target = ItemOutlineVertexConsumer.forModel(source.getBuffer(layers.outline()),
                        color, inverse, 0, 0);
                for (int y = -1; y <= 1; y++) {
                    for (int x = -1; x <= 1; x++) {
                        if (x != 0 || y != 0) emit(target, x, y);
                    }
                }
                source.endBatch(layers.outline());
            } finally {
                PowderRimRenderer.resetOutlineMask();
                RenderSystem.setShaderTexture(4, savedMask);
            }
        }
    }
}
