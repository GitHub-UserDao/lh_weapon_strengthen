package dev.lhkongyu.lhweaponstrengthen.abnormal;

import com.mojang.math.Axis;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalTargetIcons.Icon;
import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.AbnormalProvider;
import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.IAbnormalCapability;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import static dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalBarRenderer.*;
import static dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalTargetIcons.SHATTER_MILLIS;

public final class PlayerAbnormalHud implements IGuiOverlay {
    private static final AbnormalType[] TYPES = AbnormalType.values();
    private static final int STEP = ICON_FRAME_SIZE + 3;
    private static final int NOTICE_MILLIS = 1500;
    private static Component notice;
    private static long noticeTime = Long.MIN_VALUE;

    public static void show(String textOrKey) {
        show(Component.translatableWithFallback(textOrKey, textOrKey));
    }

    public static void show(Component text) {
        notice = text;
        noticeTime = Util.getMillis();
    }

    private final List<Icon> icons = new ArrayList<>(TYPES.length);

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        var config = LHWeaponStrengthenConfig.CLIENT;
        if (player == null || !player.isAlive() || player.isSpectator() || mc.options.hideGui
                || mc.screen != null) return;
        long now = Util.getMillis();
        boolean showingNotice = noticeTime != Long.MIN_VALUE && now - noticeTime < NOTICE_MILLIS;
        if (showingNotice) drawBanner(graphics, mc.font, notice,
                now - noticeTime, width, height);
        if (!config.PLAYER_ABNORMAL_HUD_ENABLED.get()) return;
        var cap = player.getCapability(AbnormalProvider.CAPABILITY).orElse(null);
        if (cap == null) return;

        icons.clear();
        AbnormalTargetIcons.collect(icons, cap, true, player.level().getGameTime(), partialTick, now);
        if (!icons.isEmpty()) {
            int main = selectMeter(icons, cap, now);
            HudPosition pos = layout(width, height, Math.max(gui.leftHeight, gui.rightHeight),
                    config.PLAYER_ABNORMAL_HUD_OFFSET_X.get(), config.PLAYER_ABNORMAL_HUD_OFFSET_Y.get(),
                    icons.size(), main >= 0);
            reservePlayerRow(pos.x() - (icons.size() - 1) * STEP, pos.x() + (main >= 0 ? WIDTH : ICON_FRAME_SIZE), pos.y());
            drawRow(gui, graphics, cap, main, pos, now);
        }
        // 出血图标和进度条消失后，触发提示仍会短暂保留。
        if (!showingNotice) drawNotice(graphics, mc.font, cap, now, width, height);
    }

    static int selectMeter(List<Icon> icons, IAbnormalCapability cap, long now) {
        if (icons.size() > 1) {
            icons.sort((a, b) -> Long.compare(cap.get(b.type()).lastGainOrder, cap.get(a.type()).lastGainOrder));
        }
        for (int i = 0; i < icons.size(); i++) {
            AbnormalData data = cap.get(icons.get(i).type());
            if (!data.iconActive && data.buildupFraction() > 0) return i;
            if (data.triggeredWithin(now, TRIGGER_FLASH_MILLIS + SHATTER_MILLIS)) return i;
        }
        // 进度条破碎后，持续中的异常只保留倒计时图标。
        return -1;
    }

    static HudPosition layout(int width, int height, int occupied, int dx, int dy, int count, boolean hasMeter) {
        int left = (count - 1) * STEP;
        int right = hasMeter ? WIDTH : ICON_FRAME_SIZE;
        int x = hasMeter ? (width - WIDTH) / 2 : (width + left - ICON_FRAME_SIZE) / 2;
        int bottom = height - occupied;
        int y = (height / 2 + bottom - ICON_FRAME_SIZE) / 2;
        y = Math.min(y, bottom - STEP - 5);
        return new HudPosition(Mth.clamp(x + dx, left + 3, Math.max(left + 3, width - right - 3)),
                Mth.clamp(y + dy, 3, Math.max(3, height - STEP - 3)));
    }

    private void drawRow(ForgeGui gui, GuiGraphics graphics, IAbnormalCapability cap, int main, HudPosition pos, long now) {
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(pos.x(), pos.y(), 0);
            if (main >= 0) {
                Icon current = icons.get(main);
                gui.setupOverlayRenderState(true, false);
                AbnormalTargetIcons.drawIcon(graphics, current);
                graphics.setColor(1, 1, 1, 1);
                drawMainMeter(graphics, current.type(), cap.get(current.type()), now);
                pose.translate(-STEP, 0, 0);
            }
            for (int i = 0; i < icons.size(); i++) {
                if (i == main) continue;
                Icon icon = icons.get(i);
                gui.setupOverlayRenderState(true, false);
                AbnormalTargetIcons.drawIcon(graphics, icon);
                graphics.setColor(1, 1, 1, 1);
                if (icon.dimRows() >= 0) drawMiniMeter(graphics, icon.type(), ICON_FRAME_SIZE - icon.dimRows());
                pose.translate(-STEP, 0, 0);
            }
        } finally {
            pose.popPose();
            gui.setupOverlayRenderState(true, true);
        }
    }

    private static void drawMainMeter(GuiGraphics graphics, AbnormalType type, AbnormalData data, long now) {
        int y = (ICON_FRAME_SIZE - FRAME_HEIGHT) / 2;
        // 上一次出血图标尚未碎完时，下一次出血就可能开始累积。
        if (!data.iconActive && data.buildupFraction() > 0) {
            drawMeter(graphics, BAR_OFFSET_X, y, type, data.buildupFraction(), false, true);
            return;
        }
        long elapsed = now - data.lastTriggerMillis;
        if (elapsed < TRIGGER_FLASH_MILLIS) {
            float t = elapsed / (float) TRIGGER_FLASH_MILLIS;
            int shake = Math.round(2.4F * (1 - t) * Mth.sin(31 * t));
            drawMeter(graphics, BAR_OFFSET_X + shake, y, type, 1, true, false);
            return;
        }
        float t = (elapsed - TRIGGER_FLASH_MILLIS) / (float) SHATTER_MILLIS;
        var pose = graphics.pose();
        graphics.setColor(1, 1, 1, 1 - t * t);
        // 碎片沿不规则裂纹向外弹开，随后以相同的加速度下落。
        for (int col = 0; col < 9; col++) {
            int left = col * TEXTURE_WIDTH / 9;
            int right = (col + 1) * TEXTURE_WIDTH / 9;
            int split = 4 + col * 7 % 6;
            for (int row = 0; row < 2; row++) {
                int top = row == 0 ? 0 : split, bottom = row == 0 ? split : FRAME_HEIGHT;
                float cx = (left + right) * 0.5F, cy = (top + bottom) * 0.5F;
                float vx = (col - 4) * 3 + (row == 0 ? -2 : 2);
                float vy = row * 12 - 17 + col * 5 % 9;
                pose.pushPose();
                pose.translate(BAR_OFFSET_X + cx + vx * t, y + cy + vy * t + 21 * t * t, 0);
                pose.mulPose(Axis.ZP.rotationDegrees((row == 0 ? 1 : -1) * (45 + col * 13) * t));
                pose.translate(-cx, -cy, 0);
                drawSlice(graphics, 0, 0, type, left, top, right, bottom, FILL_WIDTH);
                pose.popPose();
            }
        }
        graphics.setColor(1, 1, 1, 1);
    }

    private static void drawNotice(GuiGraphics graphics, Font font, IAbnormalCapability cap, long now, int width, int height) {
        long latest = Long.MIN_VALUE;
        for (AbnormalType type : TYPES) latest = Math.max(latest, cap.get(type).lastTriggerMillis);
        if (latest == Long.MIN_VALUE || now < latest || now - latest >= NOTICE_MILLIS) return;
        long age = now - latest;
        // 一次攻击可能触发多种异常，将名称排列在同一行。
        var text = Component.empty();
        for (AbnormalType type : TYPES) {
            if (cap.get(type).lastTriggerMillis < latest - 75) continue;
            if (!text.getSiblings().isEmpty()) text.append("  ·  ");
            text.append(Component.translatable("lhweaponstrengthen.hud.abnormal." + type.name().toLowerCase(Locale.ROOT)));
        }
        drawBanner(graphics, font, text, age, width, height);
    }

    private static void drawBanner(GuiGraphics graphics, Font font, Component text, long age, int width, int height) {
        float alpha = Math.min(1, Math.min(age / 90F, (NOTICE_MILLIS - age) / 400F));
        if (alpha < 0.02F) return;

        int textWidth = font.width(text);
        float scale = Math.min(1.5F, (width - 16F) / Math.max(1, textWidth));
        int half = Math.round(font.lineHeight * scale);
        int center = height / 2;
        int edge = Math.round(74 * alpha) << 24, middle = Math.round(162 * alpha) << 24;
        graphics.fillGradient(0, center - half, width, center, edge, middle);
        graphics.fillGradient(0, center, width, center + half, middle, edge);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(width * 0.5F, center, 0);
        pose.scale(scale, scale, 1);
        graphics.drawString(font, text, -textWidth / 2, -font.lineHeight / 2,
                (Math.round(255 * alpha) << 24) | 0xFFFFFF, false);
        pose.popPose();
    }
}
