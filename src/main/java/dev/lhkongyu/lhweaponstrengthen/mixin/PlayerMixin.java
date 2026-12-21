package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(Player.class)
public abstract class PlayerMixin {

//	@Inject(method = "createAttributes", at = @At("RETURN"))
//	private static void createAttributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
//		cir.getReturnValue()
//				.add(LHWeaponStrengthenAttributes.BURDEN)
//				.add(LHWeaponStrengthenAttributes.HEAVY)
//				.add(LHWeaponStrengthenAttributes.RANGED_DAMAGE)
//				.add(LHWeaponStrengthenAttributes.HEALING)
//				.add(LHWeaponStrengthenAttributes.HUNGER)
//				.add(LHWeaponStrengthenAttributes.INIT_DIFFICULTY_LEVEL)
//				.add(LHWeaponStrengthenAttributes.JUMP);
//	}

	@Inject(method = "getDigSpeed(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)F", at = @At("RETURN"), cancellable = true,remap = false)
	private void lh_miracle_road$injectMiningSpeed(BlockState state, @Nullable BlockPos pos, CallbackInfoReturnable<Float> cir) {
		if (((LivingEntity) (Object) this) instanceof Player player) {
			var attribute = ((AttributeInstanceAccess) player.getAttribute(LHWeaponStrengthenAttributes.MINING_SPEED));
			cir.setReturnValue((float) attribute.lh_miracle_road$computeIncreasedValueForInitial(cir.getReturnValueF()));
		}
	}

	@ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private float lh_miracle_road$causeFoodExhaustionUpdate(float amount) {
		if (amount < 0) {
			return amount;
		}

		if (((LivingEntity) (Object) this) instanceof Player player) {
			var attribute = ((AttributeInstanceAccess) player.getAttribute(LHWeaponStrengthenAttributes.HUNGER));
			amount = (float) attribute.lh_miracle_road$computeDecreasedValueForInitial(amount);
		}
		return amount;
	}

}
