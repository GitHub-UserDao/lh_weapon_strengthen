package dev.lhkongyu.lhweaponstrengthen.renderType;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.util.Mth;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;

public final class ItemOutlineVertexConsumer extends VertexConsumerWrapper {
    private final int red;
    private final int green;
    private final int blue;
    private final int alpha;
    private final Matrix4f viewToModel;
    private final Vector3f modelPosition;
    private final float offsetX;
    private final float offsetY;
    private final int outlineOffsetX;
    private final int outlineOffsetY;
    private final PowderOutline.Projection powderProjection;
    private final Vector3f viewPosition;

    public ItemOutlineVertexConsumer(VertexConsumer delegate, int argb) {
        this(delegate, argb, null, 0.0F, 0.0F);
    }

    public static ItemOutlineVertexConsumer forOutline(VertexConsumer delegate, int argb,
                                                      float offsetX, float offsetY) {
        return new ItemOutlineVertexConsumer(delegate, argb, null, offsetX, offsetY);
    }

    public static ItemOutlineVertexConsumer forModel(VertexConsumer delegate, int argb,
                                                     Matrix4f viewToModel, float offsetX, float offsetY) {
        return new ItemOutlineVertexConsumer(delegate, argb, viewToModel, offsetX, offsetY);
    }

    static ItemOutlineVertexConsumer forPowder(VertexConsumer delegate, int argb,
                                               PowderOutline.Projection projection,
                                               float offsetX, float offsetY, float radius) {
        return new ItemOutlineVertexConsumer(delegate, argb, null, projection, offsetX, offsetY, radius, 0.0F);
    }

    private ItemOutlineVertexConsumer(VertexConsumer delegate, int argb,
                                      Matrix4f viewToModel, float offsetX, float offsetY) {
        this(delegate, argb, viewToModel, null, offsetX, offsetY, offsetX, offsetY);
    }

    private ItemOutlineVertexConsumer(VertexConsumer delegate, int argb, @Nullable Matrix4f viewToModel,
                                      @Nullable PowderOutline.Projection powderProjection,
                                      float offsetX, float offsetY, float sampleX, float sampleY) {
        super(delegate);
        this.alpha = argb >>> 24 & 255;
        this.red = argb >>> 16 & 255;
        this.green = argb >>> 8 & 255;
        this.blue = argb & 255;
        this.viewToModel = viewToModel;
        this.modelPosition = viewToModel == null ? null : new Vector3f();
        this.powderProjection = powderProjection;
        this.viewPosition = powderProjection == null ? null : new Vector3f();
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        // 这些渲染类型不使用光照贴图，可以用 UV2 传递描边数据。
        this.outlineOffsetX = pack(sampleX);
        this.outlineOffsetY = pack(sampleY);
    }

    @Override
    public void vertex(float x, float y, float z, float red, float green, float blue, float alpha,
                       float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
        if (powderProjection != null) {
            writePowderVertex(x, y, z, u, v);
            return;
        }
        if (viewToModel == null) {
            parent.vertex(x, y, z, red, green, blue, alpha, u, v, overlay, light, normalX, normalY, normalZ);
            return;
        }
        // 与烘焙物品的四边形不同，ModelPart 提供的顶点已经过变换。
        viewToModel.transformPosition(x, y, z, modelPosition);
        parent.vertex(x + offsetX, y + offsetY, z)
                .color(this.red, this.green, this.blue, this.alpha)
                .uv(u, v)
                .overlayCoords(pack(modelPosition.x + modelPosition.z * 0.17F),
                        pack(modelPosition.y + modelPosition.z * 0.10F))
                .uv2(outlineOffsetX, outlineOffsetY).normal(normalX, normalY, normalZ).endVertex();
    }

    @Override
    public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float red, float green, float blue,
                            float alpha, int light, int overlay, boolean readExistingColor) {
        int[] data = quad.getVertices();
        int stride = data.length / 4;
        if (data.length % 4 != 0 || stride < 6) return;

        // 利用空闲的叠加层 UV 通道传递数据，使高光随物品一起旋转。
        for (int i = 0; i < data.length; i += stride) {
            float x = Float.intBitsToFloat(data[i]);
            float y = Float.intBitsToFloat(data[i + 1]);
            float z = Float.intBitsToFloat(data[i + 2]);
            float u = Float.intBitsToFloat(data[i + 4]);
            float v = Float.intBitsToFloat(data[i + 5]);
            if (powderProjection != null) {
                pose.pose().transformPosition(x, y, z, viewPosition);
                writePowderVertex(viewPosition.x, viewPosition.y, viewPosition.z, u, v);
                continue;
            }
            parent.vertex(pose.pose(), x, y, z)
                    .color(this.red, this.green, this.blue, this.alpha)
                    .uv(u, v)
                    .overlayCoords(pack(x + z * 0.17F), pack(y + z * 0.10F))
                    .uv2(outlineOffsetX, outlineOffsetY)
                    .normal(0.0F, 0.0F, 1.0F)
                    .endVertex();
        }
    }

    private void writePowderVertex(float x, float y, float z, float u, float v) {
        float outlineX = x + offsetX;
        float outlineY = y + offsetY;
        // 边缘重叠时，在同一渲染位置采样纹理条带的同一列。
        parent.vertex(outlineX, outlineY, z)
                .color(red, green, blue, alpha).uv(u, v)
                .overlayCoords(pack((outlineX - powderProjection.x()) * powderProjection.inverseScale()),
                        pack((outlineY - powderProjection.y()) * powderProjection.inverseScale()))
                .uv2(outlineOffsetX, outlineOffsetY).normal(0.0F, 0.0F, 1.0F).endVertex();
    }

    private static int pack(float value) {
        return Math.round(Mth.clamp(value, -7.5F, 7.5F) * 4096.0F);
    }
}
