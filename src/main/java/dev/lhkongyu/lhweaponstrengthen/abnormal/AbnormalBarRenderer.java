package dev.lhkongyu.lhweaponstrengthen.abnormal;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.AbnormalProvider;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig.AbnormalHudAnchor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID, value = Dist.CLIENT)
public final class AbnormalBarRenderer implements IGuiOverlay {
    private static final ResourceLocation TEXTURE = new ResourceLocation(LHWeaponStrengthen.MODID, "textures/gui/abnormal.png");
    static final ResourceLocation ICON_FRAME = abnormalTexture("frame");
    private static final ResourceLocation BLEED_ICON = abnormalTexture("bleed");
    private static final ResourceLocation FROST_ICON = abnormalTexture("frost");
    private static final ResourceLocation POISON_ICON = abnormalTexture("poison");
    private static final ResourceLocation BURN_ICON = abnormalTexture("burn");
    private static final ResourceLocation BLACK_FLAME_ICON = abnormalTexture("black_flame");
    private static final ResourceLocation SAKURA_SLASH_ICON = abnormalTexture("sakura_slash");
    private static final AbnormalType[] STATUS_ORDER = AbnormalType.values();
    private static final double TARGET_RANGE = 24.0;
    private static final long TARGET_HOLD_MILLIS = 600;
    static final long TRIGGER_FLASH_MILLIS = 260;
    static final int TEXTURE_WIDTH = 117;
    static final int FRAME_HEIGHT = 13;
    private static final int FILL_INSET = 3;
    private static final int FILL_HEIGHT = 7;
    static final int FILL_WIDTH = TEXTURE_WIDTH - 2 * FILL_INSET;
    private static final int TEXTURE_HEIGHT = FRAME_HEIGHT + 6 * FILL_HEIGHT;
    static final int ICON_SIZE = 16;
    static final int ICON_FRAME_SIZE = 18;
    static final int ICON_INSET = (ICON_FRAME_SIZE - ICON_SIZE) / 2;
    static final int BAR_OFFSET_X = ICON_FRAME_SIZE + 3;
    static final int WIDTH = BAR_OFFSET_X + TEXTURE_WIDTH;
    private static final int HEADER_HEIGHT = 11;
    private static final int ROW_HEIGHT = ICON_FRAME_SIZE + 2;
    private static int bossBarBottom;
    private static int playerLeft, playerRight, playerTop;

    private LivingEntity focused;
    private long lastAimMillis;
    private int lastPickTick = -1;

    @SubscribeEvent
    public static void onWorldRender(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            AbnormalTargetIcons.captureView(event);
        }
    }

    @SubscribeEvent
    public static void onGuiFrame(RenderGuiEvent.Pre event) {
        bossBarBottom = 0;
        playerTop = -1;
    }

    static void reservePlayerRow(int left, int right, int top) {
        playerLeft = left;
        playerRight = right;
        playerTop = top;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        bossBarBottom = Math.max(bossBarBottom, event.getY() + 5);
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        var config = LHWeaponStrengthenConfig.CLIENT;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.screen != null || minecraft.options.hideGui
                || player.isSpectator() || !config.ABNORMAL_HUD_ENABLED.get()) {
            focused = null;
            lastPickTick = -1;
            return;
        }

        long now = Util.getMillis();
        AbnormalTargetIcons.drawTracked(gui, graphics, player, partialTick, now);
        LivingEntity target = updateFocus(minecraft, player, now);
        if (target == null) return;

        target.getCapability(AbnormalProvider.CAPABILITY).ifPresent(cap -> {
            List<BarData> bars = new ArrayList<>(STATUS_ORDER.length);
            for (AbnormalType type : STATUS_ORDER) {
                AbnormalData data = cap.get(type);
                boolean flash = data.triggeredWithin(now, TRIGGER_FLASH_MILLIS);
                float progress = data.barProgress(target.level().getGameTime(), partialTick);
                if (progress > 0.0F || flash) {
                    bars.add(new BarData(type, progress, flash, data.activeUntilTick <= 0));
                }
            }
            if (bars.isEmpty()) return;

            AbnormalHudAnchor anchor = config.ABNORMAL_HUD_ANCHOR.get();
            int effectsBottom = anchor == AbnormalHudAnchor.TOP_RIGHT ? effectsBottom(minecraft, player) : 0;
            HudPosition position = layout(anchor, screenWidth, screenHeight, config.ABNORMAL_HUD_OFFSET_X.get(),
                    config.ABNORMAL_HUD_OFFSET_Y.get(), bossBarBottom, effectsBottom, bars.size());
            drawTarget(graphics, minecraft.font, target, position, bars);
        });
    }

    private LivingEntity updateFocus(Minecraft minecraft, LocalPlayer player, long now) {
        if (focused != null && !canShow(player, focused)) {
            focused = null;
            lastPickTick = -1;
        }
        if (player.tickCount != lastPickTick) {
            lastPickTick = player.tickCount;
            LivingEntity aimed = pickTarget(minecraft, player);
            if (aimed != null) {
                focused = aimed;
                lastAimMillis = now;
            } else if (focused != null && !player.hasLineOfSight(focused)) {
                focused = null;
            }
        }
        if (focused != null && now - lastAimMillis >= TARGET_HOLD_MILLIS) focused = null;
        return focused;
    }

    private static LivingEntity pickTarget(Minecraft minecraft, LocalPlayer player) {
        if (minecraft.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living
                && canShow(player, living)) return living;

        // 原版攻击选取距离太短，远程战斗需要额外检测目标，射线仍会被方块阻挡。
        Entity camera = minecraft.getCameraEntity();
        if (camera == null) return null;
        Vec3 start = camera.getEyePosition();
        Vec3 end = camera.pick(TARGET_RANGE, 1.0F, false).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(camera, start, end,
                camera.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.0),
                entity -> !entity.isSpectator() && entity.isPickable(), start.distanceToSqr(end));
        return hit != null && hit.getEntity() instanceof LivingEntity living && canShow(player, living) ? living : null;
    }

    private static boolean canShow(LocalPlayer player, LivingEntity target) {
        return target != player && target.level() == player.level() && target.isAlive() && !target.isRemoved()
                && !target.isInvisibleTo(player) && player.distanceToSqr(target) <= TARGET_RANGE * TARGET_RANGE;
    }

    private static int effectsBottom(Minecraft minecraft, LocalPlayer player) {
        int demoOffset = minecraft.isDemo() ? 15 : 0;
        int bottom = 0;
        for (var effect : player.getActiveEffects()) {
            if (!effect.showIcon() || !IClientMobEffectExtensions.of(effect).isVisibleInGui(effect)) continue;
            if (!effect.getEffect().isBeneficial()) return 51 + demoOffset;
            bottom = 25 + demoOffset;
        }
        return bottom;
    }

    static HudPosition layout(AbnormalHudAnchor anchor, int screenWidth, int screenHeight, int offsetX, int offsetY,
                              int bossBottom, int effectsBottom, int rows) {
        int height = HEADER_HEIGHT + rows * ROW_HEIGHT;
        int x = switch (anchor) {
            case TOP, CROSSHAIR -> (screenWidth - WIDTH) / 2;
            case TOP_RIGHT -> screenWidth - WIDTH - 4;
            case LEFT -> 14;
            case RIGHT -> screenWidth - WIDTH - 14;
        };
        x = Mth.clamp(x + offsetX, 4, Math.max(4, screenWidth - WIDTH - 4));
        int y = (screenHeight - height) / 2;
        if (anchor == AbnormalHudAnchor.TOP_RIGHT) {
            y = effectsBottom + 4;
            int bossCenter = screenWidth / 2;
            if (bossBottom > 0 && x < bossCenter + 91 && x + WIDTH > bossCenter - 91) {
                y = Math.max(y, bossBottom + 6);
            }
        } else if (anchor == AbnormalHudAnchor.TOP) {
            y = bossBottom > 0 ? bossBottom + 6 : 4;
        } else if (anchor == AbnormalHudAnchor.CROSSHAIR) {
            int below = screenHeight / 2 + 23;
            int above = screenHeight / 2 - 16 - height;
            int top = below + offsetY;
            boolean overlapsPlayer = playerTop >= 0 && x < playerRight && x + WIDTH > playerLeft
                    && top < playerTop + ROW_HEIGHT + 4 && top + height > playerTop - 3;
            y = (overlapsPlayer || below + height > screenHeight - 42) && above >= 4 ? above : below;
        }
        return new HudPosition(x, Mth.clamp(y + offsetY, 4, Math.max(4, screenHeight - height - 4)));
    }

    private static void drawTarget(GuiGraphics graphics, Font font, LivingEntity target, HudPosition position, List<BarData> bars) {
        String name = font.plainSubstrByWidth(target.getDisplayName().getString(), WIDTH);
        graphics.drawString(font, name, position.x + (WIDTH - font.width(name)) / 2, position.y, 0xFFF2F2F2, true);
        for (int i = 0; i < bars.size(); i++) {
            drawBar(graphics, position.x, position.y + HEADER_HEIGHT + i * ROW_HEIGHT, bars.get(i));
        }
    }

    private static void drawBar(GuiGraphics graphics, int x, int y, BarData bar) {
        graphics.blit(ICON_FRAME, x, y, 0.0F, 0.0F, ICON_FRAME_SIZE, ICON_FRAME_SIZE, ICON_FRAME_SIZE, ICON_FRAME_SIZE);
        graphics.blit(icon(bar.type), x + ICON_INSET, y + ICON_INSET, 0.0F, 0.0F, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);

        drawMeter(graphics, x + BAR_OFFSET_X, y + (ICON_FRAME_SIZE - FRAME_HEIGHT) / 2,
                bar.type, bar.progress, bar.flash, bar.showThreshold);
    }

    static void drawMeter(GuiGraphics graphics, int x, int y, AbnormalType type, float progress,
                          boolean flash, boolean showThreshold) {
        drawSlice(graphics, x, y, type, 0, 0, TEXTURE_WIDTH, FRAME_HEIGHT, flash ? FILL_WIDTH : fillWidth(progress));
        int left = x + FILL_INSET + 1, right = x + TEXTURE_WIDTH - FILL_INSET - 1;
        if (flash) graphics.fill(left, y + FILL_INSET, right, y + FILL_INSET + FILL_HEIGHT, 0xAAFFFFFF);
        else if (showThreshold && progress >= 0.85F) graphics.fill(left, y + 2, right, y + 3, 0xC8FFDEA0);
    }

    // 外框和填充位于图集的不同行，需要按同一块碎片的范围裁剪。
    static void drawSlice(GuiGraphics graphics, int x, int y, AbnormalType type, int left, int top,
                          int right, int bottom, int fill) {
        graphics.blit(TEXTURE, x + left, y + top, (float) left, top, right - left, bottom - top, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        left = Math.max(left, FILL_INSET);
        top = Math.max(top, FILL_INSET);
        right = Math.min(right, FILL_INSET + fill);
        bottom = Math.min(bottom, FILL_INSET + FILL_HEIGHT);
        if (left < right && top < bottom) {
            graphics.blit(TEXTURE, x + left, y + top, (float) left, fillRow(type) + top - FILL_INSET,
                    right - left, bottom - top, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        }
    }

    static void drawMiniMeter(GuiGraphics graphics, AbnormalType type, int lit) {
        int y = ICON_FRAME_SIZE + 1;
        graphics.fill(0, y, ICON_FRAME_SIZE, y + 2, 0xB0000000);
        if (lit > 0) graphics.blit(TEXTURE, 0, y, (float) FILL_INSET, fillRow(type) + 2, lit, 2, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    private static int fillRow(AbnormalType type) {
        int row = switch (type) {
            case FROST -> 0;
            case BLEED -> 1;
            case POISON -> 2;
            case BURN -> 3;
            case BLACK_FLAME -> 4;
            case SAKURA_SLASH -> 5;
        };
        return FRAME_HEIGHT + row * FILL_HEIGHT;
    }

    static int fillWidth(float progress) {
        if (!(progress > 0.0F)) return 0;
        if (progress >= 1.0F) return FILL_WIDTH;
        return Mth.clamp(Math.round(progress * FILL_WIDTH), 1, FILL_WIDTH - 1);
    }

    private static ResourceLocation abnormalTexture(String name) {
        return new ResourceLocation(LHWeaponStrengthen.MODID, "textures/gui/abnormal/" + name + ".png");
    }

    static ResourceLocation icon(AbnormalType type) {
        return switch (type) {
            case BLEED -> BLEED_ICON;
            case FROST -> FROST_ICON;
            case POISON -> POISON_ICON;
            case BURN -> BURN_ICON;
            case BLACK_FLAME -> BLACK_FLAME_ICON;
            case SAKURA_SLASH -> SAKURA_SLASH_ICON;
        };
    }

    record HudPosition(int x, int y) {}
    private record BarData(AbnormalType type, float progress, boolean flash, boolean showThreshold) {}
}
