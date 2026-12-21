package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import dev.lhkongyu.lhweaponstrengthen.data.loot.MobWeaponBinding;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalTool;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.Collection;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    // Mob.setItemSlot 在这里传入实际被替换的物品堆，装备变更事件中拿到的只是快照。
    @Inject(method = "onEquipItem", at = @At("TAIL"))
    private void lhweaponstrengthen$releaseSpawnWeapon(EquipmentSlot slot, ItemStack previous, ItemStack equipped,
                                                  CallbackInfo ci) {
        if (slot.getType() != EquipmentSlot.Type.HAND || previous == equipped) return;
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!(entity instanceof Mob) || entity.level().isClientSide) return;
        MobWeaponBinding.release(previous);
        MobWeaponBinding.checkHand(entity, equipped);
    }

	@Shadow @Nullable public abstract AttributeInstance getAttribute(Attribute p_21052_);

	@Shadow public abstract Collection<MobEffectInstance> getActiveEffects();

	@Shadow public int hurtTime;
	@Shadow public int hurtDuration;

	@Unique
	private static final ThreadLocal<DamageSource> CURRENT_SOURCE = new ThreadLocal<>();

	@Inject(method = "handleDamageEvent", at = @At("HEAD"), cancellable = true)
	private void lhweaponstrengthen$flashTimedDamage(DamageSource source, CallbackInfo callback) {
		if (!AbnormalTool.isTimedDamage(source)) return;
		if (this.hurtTime <= 0) {
			this.hurtDuration = 2;
			this.hurtTime = this.hurtDuration;
		}
		callback.cancel();
	}

	@Redirect(method = "hurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;broadcastDamageEvent(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
	private void lhweaponstrengthen$deferNonImpactFeedback(Level level, Entity target, DamageSource source) {
		if (!AbnormalTool.isApplyingNonImpactDamage(target, source)) level.broadcastDamageEvent(target, source);
	}

	@Inject(method = "playHurtSound", at = @At("HEAD"), cancellable = true)
	private void lhweaponstrengthen$skipTimedDamageSound(DamageSource source, CallbackInfo callback) {
		if (AbnormalTool.isTimedDamage(source)) callback.cancel();
	}

	@Redirect(method = "hurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;indicateDamage(DD)V"))
	private void lhweaponstrengthen$skipTimedDamageTilt(LivingEntity target, double x, double z) {
		if (!AbnormalTool.isApplyingNonImpactDamage(target)) target.indicateDamage(x, z);
	}

	@ModifyVariable(method = "hurt", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private float lh_miracle_road$modifyVariableAtDamage(float damage, DamageSource source) {
		if (damage < 0) {
			return damage;
		}

		if (source.getEntity() instanceof Player player) {
			if (source.is(DamageTypeTags.IS_PROJECTILE)) {
				var attribute = ((AttributeInstanceAccess) player.getAttribute(LHWeaponStrengthenAttributes.RANGED_DAMAGE));
                if (attribute != null) {
                    damage = (float) attribute.lh_miracle_road$computeIncreasedValueForInitial(damage,
                            DustInfusion.rangedAdjustment(player, source.getDirectEntity()));
                }
            }
		}
		return damage;
	}

	@ModifyVariable(method = "heal", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private float lh_miracle_road$modifyVariableAtHeal(float amount) {
		if (amount < 0) {
			return amount;
		}

		if (((LivingEntity) (Object) this) instanceof Player player) {
			var attribute = ((AttributeInstanceAccess) player.getAttribute(LHWeaponStrengthenAttributes.HEALING));
            if (attribute != null) {
                amount = (float) attribute.lh_miracle_road$computeIncreasedValueForInitial(amount);
            }
        }
		return amount;
	}

	@Inject(method = "getJumpPower", at = @At("RETURN"), cancellable = true)
	private void lh_miracle_road$injectAtGetJumpVelocity(CallbackInfoReturnable<Float> cir) {
		if (((LivingEntity) (Object) this) instanceof Player player) {
			var attribute = ((AttributeInstanceAccess) player.getAttribute(LHWeaponStrengthenAttributes.JUMP));
            if (attribute != null) {
                cir.setReturnValue((float) attribute.lh_miracle_road$computeIncreasedValueForInitial(cir.getReturnValueF()));
            }
        }
	}

	@ModifyVariable(method = "calculateFallDamage", at = @At("STORE"), ordinal = 2)
	private float lh_miracle_road$modifyVariableAtComputeFallDamage(float reduction) {
		if (((LivingEntity) (Object) this) instanceof Player player) {
			var attribute = ((AttributeInstanceAccess) player.getAttribute(LHWeaponStrengthenAttributes.JUMP));
            if (attribute != null) {
                reduction += (float) ((attribute.lh_miracle_road$computeIncreasedValueForInitial(1.0f) - 1.0f) * 10.0f);
            }

		}
		return reduction;
	}

	@ModifyArg(method = "getDamageAfterArmorAbsorb", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(FFF)F"), index = 1)
	private float modifyArmor(float armor) {
		DamageSource source = CURRENT_SOURCE.get();
		if (source == null) return armor;
		if (source.getEntity() instanceof LivingEntity attacker) {
			var attribute = ((AttributeInstanceAccess) attacker.getAttribute(LHWeaponStrengthenAttributes.ARMOR_PENETRATION));

			if (attribute != null) {
				double penetration = attribute.lh_miracle_road$computeIncreasedValueForInitial(1) - 1;
				penetration = Mth.clamp(penetration, 0F, 1F);
				armor *= (float) (1F - penetration);
			}
		}
		return armor;
	}

	@Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD")
	) private void captureSource(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
		CURRENT_SOURCE.set(source);
	}

	@Inject(method = "getDamageAfterArmorAbsorb", at = @At("RETURN"))
	private void clearSource(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
		CURRENT_SOURCE.remove();
	}

}

