package dev.lhkongyu.lhweaponstrengthen.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.client.particle.bleed.BleedParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.WeaponPetalParticle;
import dev.lhkongyu.lhweaponstrengthen.registry.CoatingPattern;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.OutlineShaderPack;
import dev.lhkongyu.lhweaponstrengthen.registry.ParticleRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** 将离刃的血滴和花瓣交给世界粒子系统，避免同一帧重复绘制时多次生成。 */
@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID, value = Dist.CLIENT)
public final class WeaponParticleRelease {
    static final int WINDOW = 4;
    private record Release(long tick, long id, ItemStack stack, Vec3 position) {}

    private static final List<Release> RECENT = new ArrayList<>();
    private static final Matrix4f VIEW_TO_WORLD = new Matrix4f();
    private static float projectionX, projectionY;
    private static boolean ready;

    private WeaponParticleRelease() {}

    @SubscribeEvent
    public static void captureView(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY
                && event.getStage() != RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS
                && event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (OutlineShaderPack.current(false) == OutlineShaderPack.SHADOW) return;
        VIEW_TO_WORLD.set(event.getPoseStack().last().pose()).invert();
        projectionX = event.getProjectionMatrix().m00();
        projectionY = event.getProjectionMatrix().m11();
        ready = projectionX != 0 && projectionY != 0;
    }

    public static void endLevel() {
        ready = false;
        if (!RECENT.isEmpty() && Minecraft.getInstance().level != null) {
            long now = Minecraft.getInstance().level.getGameTime();
            RECENT.removeIf(release -> now - release.tick >= WINDOW || release.tick > now);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        ready = false;
        RECENT.clear();
    }

    private static Vec3 releasePosition(ItemStack stack, long id, Vector3f center) {
        Minecraft mc = Minecraft.getInstance();
        if (!ready || mc.level == null || mc.isPaused()) return null;

        // 手部和世界的视野角可能不同，离刃时要保持粒子的屏幕位置不变。
        var projection = RenderSystem.getProjectionMatrix();
        var point = new Vector3f(center).mul(projection.m00() / projectionX, projection.m11() / projectionY, 1);
        VIEW_TO_WORLD.transformPosition(point);
        if (!point.isFinite() || point.lengthSquared() > 32 * 32) return null;
        Vec3 pos = mc.gameRenderer.getMainCamera().getPosition().add(point.x, point.y, point.z);
        for (var release : RECENT) {
            if (release.id == id && (release.stack == stack || release.position.distanceToSqr(pos) < 0.25)) return null;
        }
        RECENT.add(new Release(mc.level.getGameTime(), id, stack, pos));
        return pos;
    }

    static void petal(ItemStack stack, long id, Vector3f center, CoatingPattern.Petal pattern, int frame,
                      float radius, float angle, float flip, float span) {
        Vec3 pos = releasePosition(stack, id, center);
        if (pos == null) return;
        Minecraft mc = Minecraft.getInstance();
        mc.particleEngine.add(new WeaponPetalParticle(mc.level, pos, pattern, frame, radius, angle, flip, span));
    }

    static void blood(ItemStack stack, long id, Vector3f center, float radius) {
        Vec3 pos = releasePosition(stack, id, center);
        if (pos == null) return;
        Minecraft mc = Minecraft.getInstance();
        var particle = mc.particleEngine.createParticle((SimpleParticleType) ParticleRegistry.BLEED.get(),
                pos.x, pos.y, pos.z, 0, -0.015, 0);
        if (particle instanceof BleedParticle blood) blood.asWeaponDrop(Mth.clamp(radius, 0.04F, 0.32F));
    }
}
