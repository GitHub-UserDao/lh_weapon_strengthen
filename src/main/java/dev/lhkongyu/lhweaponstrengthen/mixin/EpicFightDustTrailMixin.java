package dev.lhkongyu.lhweaponstrengthen.mixin;

import dev.lhkongyu.lhweaponstrengthen.client.render.EpicFightDustTrail;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.data.ClientData;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = {
        "yesman.epicfight.client.particle.TrailParticle",
        "yesman.epicfight.client.particle.AbstractTrailParticle"
}, remap = false)
public abstract class EpicFightDustTrailMixin {
    @Unique private EpicFightDustTrail lhweaponstrengthen$dustTrail;

    @Inject(method = "makeTrailEdges(Ljava/util/List;Ljava/util/List;Ljava/util/List;)V",
            at = @At("TAIL"), require = 0)
    private void lhweaponstrengthen$emitDust(List<Vec3> starts, List<Vec3> ends, List<?> destination, CallbackInfo ci) {
        var rules = ClientData.getEquipmentRules();
        if (!(rules == null ? LHWeaponStrengthenConfig.COMMON.ENABLE_BLADE_TRAIL_PARTICLES.get()
                : rules.bladeTrailParticlesEnabled())) return;
        if (lhweaponstrengthen$dustTrail == null) {
            lhweaponstrengthen$dustTrail = EpicFightDustTrail.bind(this);
        }
        lhweaponstrengthen$dustTrail.emit(starts, ends, destination);
    }
}
