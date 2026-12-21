package dev.lhkongyu.lhweaponstrengthen.client.particle.soul;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public final class FastSoulParticle extends SoulParticle {
    private FastSoulParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                             double dx, double dy, double dz) {
        super(level, x, y, z, sprites, dx, dy, dz, -1);
        lifetime = 10; // 包括初始帧在内，每刻播放一帧。
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new FastSoulParticle(level, x, y, z, sprites, dx, dy, dz);
        }
    }
}
