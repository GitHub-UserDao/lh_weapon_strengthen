package dev.lhkongyu.lhweaponstrengthen.client.particle.common;

import dev.lhkongyu.lhweaponstrengthen.client.particle.AbstractSheetParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;

public class GradientParticle extends AbstractSheetParticle {
    private final GradientParticleOption option;

    protected GradientParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                               int frameCount, GradientParticleOption option) {
        super(level, x, y, z, sprites, 0.0, 0.0, 0.0);
        this.option = option;
        this.hasPhysics = false;
        // 原版会渲染第 0 帧，最后一帧显示完才移除粒子。
        this.lifetime = frameCount - 1;
        this.quadSize = option.size() * 0.5F;
        this.setColor(option.red(), option.green(), option.blue());
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed && this.option.hasGradient()) {
            float progress = (float) this.age / this.lifetime;
            this.setColor(Mth.lerp(progress, this.option.red(), this.option.endRed()),
                    Mth.lerp(progress, this.option.green(), this.option.endGreen()),
                    Mth.lerp(progress, this.option.blue(), this.option.endBlue()));
        }
    }

    @Override
    protected ParticleRenderType renderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    public record Provider(SpriteSet sprites, int frameCount) implements ParticleProvider<GradientParticleOption> {
        @Override
        public Particle createParticle(GradientParticleOption option, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new GradientParticle(level, x, y, z, sprites, frameCount, option);
        }
    }
}
