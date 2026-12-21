package dev.lhkongyu.lhweaponstrengthen.client.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.mixin.AbstractArrowTrailAccessor;
import dev.lhkongyu.lhweaponstrengthen.registry.GemVisualRegistry;
import dev.lhkongyu.lhweaponstrengthen.renderType.ItemOutlineColor;
import dev.lhkongyu.lhweaponstrengthen.renderType.ProjectileTrailRenderType;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID, value = Dist.CLIENT)
public final class ProjectileTrailClient {
    private static final double RENDER_RANGE_SQUARED = 96.0 * 96.0;
    private static final int PARTICLE_DELAY_TICKS = 1;
    private static final int MAX_PARTICLES_PER_TICK = 40;
    private static final Map<Integer, Trail> TRAILS = new HashMap<>();
    private static ClientLevel trackedLevel;
    private static long ticks;
    private static MultiBufferSource.BufferSource buffers;

    private ProjectileTrailClient() {}

    public static void track(int id, UUID uuid, String gem) {
        ClientLevel level = Minecraft.getInstance().level;
        switchLevel(level);
        if (level == null || ItemOutlineColor.getColor(gem) == 0) return;
        Trail existing = TRAILS.get(id);
        if (existing != null && existing.uuid.equals(uuid)) return;
        Trail trail = new Trail(uuid, gem, GemVisualRegistry.getTrailParticle(gem, ParticleTypes.POOF), ticks + 20);
        if (level.getEntity(id) instanceof Projectile projectile && uuid.equals(projectile.getUUID())) {
            trail.lastPosition = projectile.position();
        }
        TRAILS.put(id, trail);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        switchLevel(level);
        if (level == null || minecraft.isPaused() || TRAILS.isEmpty()) return;
        ticks++;

        int particleBudget = MAX_PARTICLES_PER_TICK;
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        for (var iterator = TRAILS.entrySet().iterator(); iterator.hasNext();) {
            var entry = iterator.next();
            Trail trail = entry.getValue();
            trail.history.expire(ticks);
            if (!(level.getEntity(entry.getKey()) instanceof Projectile projectile)
                    || !trail.uuid.equals(projectile.getUUID()) || projectile.isRemoved()) {
                trail.moving = false;
                if (trail.history.isEmpty() && (trail.lastPosition != null || ticks >= trail.waitUntil)) iterator.remove();
                continue;
            }

            Vec3 previous = trail.lastPosition;
            Vec3 position = projectile.position();
            trail.lastPosition = position;
            boolean flying = isFlying(projectile);
            if (!flying && trail.history.isEmpty()) {
                iterator.remove();
                continue;
            }
            if (previous == null) continue;
            double stepSquared = previous.distanceToSqr(position);
            boolean moving = flying && ProjectileTrailHistory.isFlightStep(stepSquared);
            if (moving) {
                if (!trail.moving) trail.history.clear();
                trail.history.record(previous, ticks - 1);
                trail.history.record(position, ticks);
                double particleStart = particleStartFraction(projectile.tickCount);
                if (particleStart >= 0.0 && particleBudget > 0 && position.distanceToSqr(camera) <= RENDER_RANGE_SQUARED) {
                    particleBudget -= emitParticles(level, trail.particle, previous, position, particleStart,
                            Math.min(particleBudget, 3));
                }
            }
            trail.moving = moving;
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || TRAILS.isEmpty()
                || trackedLevel == null || Minecraft.getInstance().level != trackedLevel) return;
        Vec3 camera = event.getCamera().getPosition();
        double renderTime = ticks - 1 + event.getPartialTick();
        VertexConsumer sink = null;
        for (var entry : TRAILS.entrySet()) {
            Trail trail = entry.getValue();
            if (trail.lastPosition == null || trail.lastPosition.distanceToSqr(camera) > RENDER_RANGE_SQUARED) continue;
            Vec3 head = null;
            if (trail.moving && trackedLevel.getEntity(entry.getKey()) instanceof Projectile projectile
                    && !projectile.isRemoved() && trail.uuid.equals(projectile.getUUID())) {
                head = projectile.getPosition(event.getPartialTick());
            }
            var path = trail.history.path(head, renderTime);
            if (path.size() < 2) continue;
            if (sink == null) {
                if (buffers == null) buffers = MultiBufferSource.immediate(new BufferBuilder(4096));
                sink = buffers.getBuffer(ProjectileTrailRenderType.getRenderType());
            }
            int color = GemVisualRegistry.getColor(trail.gem);
            ProjectileTrailRibbon.draw(sink, event.getPoseStack().last().pose(), path, camera, color);
        }
        if (sink != null) buffers.endBatch(ProjectileTrailRenderType.getRenderType());
    }

    private static void switchLevel(ClientLevel level) {
        if (trackedLevel != level) {
            trackedLevel = level;
            ticks = 0;
            TRAILS.clear();
        }
    }

    private static boolean isFlying(Projectile projectile) {
        if (projectile instanceof ThrownTrident trident && trident.isNoPhysics()) return false;
        return !(projectile instanceof AbstractArrow arrow) || !((AbstractArrowTrailAccessor) arrow).lh_miracle_road$isInGround();
    }

    static double particleStartFraction(int flightTicks) {
        if (flightTicks < PARTICLE_DELAY_TICKS) return -1.0;
        // 从当前位置开始生成粒子，跳过延迟期间已经飞过的路径。
        return flightTicks == PARTICLE_DELAY_TICKS ? 1.0 : 0.0;
    }

    private static int emitParticles(ClientLevel level, ParticleOptions particle, Vec3 previous,
                                     Vec3 current, double startFraction, int limit) {
        Vec3 delta = current.subtract(previous);
        double span = 1.0 - startFraction;
        int count = Math.min(limit, Math.max(1, (int) Math.floor(delta.length() * span / 0.75)));
        Vec3 drift = delta.normalize().scale(-0.035);
        var random = level.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 point = previous.lerp(current, startFraction + span * (i + 0.43) / count);
            double x = point.x + (random.nextDouble() - 0.5) * 0.11;
            double y = point.y + (random.nextDouble() - 0.5) * 0.11;
            double z = point.z + (random.nextDouble() - 0.5) * 0.11;
            level.addParticle(particle, x, y, z, drift.x, drift.y + 0.012, drift.z);
        }
        return count;
    }

    private static final class Trail {
        private final UUID uuid;
        private final String gem;
        private final ParticleOptions particle;
        private final long waitUntil;
        private final ProjectileTrailHistory history = new ProjectileTrailHistory();
        private Vec3 lastPosition;
        private boolean moving;

        private Trail(UUID uuid, String gem, ParticleOptions particle, long waitUntil) {
            this.uuid = uuid;
            this.gem = gem;
            this.particle = particle;
            this.waitUntil = waitUntil;
        }
    }
}
