package dev.lhkongyu.lhweaponstrengthen.abnormal;

import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

public final class BlackFlameDamageSource extends DamageSource {
    public BlackFlameDamageSource(LivingEntity attacker) {
        super(attacker.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(SpellDamageTypes.FLAME_MAGIC), attacker);
    }
}
