package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.client.render.DustCoatingAnimation;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerDustCoatingPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void lh_miracle_road$coatWeaponPose(LivingEntity entity, float limbSwing, float limbSwingAmount,
                                               float ageInTicks, float headYaw, float headPitch, CallbackInfo ci) {
        if (entity instanceof Player player) {
            DustCoatingAnimation.poseModel(player, (PlayerModel<?>) (Object) this);
        }
    }
}
