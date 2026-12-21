package dev.lhkongyu.lhweaponstrengthen.client.particle.common;

import dev.lhkongyu.lhweaponstrengthen.client.particle.AbstractSheetParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class ElementParticle extends AbstractSheetParticle {
    private boolean cooling;
    public ElementParticle(ClientLevel level, double x, double y, double z, SpriteSet spriteSet, double xd, double yd, double zd, ElementParticleOption options) {
        super(level, x, y, z, spriteSet, xd, yd, zd);
        this.gravity = 1.5F;
        this.scale(3.0F);
        this.lifetime = (int)(24.0F / (Math.random() * 0.8 + 0.2F));
        this.setColor(options.getColor().x(), options.getColor().y(), options.getColor().z());
    }

    /** 仅调整升级余火，保留普通元素粒子的尺寸和重力。 */
    public void asEmber() {
        scale(0.11F + random.nextFloat() * 0.15F);
        gravity = -0.015F;
        friction = 0.92F;
        lifetime = 14 + random.nextInt(21);
    }

    /** 仅供余火觉醒使用。尺寸为世界坐标中的半径，余烬逐渐由金白转为橙红。 */
    public void asAwakeningSpark(float radius, int ticks, float drag, boolean cool) {
        // element 的 16×16 贴图仅中心 2×2 可见，按可见像素换算实际尺寸。
        quadSize = radius * 8F;
        lifetime = ticks;
        friction = drag;
        gravity = 0;
        hasPhysics = false;
        cooling = cool;
    }

    public int getLightColor(float partialTick) {
        int i = super.getLightColor(partialTick);
        int skyLight = 240;
        int blockLight = i >> 16 & 255;
        return skyLight | blockLight << 16;
    }

    public ParticleRenderType renderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    public float getQuadSize(float partialTick) {
        float f = ((float)this.age + partialTick) / (float)this.lifetime;
        return this.quadSize * (1.0F - f * f);
    }

    public void tick() {
        if (this.onGround) {
            this.yd *= -(0.6F + this.random.nextFloat() * 0.2F);
        }
        super.tick();
        if (cooling) {
            float t = Math.min(1F, (float) age / lifetime);
            setColor(1F - 0.38F * t * t, 0.09F + 0.86F * (1 - t) * (1 - t),
                    0.02F + 0.64F * Math.max(0, 1 - 3 * t));
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<ElementParticleOption> {
        private final SpriteSet sprite;

        public Provider(SpriteSet spriteSet) {
            this.sprite = spriteSet;
        }

        public Particle createParticle(ElementParticleOption options, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new ElementParticle(level, x, y, z, this.sprite, dx, dy, dz, options);
        }
    }
}
