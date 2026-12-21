package dev.lhkongyu.lhweaponstrengthen.client.particle.poison;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public final class PoisonSpewParticle extends PoisonParticle {
    public PoisonSpewParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                              double xd, double yd, double zd) {
        super(level, x, y, z, sprites, xd, yd, zd);
        this.quadSize = 0.19F * (0.85F + random.nextFloat() * 0.3F);
        this.lifetime = 15;
        this.gravity = -0.08F;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new PoisonSpewParticle(level, x, y, z, sprites, dx, dy, dz);
        }
    }
}
