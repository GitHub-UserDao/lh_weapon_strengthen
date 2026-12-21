package dev.lhkongyu.lhweaponstrengthen.renderType;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.OutlineShaderPack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** 等 Iris 完成世界画面合成后，复用常规描边着色器。 */
@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID, value = Dist.CLIENT)
public final class DeferredItemOutlines {
    private record Draw(PoseStack pose, Matrix4f projection, Matrix4f modelView, float slopeLimit,
                        BiConsumer<PoseStack, MultiBufferSource> render) {}

    private static final List<Draw> QUEUE = new ArrayList<>();
    private static MultiBufferSource.BufferSource buffers;
    private static boolean inLevel;
    private static boolean drawing;
    private static float slopeLimit;

    private DeferredItemOutlines() {}

    public static void beginLevel() {
        QUEUE.clear();
        PowderRimRenderer.resetOutlineMask();
        inLevel = OutlineShaderPack.available();
    }

    public static void endLevel() {
        inLevel = false;
        // 自定义手部渲染器可能替换原版光照贴图调用。
        flush();
    }

    // 即使关闭光影包，Oculus 仍可能批量绘制实体。
    // 不能假定八个偏移副本一定会在不透明模型之前绘制。
    public static boolean shouldDefer(OutlineShaderPack pack, boolean gui) {
        return !gui && inLevel && !drawing && pack != OutlineShaderPack.SHADOW;
    }

    static float slopeLimit() {
        return slopeLimit;
    }

    public static boolean drawing() {
        return drawing;
    }

    public static void enqueue(PoseStack pose, boolean firstPerson, OutlineShaderPack pack,
                               BiConsumer<PoseStack, MultiBufferSource> render) {
        var snapshot = new PoseStack();
        snapshot.last().pose().set(pose.last().pose());
        snapshot.last().normal().set(pose.last().normal());
        var projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        boolean shaders = pack == OutlineShaderPack.WORLD;
        if (shaders && firstPerson) projection.translateLocal(0.0F, 0.0F, -0.0004F);
        // Iris 会压缩手部深度，世界空间的深度容差要保持较小，确保遮挡正确。
        float limit = shaders ? (firstPerson ? 0.0015F : 0.00006F) : 0.0F;
        QUEUE.add(new Draw(snapshot, projection, new Matrix4f(RenderSystem.getModelViewMatrix()), limit, render));
    }

    @SubscribeEvent
    public static void afterLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) flush();
    }

    public static void flush() {
        if (QUEUE.isEmpty() || drawing) return;
        if (buffers == null) buffers = MultiBufferSource.immediate(new BufferBuilder(16384));
        var projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var sorting = RenderSystem.getVertexSorting();
        var view = RenderSystem.getModelViewStack();
        var shader = RenderSystem.getShader();
        int texture = RenderSystem.getShaderTexture(0);
        int maskTexture = RenderSystem.getShaderTexture(4);
        drawing = true;
        view.pushPose();
        try {
            for (Draw draw : QUEUE) {
                PowderRimRenderer.resetOutlineMask();
                slopeLimit = draw.slopeLimit;
                RenderSystem.setProjectionMatrix(draw.projection, sorting);
                view.last().pose().set(draw.modelView);
                RenderSystem.applyModelViewMatrix();
                draw.render.accept(draw.pose, buffers);
                buffers.endBatch();
            }
        } finally {
            drawing = false;
            slopeLimit = 0.0F;
            PowderRimRenderer.resetOutlineMask();
            QUEUE.clear();
            view.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
            RenderSystem.setShaderTexture(0, texture);
            RenderSystem.setShaderTexture(4, maskTexture);
            RenderSystem.setShader(() -> shader);
        }
    }
}
