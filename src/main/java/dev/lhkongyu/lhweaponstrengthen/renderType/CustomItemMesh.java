package dev.lhkongyu.lhweaponstrengthen.renderType;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.util.Arrays;

/** 记录一个自定义物品材质层已变换的 XYZ、UV，供遮罩、描边和附着粒子复用。 */
final class CustomItemMesh implements VertexConsumer {
    private static final int STRIDE = 6;
    private static final int MAX_VERTICES = 65536;
    private final ResourceLocation texture;
    private final int corners;
    private float[] data = new float[STRIDE * 128];
    private int size;
    private boolean invalid, hasPosition, hasUv, hidden;
    private boolean skipFace;

    CustomItemMesh(ResourceLocation texture, int corners) {
        this.texture = texture;
        this.corners = corners;
    }

    ItemOutlineRenderType.MeshLayers layers() {
        return ItemOutlineRenderType.MESH_LAYERS.apply(texture);
    }

    boolean complete() {
        return !invalid && !hasPosition && !hasUv && size > 0 && size % (STRIDE * corners) == 0;
    }

    @Override public VertexConsumer vertex(double x, double y, double z) {
        if (invalid) return this;
        if (size >= MAX_VERTICES * STRIDE) {
            invalid = true;
            return this;
        }
        if (size == data.length) data = Arrays.copyOf(data, size * 2);
        data[size] = (float) x;
        data[size + 1] = (float) y;
        data[size + 2] = (float) z;
        hasPosition = Float.isFinite(data[size]) && Float.isFinite(data[size + 1]) && Float.isFinite(data[size + 2]);
        return this;
    }

    @Override public VertexConsumer uv(float u, float v) {
        if (invalid || !hasPosition) {
            invalid = true;
            return this;
        }
        data[size + 3] = u;
        data[size + 4] = v;
        hasUv = Float.isFinite(u) && Float.isFinite(v);
        return this;
    }

    @Override public VertexConsumer color(int r, int g, int b, int a) {
        hidden = a == 0;
        return this;
    }

    @Override public void endVertex() {
        if (invalid) return;
        if (!hasPosition || !hasUv) {
            invalid = true;
            return;
        }
        skipFace |= hidden;
        hidden = hasPosition = hasUv = false;
        size += STRIDE;
        if (size % (corners * STRIDE) == 0 && skipFace) {
            size -= corners * STRIDE;
            skipFace = false;
        }
    }

    @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
    @Override public VertexConsumer uv2(int u, int v) { return this; }
    @Override public VertexConsumer normal(float x, float y, float z) { return this; }
    @Override public void defaultColor(int r, int g, int b, int a) {}
    @Override public void unsetDefaultColor() {}

    // 与蒙皮武器相同，限制靠近镜头的顶点偏移，避免近裁剪面处轮廓突然铺满屏幕。
    void measureWidths(Matrix4f transform, float limit, float thickness) {
        for (int i = 0; i < size; i += STRIDE) {
            float w = transform.m03() * data[i] + transform.m13() * data[i + 1]
                    + transform.m23() * data[i + 2] + transform.m33();
            data[i + 5] = Math.min(thickness, limit * w);
        }
    }

    // 三角形重复最后一个顶点，以便复用四边形采样和描边。
    void emit(VertexConsumer target, int dx, int dy) {
        for (int face = 0; face < size; face += STRIDE * corners) {
            for (int corner = 0; corner < 4; corner++) {
                int i = face + Math.min(corner, corners - 1) * STRIDE;
                float width = data[i + 5];
                target.vertex(data[i] + dx * width, data[i + 1] + dy * width, data[i + 2],
                        1, 1, 1, 1, data[i + 3], data[i + 4], 0, 0, 0, 0, 1);
            }
        }
    }

    void emitMask(VertexConsumer target) {
        for (int face = 0; face < size; face += STRIDE * corners) {
            for (int corner = 0; corner < 4; corner++) {
                int i = face + Math.min(corner, corners - 1) * STRIDE;
                target.vertex(data[i], data[i + 1], data[i + 2]).uv(data[i + 3], data[i + 4]).endVertex();
            }
        }
    }
}
