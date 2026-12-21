package dev.lhkongyu.lhweaponstrengthen.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.LHInternalShaders;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import dev.lhkongyu.lhweaponstrengthen.registry.GemVisualRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class GuiDustBorderMixin {
    @Unique
    private static final ResourceLocation LH_DUST_BORDER =
            new ResourceLocation(LHWeaponStrengthen.MODID, "textures/gui/common_border.png");
    @Unique
    private static final int LH_DUST_BORDER_SIZE = 16;
    @Unique
    private static final float LH_DUST_BORDER_SWEEP_TICKS = 40.0F;

    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("HEAD"))
    private void lh_miracle_road$renderDustBorder(Font font, ItemStack stack, int x, int y, String count, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (stack.isEmpty() || minecraft.level == null) return;
        long gameTime = minecraft.level.getGameTime();
        DustInfusion.Coating dust = DustInfusion.getActive(stack, gameTime);
        if (dust == null) return;
        int color = GemVisualRegistry.getColor(dust.type().gem());
        if (color == 0) return;

        float fraction = dust.remainingFraction(gameTime, minecraft.getFrameTime());
        if (fraction <= 0.0F) return;
        var shader = LHInternalShaders.getGuiDustBorder();
        if (shader == null) return;
        float wipe = 1.0F - fraction;
        float elapsed = dust.permanent() ? gameTime % LH_DUST_BORDER_SWEEP_TICKS + minecraft.getFrameTime()
                : wipe * dust.durationTicks();
        shader.safeGetUniform("WipeProgress").set(wipe);
        shader.safeGetUniform("SweepProgress").set((elapsed % LH_DUST_BORDER_SWEEP_TICKS) / LH_DUST_BORDER_SWEEP_TICKS);

        int red = color >> 16 & 255;
        int green = color >> 8 & 255;
        int blue = color & 255;
        int alpha = color >>> 24;
        GuiGraphics graphics = (GuiGraphics) (Object) this;
        graphics.flush();
        var pose = graphics.pose().last().pose();
        int right = x + LH_DUST_BORDER_SIZE;
        int bottom = y + LH_DUST_BORDER_SIZE;
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, LH_DUST_BORDER);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            var vertices = Tesselator.getInstance().getBuilder();
            vertices.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
            vertices.vertex(pose, x, y, 200).color(red, green, blue, alpha).uv(0, 0).endVertex();
            vertices.vertex(pose, x, bottom, 200).color(red, green, blue, alpha).uv(0, 1).endVertex();
            vertices.vertex(pose, right, bottom, 200).color(red, green, blue, alpha).uv(1, 1).endVertex();
            vertices.vertex(pose, right, y, 200).color(red, green, blue, alpha).uv(1, 0).endVertex();
            BufferUploader.drawWithShader(vertices.end());
        } finally {
            RenderSystem.disableBlend();
        }
    }
}
