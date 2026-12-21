package dev.lhkongyu.lhweaponstrengthen.tool.particle;

import dev.lhkongyu.lhweaponstrengthen.abnormal.PlayerAbnormalHud;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.BlastParticleOption;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.ElementParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.ElementParticleOption;
import dev.lhkongyu.lhweaponstrengthen.registry.ParticleRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** 余火觉醒的短时发射器。蓄力跟随角色，爆发后的光环与火星留在世界中。 */
@OnlyIn(Dist.CLIENT)
public class UpgradeAwakening extends NoRenderParticle {
    private static final int BURST_TICK = 21;
    private static final ElementParticleOption GOLD = new ElementParticleOption(1F, 0.62F, 0.12F);
    private static final ElementParticleOption WHITE = new ElementParticleOption(1F, 0.95F, 0.66F);
    private final LivingEntity owner;
    private final int density;
    private Vec3 origin;

    UpgradeAwakening(ClientLevel level, LivingEntity owner) {
        super(level, owner.getX(), owner.getY(), owner.getZ());
        this.owner = owner;
        var mc = Minecraft.getInstance();
        density = switch (mc.options.particles().get()) {
            case ALL -> owner.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) < 16 * 16 ? 4 : 2;
            case DECREASED -> 2;
            case MINIMAL -> 1;
        };
    }

    @Override
    public void tick() {
        if (owner.isRemoved() || !owner.isAlive() || owner.level() != level) {
            remove();
            return;
        }
        int t = age++ - BURST_TICK;
        if (t < 0) {
            // 最后一批金点在爆发前汇入胸口。
            if (t <= -8) gather(java.lang.Math.min(12, -t));
            return;
        }
        if (t == 0) {
            if (owner == Minecraft.getInstance().player) {
                PlayerAbnormalHud.show("lhweaponstrengthen.upgrade.success");
            }
            origin = owner.position().add(0, 0.08, 0);
            ring(2.35F, 0.87F, 0.46F);
            flare(owner.position().add(0, owner.getBbHeight() + 0.42, 0), 1.8F);
        }
        if (t == 4) ring(1.7F, 0.54F, 0.12F);
        if (t < 16) {
            // 爆发集中在前几刻，随后只留下零星上升的余烬。
            int count = density * (t < 3 ? 6 : t < 8 ? 2 : 1);
            for (int i = 0; i < count; i++) {
                double angle = random.nextDouble() * java.lang.Math.PI * 2;
                double reach = owner.getBbWidth() * (0.25 + 0.45 * random.nextDouble());
                double height = (i + random.nextDouble()) / count * owner.getBbHeight();
                Vec3 radial = new Vec3(java.lang.Math.cos(angle), 0, java.lang.Math.sin(angle));
                Vec3 start = owner.position().add(radial.scale(reach)).add(0, height, 0);
                double speed = (0.025 + random.nextDouble() * 0.14) * (1 - t / 20.0);
                Vec3 velocity = radial.scale(speed).add(0, 0.055 + random.nextDouble() * 0.16, 0);
                spark(WHITE, start, velocity, 0.014F + random.nextFloat() * 0.024F,
                        17 + random.nextInt(21), 0.93F, true);
            }
            if (t % 4 == 2 && density > 1) {
                double angle = t * 2.4;
                flare(owner.position().add(java.lang.Math.cos(angle) * 0.8, 0.8 + t * 0.11, java.lang.Math.sin(angle) * 0.8), 1F);
            }
        } else remove();
    }

    private void gather(int ticks) {
        for (int i = 0; i < density; i++) {
            double angle = random.nextDouble() * java.lang.Math.PI * 2;
            double radius = 0.95 + random.nextDouble() * 1.15;
            Vec3 start = owner.position().add(java.lang.Math.cos(angle) * radius,
                    random.nextDouble() * owner.getBbHeight() * 1.3, java.lang.Math.sin(angle) * radius);
            Vec3 target = owner.position().add(0, owner.getBbHeight() * 0.55, 0);
            spark(GOLD, start, target.subtract(start).scale(1.0 / ticks), 0.026F, ticks, 1F, false);
        }
    }

    private void ring(float scale, float green, float blue) {
        var wave = new BlastParticleOption(1F, green, blue, scale, 1F, 1);
        Minecraft.getInstance().particleEngine.createParticle(wave, origin.x, origin.y, origin.z, 0, 0, 0);
    }

    private void flare(Vec3 center, float scale) {
        var star = Minecraft.getInstance().particleEngine.createParticle(ParticleRegistry.HOLY.get(),
                center.x, center.y, center.z, 0, 0.027, 0);
        if (star != null) star.scale(scale);
    }

    private void spark(ElementParticleOption color, Vec3 pos, Vec3 motion, float size, int ticks,
                       float drag, boolean cooling) {
        var mc = Minecraft.getInstance();
        if (mc.options.getCameraType().isFirstPerson() && owner == mc.getCameraEntity()
                && pos.distanceToSqr(owner.getEyePosition()) < 0.36) return;
        var particle = mc.particleEngine.createParticle(color, pos.x, pos.y, pos.z, motion.x, motion.y, motion.z);
        if (particle instanceof ElementParticle element) element.asAwakeningSpark(size, ticks, drag, cooling);
    }
}
