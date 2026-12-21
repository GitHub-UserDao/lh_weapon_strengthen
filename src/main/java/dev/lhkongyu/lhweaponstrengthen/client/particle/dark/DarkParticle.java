package dev.lhkongyu.lhweaponstrengthen.client.particle.dark;

import dev.lhkongyu.lhweaponstrengthen.client.particle.AbstractSheetParticle;
import net.minecraft.util.RandomSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class DarkParticle extends AbstractSheetParticle {

    public static float randomScale(RandomSource random) {
        return random.nextFloat() * 1.75F + 1.0F;
    }

    public DarkParticle(ClientLevel level, double x, double y, double z, SpriteSet spriteSet, double xd, double yd, double zd) {
        super(level, x, y, z, spriteSet, xd, yd, zd);
        this.scale(randomScale(this.random));
        this.lifetime = 12 + (int)(Math.random() * (double)6.0F);
        this.gravity = -0.175F;
        this.hasPhysics = false;

    }

    protected ParticleRenderType renderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprite;

        public Provider(SpriteSet spriteSet) {
            this.sprite = spriteSet;
        }

        public Particle createParticle(SimpleParticleType particleType, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new DarkParticle(level, x, y, z, this.sprite, dx, dy, dz);
        }
    }
}
