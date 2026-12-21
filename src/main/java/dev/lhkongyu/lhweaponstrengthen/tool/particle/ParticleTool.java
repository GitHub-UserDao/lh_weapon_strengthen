package dev.lhkongyu.lhweaponstrengthen.tool.particle;

import dev.lhkongyu.lhweaponstrengthen.client.particle.common.GradientParticleOption;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.ElementParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.ElementParticleOption;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import dev.lhkongyu.lhweaponstrengthen.client.particle.soul.SoulParticleOption;
import dev.lhkongyu.lhweaponstrengthen.tool.GemVisualTool;
import dev.lhkongyu.lhweaponstrengthen.registry.ParticleRegistry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FastColor;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Math;
import org.joml.Vector3f;

import java.util.List;

public class ParticleTool {
    private static final float COMBAT_SLASH_SIZE = 0.75F;

    /** 余火升级。 */
    @OnlyIn(Dist.CLIENT)
    public static void spawnUpgradeAwakening(LivingEntity entity) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || entity.level() != mc.level || !entity.isAlive()) return;
        if (entity.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) > 48 * 48) return;
        mc.particleEngine.add(new UpgradeAwakening(mc.level, entity));
    }

    /** 余火升级。沿身体分层取样，按躯干朝向向后飘散，抬头低头不改变喷射方向。 */
    @OnlyIn(Dist.CLIENT)
    public static void spawnUpgradeEmbers(LivingEntity entity) {
        var engine = Minecraft.getInstance().particleEngine;
        var random = entity.getRandom();
        float yaw = entity.yBodyRot * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw), cos = Mth.cos(yaw);
        ElementParticleOption[] colors = {
                new ElementParticleOption(1F, 0.16F, 0.025F),
                new ElementParticleOption(1F, 0.42F, 0.045F),
                new ElementParticleOption(1F, 0.78F, 0.28F)
        };
        int count = 144;
        for (int i = 0; i < count; i++) {
            double height = (i + random.nextDouble()) / count;
            double width = entity.getBbWidth() * (height > 0.4 && height < 0.82 ? 1.15 : 0.75);
            double side = (random.nextDouble() - 0.5) * width;
            double depth = (random.nextDouble() - 0.5) * entity.getBbWidth() * 0.7;
            double drift = side * 0.14 + random.nextGaussian() * 0.021;
            double back = 0.035 + 0.16 * random.nextDouble();
            double rise = 0.018 + 0.09 * random.nextDouble();
            var spark = engine.createParticle(colors[random.nextInt(colors.length)],
                    entity.getX() + cos * side + sin * depth, entity.getY(height),
                    entity.getZ() + sin * side - cos * depth,
                    cos * drift + sin * back, rise, sin * drift - cos * back);
            if (spark instanceof ElementParticle element) element.asEmber();
        }
    }

    public static void spawnServerParticles(Level level, ParticleOptions particle, boolean distant, double x, double y, double z, int count, double diffuseX, double diffuseY, double diffuseZ, double speed) {
        ServerLevel serverLevel = (ServerLevel) level;
        nearbyPlayers(level, x, y, z).forEach(player ->
                serverLevel.sendParticles(player, particle, distant, x, y, z, count, diffuseX, diffuseY, diffuseZ, speed)
        );
    }

    public static List<ServerPlayer> nearbyPlayers(Level level, double x, double y, double z) {
        double maxDistanceSqr = 32 * 32;  // 半径32格的平方距离
        return level.getServer().getPlayerList().getPlayers().stream()
                .filter(player -> player.distanceToSqr(x, y, z) <= maxDistanceSqr)
                .toList();
    }

    public static Vector3f RGBChangeVector3f(int red, int green, int blue) {
        float normalizedRed = (float)red / 255.0f;
        float normalizedGreen = (float)green / 255.0f;
        float normalizedBlue = (float)blue / 255.0f;
        return new Vector3f(normalizedRed, normalizedGreen, normalizedBlue);
    }

    public static void spawnCriticalHit(ServerPlayer player, Entity target, DamageSource source) {
        AABB bounds = target.getBoundingBox();
        Vec3 center = bounds.getCenter();
        double hitY = target.getEyeY() - Math.min(0.20, bounds.getYsize() * 0.12);
        Vec3 anchor = new Vec3(center.x, hitY, center.z);
        Vec3 position = inFrontOfTarget(bounds, anchor, player.getEyePosition());

        int magicColor = GemVisualTool.getMagicDamageColor(source);
        int startColor = magicColor == 0 ? 0xFFD656 : magicColor;
        int red = FastColor.ARGB32.red(startColor);
        int green = FastColor.ARGB32.green(startColor);
        int blue = FastColor.ARGB32.blue(startColor);
        int endColor = magicColor == 0 ? 0xFF8C24 : FastColor.ARGB32.color(0, red * 3 / 4, green * 3 / 4, blue * 3 / 4);
        GradientParticleOption particle = new GradientParticleOption(ParticleRegistry.DIAGONAL_SLASH.get(),
                red / 255.0F, green / 255.0F, blue / 255.0F, COMBAT_SLASH_SIZE, endColor);
        player.serverLevel().sendParticles(player, particle, true, position.x, position.y, position.z,
                1, 0.0, 0.0, 0.0, 0.0);
    }

    public static void spawnSakuraSlash(ServerLevel level, LivingEntity target) {
        GradientParticleOption slash = new GradientParticleOption(ParticleRegistry.SAKURA_SLASH.get(),
                1.0F, 190.0F / 255.0F, 218.0F / 255.0F, COMBAT_SLASH_SIZE, 0xEB679B);
        sendSakuraEffect(level, target, slash);
    }

    public static void spawnSakuraPetals(ServerLevel level, LivingEntity target) {
        sendSakuraEffect(level, target, ParticleRegistry.SAKURA_PETALS.get());
    }

    private static void sendSakuraEffect(ServerLevel level, LivingEntity target, net.minecraft.core.particles.ParticleOptions effect) {
        AABB bounds = target.getBoundingBox();
        Vec3 center = bounds.getCenter();
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(center) > 32.0 * 32.0) continue;
            Vec3 position = inFrontOfTarget(bounds, center, viewer.getEyePosition());
            level.sendParticles(viewer, effect, true, position.x, position.y, position.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private static Vec3 inFrontOfTarget(AABB bounds, Vec3 anchor, Vec3 viewer) {
        Vec3 toViewer = viewer.subtract(anchor);
        Vec3 direction = toViewer.normalize();
        double front = (Math.abs(direction.x) * bounds.getXsize() + Math.abs(direction.y) * bounds.getYsize()
                + Math.abs(direction.z) * bounds.getZsize()) * 0.5 + bounds.getCenter().subtract(anchor).dot(direction);
        double offset = Math.min(front + 0.26, Math.max(0.0, toViewer.length() - 0.25));
        return anchor.add(direction.scale(offset));
    }

    public static void getSoulParticle(ServerLevel serverLevel, ServerPlayer player, long soulCount,int max){
        int particleCount = (int) Math.min(Math.max(soulCount / 200, 10), max);
        float speed = .1f + ((float) particleCount / max * .025f);
        serverLevel.sendParticles(player,new SoulParticleOption(player.getId()), true, player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ(), particleCount, 0.1, 0.1, 0.1,speed);
    }

    public static void getSoulParticle(ServerLevel serverLevel, ServerPlayer player, long soulCount, int max,int soulCountDivisor, Entity target){
        if (target == null) return;
        int particleCount = (int) Math.min(Math.max(soulCount / soulCountDivisor, 10), max);
        float speed = .1f + ((float) particleCount / max * .025f);
        serverLevel.sendParticles(player,new SoulParticleOption(player.getId()), true, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), particleCount, 0.1, 0.1, 0.1,speed);
    }

    public static void getSoulParticle(ServerLevel serverLevel, ServerPlayer player, long soulCount, int max,int min,int soulCountDivisor, Entity target){
        getSoulParticle(serverLevel, player, soulCount, max, min, soulCountDivisor, target, false);
    }

    public static void getRotatingSoulParticle(ServerLevel serverLevel, ServerPlayer player, long soulCount,
                                               int max, int min, int soulCountDivisor, Entity target) {
        getSoulParticle(serverLevel, player, soulCount, max, min, soulCountDivisor, target, true);
    }

    private static void getSoulParticle(ServerLevel serverLevel, ServerPlayer player, long soulCount,
                                        int max, int min, int soulCountDivisor, Entity target, boolean rotating) {
        if (target == null) return;
        int particleCount = (int) Math.min(Math.max(soulCount / soulCountDivisor, min), max);
        float speed = .1f + ((float) particleCount / max * .025f);
        SoulParticleOption option = rotating
                ? new SoulParticleOption(ParticleRegistry.ROTATING_SOUL_PARTICLE.get(), player.getId())
                : new SoulParticleOption(player.getId());
        serverLevel.sendParticles(player, option, true, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), particleCount, 0.1, 0.1, 0.1,speed);
    }
}
