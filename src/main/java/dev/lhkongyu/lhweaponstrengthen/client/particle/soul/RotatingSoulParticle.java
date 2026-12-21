package dev.lhkongyu.lhweaponstrengthen.client.particle.soul;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class RotatingSoulParticle extends SoulParticle {
    private static final int TICKS_PER_FRAME = 3;
    private static final int LOOP_START = 2;
    private static final int LOOP_END = 7;
    private static final int LAST_FRAME = 10;
    private static final int LOOP_FRAMES = LOOP_END - LOOP_START + 1;

    RotatingSoulParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                         double dx, double dy, double dz, int ownerId) {
        super(level, x, y, z, sprites, dx, dy, dz, ownerId);
        this.lifetime = alignLifetime(this.lifetime);
    }

    static int alignLifetime(int lifetime) {
        // 粒子从第 0 刻到寿命结束当刻均可见。
        int firstEndAge = (LAST_FRAME + 1) * TICKS_PER_FRAME - 1;
        int loopTicks = LOOP_FRAMES * TICKS_PER_FRAME;
        int extraTicks = Math.max(0, lifetime - firstEndAge);
        return firstEndAge + ((extraTicks + loopTicks - 1) / loopTicks) * loopTicks;
    }

    static int frameForAge(int age, int lifetime) {
        int frame = age / TICKS_PER_FRAME;
        if (frame <= LOOP_END) {
            return frame;
        }
        int framesRemaining = (lifetime - age) / TICKS_PER_FRAME;
        if (framesRemaining < LAST_FRAME - LOOP_END) {
            return LAST_FRAME - framesRemaining;
        }
        return LOOP_START + (frame - LOOP_END - 1) % LOOP_FRAMES;
    }

    @Override
    public void setSpriteFromAge(SpriteSet sprites) {
        if (!this.removed) {
            this.setSprite(sprites.get(frameForAge(this.age, this.lifetime), LAST_FRAME));
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SoulParticleOption> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SoulParticleOption option, ClientLevel level,
                                       double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new RotatingSoulParticle(level, x, y, z, this.sprites, dx, dy, dz, option.getOwnerId());
        }
    }
}
