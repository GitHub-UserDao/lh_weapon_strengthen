package dev.lhkongyu.lhweaponstrengthen.renderType;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.LHInternalShaders;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.function.Consumer;

public final class PowderOutline {
    private static final float MAX_REACH = 3.15F / 16.0F;
    private static final int SHELL_COUNT = 6;
    private static final float DIAGONAL = (float) Math.sqrt(0.5D);
    private static final float[][] DIRECTIONS = {
            {1, 0}, {DIAGONAL, DIAGONAL}, {0, 1}, {-DIAGONAL, DIAGONAL},
            {-1, 0}, {-DIAGONAL, -DIAGONAL}, {0, -1}, {DIAGONAL, -DIAGONAL}
    };

    private PowderOutline() {
    }

    public static boolean isActive(ItemStack stack, @Nullable Level level) {
        return level != null && (PowderRimRenderer.isReady() || LHInternalShaders.getPowder() != null)
                && DustInfusion.getActive(stack, level.getGameTime()) != null;
    }

    /** 延迟绘制描边时，已合成的画面上不能出现未经遮罩裁剪的模型副本。 */
    public static boolean prepareOutline(Matrix4f pose, MultiBufferSource buffers, boolean trident, int color,
                                         boolean powder, Consumer<VertexConsumer> emitModel) {
        if (!powder && !DeferredItemOutlines.drawing()) return true;
        boolean rendered = PowderRimRenderer.render(buffers, trident, color, powder, emitModel);
        if (DeferredItemOutlines.drawing()) return PowderRimRenderer.hasOutlineMask();
        if (rendered || LHInternalShaders.getPowder() == null) return true;
        var fallback = trident ? ItemOutlineRenderType.getTridentPowderOutline() : ItemOutlineRenderType.getPowderOutline();
        renderFallback(pose, buffers.getBuffer(fallback), color, emitModel);
        return true;
    }

    private static void renderFallback(Matrix4f pose, VertexConsumer target, int color, Consumer<VertexConsumer> emitModel) {
        Vector3f scale = pose.getScale(new Vector3f());
        float size = Math.max(scale.x, Math.max(scale.y, scale.z));
        if (size < 1.0E-6F) return;

        Projection projection = new Projection(pose.m30(), pose.m31(), 1.0F / size);
        // 衰减曲线两端的值均为零，内描边由原有宝石图层绘制。
        for (int ring = SHELL_COUNT - 2; ring > 0; ring--) {
            float radius = ring / (float) (SHELL_COUNT - 1);
            float offset = (0.1F + 0.9F * radius) * size * MAX_REACH;
            for (float[] direction : DIRECTIONS) {
                emitModel.accept(ItemOutlineVertexConsumer.forPowder(target, color, projection,
                        direction[0] * offset, direction[1] * offset, radius));
            }
        }
    }

    record Projection(float x, float y, float inverseScale) {
    }
}
