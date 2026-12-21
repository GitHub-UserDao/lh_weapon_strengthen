package dev.lhkongyu.lhweaponstrengthen.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lhkongyu.lhweaponstrengthen.client.render.DustCoatingAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class DustCoatingHeldItemMixin {
    @Shadow @Final private ItemInHandRenderer itemInHandRenderer;

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void lh_miracle_road$renderCoatingStack(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
                                                    HumanoidArm arm, PoseStack poses, MultiBufferSource buffers,
                                                    int light, CallbackInfo ci) {
        if (!(entity instanceof Player player)
                || !(((ItemInHandLayer<?, ?>) (Object) this).getParentModel() instanceof PlayerModel<?> model)) return;
        var frame = DustCoatingAnimation.frame(player, Minecraft.getInstance().getFrameTime());
        if (frame == null) return;
        ItemStack renderedStack = frame.stack(arm);
        if (renderedStack.isEmpty()) {
            ci.cancel();
            return;
        }

        float side = DustCoatingAnimation.side(arm);
        poses.pushPose();
        try {
            if (frame.isPowderArm(arm)) {
                model.translateToHand(arm, poses);
                poses.translate(-side / 16.0F, 0.625F, -0.125F);
            } else {
                // 采样手部握持位置，忽略手部旋转变化。
                PoseStack grip = new PoseStack();
                model.translateToHand(arm, grip);
                grip.translate(-side / 16.0F, 0.625F, -0.125F);
                Vector3f position = grip.last().pose().getTranslation(new Vector3f());
                poses.translate(position.x(), position.y(), position.z());
                poses.mulPose(DustCoatingAnimation.weaponRotation(player, model, arm, frame));
            }
            poses.mulPose(Axis.XP.rotationDegrees(-90.0F));
            poses.mulPose(Axis.YP.rotationDegrees(180.0F));
            itemInHandRenderer.renderItem(player, renderedStack, context, arm == HumanoidArm.LEFT,
                    poses, buffers, light);
        } finally {
            poses.popPose();
        }
        ci.cancel();
    }
}
