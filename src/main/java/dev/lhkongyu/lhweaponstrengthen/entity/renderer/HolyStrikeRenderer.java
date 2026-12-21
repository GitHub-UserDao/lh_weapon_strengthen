package dev.lhkongyu.lhweaponstrengthen.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lhkongyu.lhweaponstrengthen.entity.magic.HolyStrikeEntity;
import dev.lhkongyu.lhweaponstrengthen.renderType.CommonRenderType;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class HolyStrikeRenderer extends EntityRenderer<HolyStrikeEntity> {
    private static final float BEAM_HALF_WIDTH = 1.25F;
    private static final ResourceLocation[] TEXTURES = {
            LHWeaponStrengthenTool.resourceLocationId("textures/entity/holy/holy_strike_1.png"),
            LHWeaponStrengthenTool.resourceLocationId("textures/entity/holy/holy_strike_2.png"),
            LHWeaponStrengthenTool.resourceLocationId("textures/entity/holy/holy_strike_3.png"),
            LHWeaponStrengthenTool.resourceLocationId("textures/entity/holy/holy_strike_4.png"),
            LHWeaponStrengthenTool.resourceLocationId("textures/entity/holy/holy_strike_5.png"),
            LHWeaponStrengthenTool.resourceLocationId("textures/entity/holy/holy_strike_6.png")
    };

    public HolyStrikeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HolyStrikeEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        float height = entity.getBbHeight();
        float descent = Mth.clamp((entity.tickCount + partialTick) / HolyStrikeEntity.IMPACT_TICK, 0.0F, 1.0F);
        float bottom = height * (1.0F - descent);

        poseStack.pushPose();
        float cameraYaw = Minecraft.getInstance().gameRenderer.getMainCamera().getYRot();
        poseStack.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer vertices = bufferSource.getBuffer(CommonRenderType.magicBeam(getTextureLocation(entity)));
        vertex(vertices, pose, -BEAM_HALF_WIDTH, bottom, 0.0F, 1.0F);
        vertex(vertices, pose, BEAM_HALF_WIDTH, bottom, 1.0F, 1.0F);
        vertex(vertices, pose, BEAM_HALF_WIDTH, height, 1.0F, 0.0F);
        vertex(vertices, pose, -BEAM_HALF_WIDTH, height, 0.0F, 0.0F);
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float u, float v) {
        vertices.vertex(pose.pose(), x, y, 0.0F).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0.0F, 0.0F, 1.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(HolyStrikeEntity entity) {
        return TEXTURES[Mth.clamp(entity.tickCount, 0, TEXTURES.length - 1)];
    }
}
