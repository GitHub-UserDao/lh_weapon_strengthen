package dev.lhkongyu.lhweaponstrengthen.tool;

import dev.lhkongyu.lhweaponstrengthen.abnormal.BlackFlameDamageSource;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.PhotonParticleOption;
import dev.lhkongyu.lhweaponstrengthen.compat.IronsSpellbooksCompat;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypeTagGenerator;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

import static dev.lhkongyu.lhweaponstrengthen.registry.GemVisualRegistry.getColor;

public final class GemVisualTool {
    private GemVisualTool() {}

    public static PhotonParticleOption photonTrail(int rgb) {
        return new PhotonParticleOption((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F,
                (rgb & 0xFF) / 255.0F, 0.65F, 0);
    }

    public static int getMagicDamageColor(DamageSource source) {
        if (source instanceof BlackFlameDamageSource) return getColor(NameTool.BLACK_FLAME);
        if (source.is(SpellDamageTypes.FLAME_MAGIC) || source.is(SpellDamageTypeTagGenerator.FLAME_MAGIC)) {
            return getColor(NameTool.FLAME);
        }
        if (source.is(SpellDamageTypes.LIGHTNING_MAGIC) || source.is(SpellDamageTypeTagGenerator.LIGHTNING_MAGIC)) {
            return getColor(NameTool.LIGHTNING);
        }
        if (source.is(SpellDamageTypes.DARK_MAGIC) || source.is(SpellDamageTypeTagGenerator.DARK_MAGIC)) {
            return getColor(NameTool.DARK);
        }
        if (source.is(SpellDamageTypes.HOLY_MAGIC) || source.is(SpellDamageTypeTagGenerator.HOLY_MAGIC)) {
            return getColor(NameTool.HOLY);
        }
        if (source.is(SpellDamageTypes.SOUL_MAGIC) || source.is(SpellDamageTypeTagGenerator.SOUL_MAGIC)) {
            return getColor(NameTool.SOUL);
        }

        String spellGem = IronsSpellbooksCompat.getDamageGem(source);
        if (spellGem != null) return getColor(spellGem);
        if (source.is(DamageTypeTags.IS_FIRE)) return getColor(NameTool.FLAME);
        if (source.is(DamageTypes.FREEZE) || source.is(DamageTypeTags.IS_FREEZING)) return getColor(NameTool.ICE);
        if (source.is(DamageTypes.LIGHTNING_BOLT) || source.is(DamageTypeTags.IS_LIGHTNING)) return getColor(NameTool.LIGHTNING);
        return 0;
    }
}
