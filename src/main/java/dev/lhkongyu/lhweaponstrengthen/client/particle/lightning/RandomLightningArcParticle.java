package dev.lhkongyu.lhweaponstrengthen.client.particle.lightning;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** 每道电弧独立决定朝向和分叉的左右方向，播放期间不重新抽取。 */
public final class RandomLightningArcParticle extends LightningArcParticle {
    private final boolean mirrored;

    private RandomLightningArcParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                                       double dx, double dy, double dz) {
        super(level, x, y, z, sprites, dx, dy, dz);
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        mirrored = random.nextBoolean();
    }

    @Override protected float getU0() { return mirrored ? super.getU1() : super.getU0(); }
    @Override protected float getU1() { return mirrored ? super.getU0() : super.getU1(); }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new RandomLightningArcParticle(level, x, y, z, sprites, dx, dy, dz);
        }
    }
}
