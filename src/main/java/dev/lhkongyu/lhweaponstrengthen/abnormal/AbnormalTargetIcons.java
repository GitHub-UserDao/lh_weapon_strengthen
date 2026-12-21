package dev.lhkongyu.lhweaponstrengthen.abnormal;

import com.mojang.math.Axis;
import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.AbnormalProvider;
import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.IAbnormalCapability;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import static dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalBarRenderer.ICON_FRAME;
import static dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalBarRenderer.ICON_FRAME_SIZE;
import static dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalBarRenderer.ICON_INSET;
import static dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalBarRenderer.ICON_SIZE;
import static dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalBarRenderer.TRIGGER_FLASH_MILLIS;

public final class AbnormalTargetIcons {
    private static final float DIM = 0.30F;
    private static final int SPACING = ICON_FRAME_SIZE + 2;
    static final int SHATTER_MILLIS = 300;
    private static final AbnormalType[] TYPES = AbnormalType.values();
    private static final Set<LivingEntity> TRACKED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static Vec3 camera;

    record Icon(AbnormalType type, int dimRows, float pulse, float shatter) {}
    record Anchor(int x, int y) {}

    // 数据包处理和 HUD 渲染均在客户端线程上运行。
    public static void track(LivingEntity target) {
        TRACKED.remove(target);
        TRACKED.add(target);
    }

    static void drawTracked(ForgeGui gui, GuiGraphics graphics, LocalPlayer player, float partialTick, long now) {
        if (camera == null || TRACKED.isEmpty()) return;
        List<Icon> icons = new ArrayList<>(TYPES.length);
        for (var it = TRACKED.iterator(); it.hasNext();) {
            LivingEntity target = it.next();
            if (target.isRemoved() || target.level() != player.level() || target == player) {
                it.remove();
                continue;
            }
            icons.clear();
            var cap = target.getCapability(AbnormalProvider.CAPABILITY).orElse(null);
            if (cap != null) collect(icons, cap, target.isAlive(), target.level().getGameTime(), partialTick, now);
            if (icons.isEmpty()) {
                it.remove();
                continue;
            }
            if (target.isSpectator() || target.isInvisibleTo(player) || !target.shouldRender(camera.x, camera.y, camera.z)) continue;
            draw(gui, graphics, player, target, partialTick, icons);
        }
    }

    static void collect(List<Icon> icons, IAbnormalCapability cap, boolean alive, long tick, float partialTick, long now) {
        for (AbnormalType type : TYPES) {
            AbnormalData data = cap.get(type);
            float progress = data.barProgress(tick, partialTick);
            boolean visible = alive && (progress > 0 || data.iconActive);
            boolean flash = data.triggeredWithin(now, TRIGGER_FLASH_MILLIS);
            float shatter = shatterProgress(data, now);
            if (!visible && !flash && shatter < 0) continue;

            if (data.iconActive && data.activeUntilTick <= 0) progress = data.remainingFraction(now);
            int rows = visible ? dimRows(progress, data.iconActive) : -1;
            float pulse = flash ? (now - data.lastTriggerMillis) / (float) TRIGGER_FLASH_MILLIS : -1;
            icons.add(new Icon(type, rows, pulse, shatter));
        }
    }

    // 累积过程先从底部亮起。随着持续时间临近结束，暗区会从顶部向下走。
    static int dimRows(float fraction, boolean active) {
        int lit = Math.round(fraction * ICON_FRAME_SIZE);
        if (!active) lit = Math.max(1, Math.min(ICON_FRAME_SIZE - 1, lit));
        return ICON_FRAME_SIZE - lit;
    }

    // GUI 渲染阶段采用正交投影。
    static void captureView(RenderLevelStageEvent event) {
        camera = event.getCamera().getPosition();
        VIEW_PROJECTION.set(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
    }

    static float shatterProgress(AbnormalData data, long now) {
        if (data.lastEndMillis == Long.MIN_VALUE) return -1;
        long start = Math.max(data.lastEndMillis, data.lastTriggerMillis + TRIGGER_FLASH_MILLIS);
        long elapsed = now - start;
        return elapsed >= 0 && elapsed < SHATTER_MILLIS ? (float) elapsed / SHATTER_MILLIS : -1;
    }

    private static void draw(ForgeGui gui, GuiGraphics graphics, LocalPlayer player, LivingEntity target,
                             float partialTick, List<Icon> icons) {
        float x = (float) (Mth.lerp(partialTick, target.xOld, target.getX()) - camera.x);
        float y = (float) (Mth.lerp(partialTick, target.yOld, target.getY()) - camera.y) + target.getBbHeight() * 0.5F;
        float z = (float) (Mth.lerp(partialTick, target.zOld, target.getZ()) - camera.z);
        Anchor anchor = project(VIEW_PROJECTION, x, y, z, target.getBbWidth(), graphics.guiWidth(), graphics.guiHeight(), icons.size());
        if (anchor == null || !player.hasLineOfSight(target)) return;

        // 在空间中进行渲染，即便模型超出了其碰撞盒范围，也无法遮挡这些图标。
        gui.setupOverlayRenderState(true, false);
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(anchor.x, anchor.y, 0);
            for (Icon icon : icons) {
                drawIcon(graphics, icon);
                pose.translate(0, SPACING, 0);
            }
        } finally {
            pose.popPose();
            gui.setupOverlayRenderState(true, true);
        }
    }

    static Anchor project(Matrix4f view, float x, float y, float z, float width, int screenW, int screenH, int count) {
        Vector4f clip = new Vector4f(x, y, z, 1).mul(view);
        if (clip.w <= 0 || Math.abs(clip.z) > clip.w) return null;
        float centerY = (1 - clip.y / clip.w) * screenH * 0.5F;
        float left = clip.x / clip.w, right = left;
        // 将四个角投影在半高位置，确保无论摄像机如何偏航（左右转动），图标始终保持在屏幕左侧。
        float radius = width * 0.5F;
        for (int i = 0; i < 4; i++) {
            float dx = (i & 1) == 0 ? -radius : radius;
            float dz = (i & 2) == 0 ? -radius : radius;
            clip.set(x + dx, y, z + dz, 1).mul(view);
            if (clip.w > 0) {
                left = Math.min(left, clip.x / clip.w);
                right = Math.max(right, clip.x / clip.w);
            }
        }
        if (right < -1 || left > 1) return null;
        float columnX = (left + 1) * screenW * 0.5F - ICON_FRAME_SIZE - 5;
        int height = ICON_FRAME_SIZE + (count - 1) * SPACING;
        float top = centerY - height * 0.5F;
        if (top >= screenH || top + height <= 0) return null;
        return new Anchor(Math.max(2, Math.round(columnX)), Math.round(top));
    }

    static void drawIcon(GuiGraphics graphics, Icon state) {
        ResourceLocation texture = AbnormalBarRenderer.icon(state.type);
        if (state.pulse >= 0) {
            float t = state.pulse;
            float shake = (1 - t) * 2.4F;
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(Mth.sin(t * 31) * shake, Mth.sin(t * 47) * shake * 0.65F, 0);
            float flash = 1 + (1 - t) * (1 + Mth.cos(t * Mth.TWO_PI * 2));
            tint(graphics, flash, 1);
            region(graphics, texture, 0, 0, ICON_FRAME_SIZE, ICON_FRAME_SIZE);
            pose.popPose();
            return;
        }
        int split = state.dimRows;
        if (split > 0) {
            tint(graphics, DIM, 1);
            region(graphics, texture, 0, 0, ICON_FRAME_SIZE, split);
        }
        if (split >= 0 && split < ICON_FRAME_SIZE) {
            tint(graphics, 1, 1);
            region(graphics, texture, 0, split, ICON_FRAME_SIZE, ICON_FRAME_SIZE);
        }
        if (state.shatter >= 0) shatter(graphics, texture, state.shatter);
    }

    private static void shatter(GuiGraphics graphics, ResourceLocation texture, float t) {
        var pose = graphics.pose();
        int size = ICON_FRAME_SIZE / 3;
        tint(graphics, 1 - t * 0.45F, 1 - t * t);
        for (int i = 0; i < 9; i++) {
            int col = i % 3, row = i / 3;
            int x = col * size, y = row * size;
            float vx = (col - 1) * 11 + (i * 7 % 9 - 4);
            float vy = (row - 1) * 9 - 12 + i * 5 % 7;
            float cx = x + size * 0.5F, cy = y + size * 0.5F;
            pose.pushPose();
            pose.translate(cx + vx * t, cy + vy * t + 19 * t * t, 0);
            pose.mulPose(Axis.ZP.rotationDegrees((i % 2 == 0 ? 1 : -1) * (55 + i * 11) * t));
            pose.translate(-cx, -cy, 0);
            region(graphics, texture, x, y, x + size, y + size);
            pose.popPose();
        }
    }

    private static void tint(GuiGraphics graphics, float brightness, float alpha) {
        graphics.setColor(brightness, brightness, brightness, alpha);
    }

    // 在框架坐标系中对两个图层进行切片，包括 16x16 符号的内嵌部分。
    private static void region(GuiGraphics graphics, ResourceLocation texture, int x, int y, int right, int bottom) {
        graphics.blit(ICON_FRAME, x, y, (float) x, y, right - x, bottom - y, ICON_FRAME_SIZE, ICON_FRAME_SIZE);
        x = Math.max(x, ICON_INSET);
        y = Math.max(y, ICON_INSET);
        right = Math.min(right, ICON_INSET + ICON_SIZE);
        bottom = Math.min(bottom, ICON_INSET + ICON_SIZE);
        if (right > x && bottom > y) {
            graphics.blit(texture, x, y, (float) (x - ICON_INSET), y - ICON_INSET, right - x, bottom - y, ICON_SIZE, ICON_SIZE);
        }
    }
}
