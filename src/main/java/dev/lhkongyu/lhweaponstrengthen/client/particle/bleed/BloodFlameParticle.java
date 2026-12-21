package dev.lhkongyu.lhweaponstrengthen.client.particle.bleed;

import dev.lhkongyu.lhweaponstrengthen.client.particle.fire.FireParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public final class BloodFlameParticle extends FireParticle {
    public BloodFlameParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                              double xd, double yd, double zd) {
        super(level, x, y, z, sprites, xd, yd, zd);
        this.quadSize = 0.20F * (0.85F + random.nextFloat() * 0.3F);
        this.lifetime = 7; // 从第 0 帧到第 7 帧，每刻播放一帧。
        this.gravity = -0.11F;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new BloodFlameParticle(level, x, y, z, sprites, dx, dy, dz);
        }
    }
}
