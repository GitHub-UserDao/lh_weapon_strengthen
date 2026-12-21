package dev.lhkongyu.lhweaponstrengthen.client.particle.common;

import dev.lhkongyu.lhweaponstrengthen.registry.CoatingPattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** 离刃后沿世界竖直方向飘落，保留原来的花瓣贴图和翻转方向，独立于玩家和武器。 */
public final class WeaponPetalParticle extends TextureSheetParticle {
    private final float phase, spin, swayX, swayZ, fall;
    private final boolean mirrored;

    public WeaponPetalParticle(ClientLevel level, Vec3 pos, CoatingPattern.Petal petal, int frame,
                               float radius, float angle, float flip, float span) {
        super(level, pos.x, pos.y, pos.z);
        var layer = petal.layer();
        var texture = layer.frames().get(frame);
        String path = texture.getPath();
        // 单张贴图和粒子图集使用不同的路径格式，切换时保持同一帧。
        var spriteId = new ResourceLocation(texture.getNamespace(),
                path.substring("textures/particle/".length(), path.length() - ".png".length()));
        var atlas = (TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        setSprite(atlas.getSprite(spriteId));
        lifetime = layer.lifetime() - petal.releaseTick();
        quadSize = radius;
        setSize(0.02F, 0.02F);
        roll = oRoll = phase = angle;
        mirrored = flip > 0;
        spin = flip * petal.spin();
        swayX = (float) Math.cos(angle) * layer.sway() * span;
        swayZ = (float) Math.sin(angle) * layer.sway() * span;
        fall = layer.travel() * span / lifetime;
    }

    @Override public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (age++ >= lifetime || onGround) {
            remove();
            return;
        }
        float t = (float) age / lifetime;
        float sway = (float) (Math.sin(phase + t * 5) - Math.sin(phase + (age - 1) * 5F / lifetime));
        roll = phase + spin * t;
        move(swayX * sway, fall, swayZ * sway);
    }

    @Override public float getQuadSize(float partialTick) {
        return quadSize * Math.min(1, Math.max(0, (lifetime - age - partialTick) * 5 / lifetime));
    }

    @Override protected float getU0() { return mirrored ? super.getU1() : super.getU0(); }
    @Override protected float getU1() { return mirrored ? super.getU0() : super.getU1(); }
    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_OPAQUE; }
}
