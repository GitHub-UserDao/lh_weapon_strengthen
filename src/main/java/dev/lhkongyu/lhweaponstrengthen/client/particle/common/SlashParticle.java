package dev.lhkongyu.lhweaponstrengthen.client.particle.common;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class SlashParticle extends GradientParticle {
    private static final float MAX_YAW = 55.0F * Mth.DEG_TO_RAD;
    private static final float HORIZONTAL_OFFSET = 0.12F;
    private static final float VERTICAL_OFFSET = 0.08F;
    private final float yaw;
    private final float angle;
    private final boolean petals;

    private SlashParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                          int frameCount, GradientParticleOption option, boolean petals) {
        super(level, x, y, z, sprites, frameCount, option);
        this.petals = petals;
        this.yaw = randomOffset(MAX_YAW);
        this.angle = this.random.nextFloat() * Mth.TWO_PI;
        this.setPos(x + randomOffset(HORIZONTAL_OFFSET), y + randomOffset(VERTICAL_OFFSET),
                z + randomOffset(HORIZONTAL_OFFSET));
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
    }

    private float randomOffset(float radius) {
        return (2.0F * this.random.nextFloat() - 1.0F) * radius;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.petals && this.age == 1) {
            scatterPetals(x, y, z, random, rotation(Minecraft.getInstance().gameRenderer.getMainCamera()));
        }
    }

    public static void spawnPetals(ClientLevel level, double x, double y, double z) {
        RandomSource random = level.random;
        float yaw = (random.nextFloat() * 2 - 1) * MAX_YAW;
        Quaternionf rotation = new Quaternionf().rotationY(yaw)
                .mul(Minecraft.getInstance().gameRenderer.getMainCamera().rotation())
                .rotateZ(random.nextFloat() * Mth.TWO_PI);
        scatterPetals(x, y, z, random, rotation);
    }

    private static void scatterPetals(double x, double y, double z, RandomSource random, Quaternionf rotation) {
        Minecraft minecraft = Minecraft.getInstance();
        Vector3f axis = new Vector3f(1.0F, -1.0F, 0.0F).normalize().rotate(rotation);
        for (int i = 0; i < 3; i++) {
            float side = i == 0 ? -1.0F : i == 1 ? 1.0F : (random.nextBoolean() ? 1.0F : -1.0F);
            float distance = side * (0.08F + random.nextFloat() * 0.12F);
            float speed = side * (0.035F + random.nextFloat() * 0.04F);
            Particle petal = minecraft.particleEngine.createParticle(ParticleTypes.CHERRY_LEAVES,
                    x + axis.x * distance, y + axis.y * distance, z + axis.z * distance,
                    0.0, 0.0, 0.0);
            if (petal != null) {
                petal.setParticleSpeed(axis.x * speed, axis.y * speed + 0.02F, axis.z * speed);
                petal.setLifetime(16 + random.nextInt(8));
            }
        }
    }

    private Quaternionf rotation(Camera camera) {
        return new Quaternionf().rotationY(this.yaw).mul(camera.rotation()).rotateZ(this.angle);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Vec3 cameraPosition = camera.getPosition();
        Vec3 center = new Vec3(Mth.lerp(partialTick, this.xo, this.x) - cameraPosition.x,
                Mth.lerp(partialTick, this.yo, this.y) - cameraPosition.y,
                Mth.lerp(partialTick, this.zo, this.z) - cameraPosition.z);
        Quaternionf rotation = rotation(camera);
        float size = this.getQuadSize(partialTick);
        int light = this.getLightColor(partialTick);

        vertex(buffer, center, rotation, -size, -size, this.getU1(), this.getV1(), light);
        vertex(buffer, center, rotation, -size, size, this.getU1(), this.getV0(), light);
        vertex(buffer, center, rotation, size, size, this.getU0(), this.getV0(), light);
        vertex(buffer, center, rotation, size, -size, this.getU0(), this.getV1(), light);
    }

    private void vertex(VertexConsumer buffer, Vec3 center, Quaternionf rotation,
                        float x, float y, float u, float v, int light) {
        Vector3f corner = new Vector3f(x, y, 0.0F).rotate(rotation);
        buffer.vertex(center.x + corner.x, center.y + corner.y, center.z + corner.z)
                .uv(u, v).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
    }

    public record Provider(SpriteSet sprites, int frameCount, boolean petals) implements ParticleProvider<GradientParticleOption> {
        public Provider(SpriteSet sprites, int frameCount) {
            this(sprites, frameCount, false);
        }

        @Override
        public Particle createParticle(GradientParticleOption option, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new SlashParticle(level, x, y, z, sprites, frameCount, option, petals);
        }
    }
}
