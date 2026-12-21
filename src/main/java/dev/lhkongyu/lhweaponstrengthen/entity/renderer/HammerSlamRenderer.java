package dev.lhkongyu.lhweaponstrengthen.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lhkongyu.lhweaponstrengthen.entity.hammer.HammerSlamEntity;
import dev.lhkongyu.lhweaponstrengthen.entity.hammer.HammerSlamPattern;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;

public final class HammerSlamRenderer extends EntityRenderer<HammerSlamEntity> {
    private final BlockRenderDispatcher blocks;

    public HammerSlamRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(HammerSlamEntity wave, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        for (var tile : wave.tiles()) {
            float age = wave.tickCount + partialTick - tile.delay();
            if (age < 0) continue;

            float lift = tile.lift(age);
            BlockPos ground = tile.ground();
            double x = ground.getX() + 0.5 - wave.getX();
            double y = ground.getY() - wave.getY();
            double z = ground.getZ() + 0.5 - wave.getZ();
            if (lift > 0.015F) {
                int light = LevelRenderer.getLightColor(wave.level(), BlockPos.containing(ground.getX() + 0.5,
                        tile.surfaceY() + lift + 0.06, ground.getZ() + 0.5));
                pose.pushPose();
                pose.translate(x, y + tile.coverOffset() + lift, z);
                pose.scale(0.92F, 1.0F, 0.92F);
                pose.translate(-0.5, 0, -0.5);
                blocks.renderSingleBlock(tile.state(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }

            if (tile.soulFire() && age < HammerSlamPattern.FIRE_TICKS) {
                float flameHeight = 0.72F * Math.min(1.0F, (HammerSlamPattern.FIRE_TICKS - age) / 8.0F);
                pose.pushPose();
                pose.translate(x, y + tile.height() + lift + 0.005, z);
                pose.scale(0.84F, flameHeight, 0.84F);
                pose.translate(-0.5, 0, -0.5);
                blocks.renderSingleBlock(Blocks.SOUL_FIRE.defaultBlockState(), pose, buffers,
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(HammerSlamEntity wave) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
