package dev.lhkongyu.lhweaponstrengthen.client.particle.lightning;

import dev.lhkongyu.lhweaponstrengthen.client.particle.AbstractSheetParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public class LightningArcParticle extends AbstractSheetParticle {
    public LightningArcParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                                double xd, double yd, double zd) {
        super(level, x, y, z, sprites, xd, yd, zd);
        this.quadSize = 0.24F * (0.9F + random.nextFloat() * 0.2F);
        this.lifetime = 7;
        this.hasPhysics = false;
        this.roll = this.oRoll = (random.nextFloat() - 0.5F) * 0.4F;
    }

    @Override
    protected ParticleRenderType renderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new LightningArcParticle(level, x, y, z, sprites, dx, dy, dz);
        }
    }
}
