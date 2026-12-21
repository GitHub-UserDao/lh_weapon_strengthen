package dev.lhkongyu.lhweaponstrengthen.renderType;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.LHInternalShaders;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.TridentModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

public class ItemOutlineRenderType extends RenderType {

    private static final double SHIMMER_PERIOD_MILLIS = 3200.0D;
    private static final ShaderStateShard RENDERTYPE_ITEM_OUTLINE = new ShaderStateShard(LHInternalShaders::getRenderTypeItemOutline);
    private static final TexturingStateShard OUTLINE_SHIMMER = new TexturingStateShard(
            "lh_item_outline_shimmer", () -> setupLayer(false), () -> {});
    private static final TexturingStateShard SURFACE_TINT = new TexturingStateShard(
            "lh_item_surface_tint", () -> setupLayer(true), () -> {});
    private static final ShaderStateShard POWDER_SHADER = new ShaderStateShard(LHInternalShaders::getPowder);
    private static final ResourceLocation[] POWDER_STROKE_FRAMES = createPowderStrokeFrames();
    private static final long POWDER_FRAME_MILLIS = 75L;
    private static int previousPowderTexture;

    private static final TexturingStateShard POWDER_TEXTURE = new TexturingStateShard("lh_powder_stroke_texture",
            ItemOutlineRenderType::setupPowderLayer, () -> RenderSystem.setShaderTexture(1, previousPowderTexture));

    private static final RenderType OUTLINE = createLayer("lh_item_outline", InventoryMenu.BLOCK_ATLAS, false);
    private static final RenderType TRIDENT_OUTLINE = createLayer("lh_trident_outline", TridentModel.TEXTURE, false);
    private static final RenderType TINT = createLayer("lh_item_tint", InventoryMenu.BLOCK_ATLAS, true);
    private static final RenderType TRIDENT_TINT = createLayer("lh_trident_tint", TridentModel.TEXTURE, true);
    private static final RenderType POWDER_OUTLINE = createPowderLayer("lh_powder_outline", InventoryMenu.BLOCK_ATLAS);
    private static final RenderType TRIDENT_POWDER_OUTLINE = createPowderLayer("lh_trident_powder_outline", TridentModel.TEXTURE);
    static final RenderType POWDER_MASK = createPowderMask("lh_powder_mask", InventoryMenu.BLOCK_ATLAS);
    static final RenderType TRIDENT_POWDER_MASK = createPowderMask("lh_trident_powder_mask", TridentModel.TEXTURE);

    // 蒙皮物品使用独立贴图，不从物品栏图集中取样。
    record MeshLayers(RenderType mask, RenderType outline) {}
    static boolean isEffectShader(ShaderStateShard shader) {
        return shader == RENDERTYPE_EYES_SHADER || shader == RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER
                || shader == RENDERTYPE_ENERGY_SWIRL_SHADER || shader == RENDERTYPE_ENTITY_SHADOW_SHADER
                || shader == RENDERTYPE_ITEM_OUTLINE || shader == POWDER_SHADER;
    }

    static final java.util.function.Function<ResourceLocation, MeshLayers> MESH_LAYERS = Util.memoize(texture ->
            new MeshLayers(createPowderMask("lh_mesh_mask", texture), createLayer("lh_mesh_outline", texture, false)));
    static final RenderType POWDER_DISTANCE = create("lh_powder_distance", DefaultVertexFormat.POSITION,
            VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(LHInternalShaders::getPowderDistance))
                    .setDepthTestState(NO_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL)
                    .createCompositeState(false));
    static final RenderType POWDER_RIM = create("lh_powder_rim", DefaultVertexFormat.POSITION,
            VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(LHInternalShaders::getPowderRim))
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).createCompositeState(false));

    public ItemOutlineRenderType(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static RenderType getRenderType() {
        return OUTLINE;
    }

    public static RenderType getTridentOutline() {
        return TRIDENT_OUTLINE;
    }

    public static RenderType getTintRenderType() {
        return TINT;
    }

    public static RenderType getTridentTint() {
        return TRIDENT_TINT;
    }

    public static RenderType getPowderOutline() {
        return POWDER_OUTLINE;
    }

    public static RenderType getTridentPowderOutline() {
        return TRIDENT_POWDER_OUTLINE;
    }

    private static RenderType createLayer(String name, ResourceLocation texture, boolean tint) {
        return create(name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                outlineState(texture)
                        .setShaderState(RENDERTYPE_ITEM_OUTLINE)
                        .setTexturingState(tint ? SURFACE_TINT : OUTLINE_SHIMMER)
                        .setDepthTestState(tint ? EQUAL_DEPTH_TEST : LEQUAL_DEPTH_TEST)
                        .createCompositeState(false));
    }

    private static RenderType createPowderLayer(String name, ResourceLocation texture) {
        return create(name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 4096, false, false,
                outlineState(texture).setShaderState(POWDER_SHADER).setTexturingState(POWDER_TEXTURE)
                        .setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false));
    }

    private static RenderType createPowderMask(String name, ResourceLocation texture) {
        return create(name, DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 256, false, false,
                CompositeState.builder()
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setShaderState(new ShaderStateShard(LHInternalShaders::getPowderMask))
                        .setDepthTestState(LEQUAL_DEPTH_TEST).setCullState(NO_CULL).createCompositeState(false));
    }

    private static CompositeState.CompositeStateBuilder outlineState(ResourceLocation texture) {
        return CompositeState.builder()
                .setTextureState(new TextureStateShard(texture, false, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setLightmapState(NO_LIGHTMAP)
                .setOverlayState(NO_OVERLAY)
                .setWriteMaskState(COLOR_WRITE);
    }

    private static void setupPowderLayer() {
        previousPowderTexture = RenderSystem.getShaderTexture(1);
        RenderSystem.setShaderTexture(1, powderStrokeTexture());
    }

    static ResourceLocation powderStrokeTexture() {
        int frame = (int) (Util.getMillis() / POWDER_FRAME_MILLIS % POWDER_STROKE_FRAMES.length);
        return POWDER_STROKE_FRAMES[frame];
    }

    private static ResourceLocation[] createPowderStrokeFrames() {
        ResourceLocation[] frames = new ResourceLocation[8];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = new ResourceLocation(LHWeaponStrengthen.MODID,
                    "textures/gui/stroke/powder_stroke_" + (i + 1) + ".png");
        }
        return frames;
    }

    static float tintStrength() {
        return 0.24F * Minecraft.getInstance().options.glintStrength().get().floatValue();
    }

    private static void setupLayer(boolean tint) {
        var shader = LHInternalShaders.getRenderTypeItemOutline();
        if (shader == null) return;
        var options = Minecraft.getInstance().options;
        double speed = options.glintSpeed().get() * 2.0D;
        float strength = options.glintStrength().get().floatValue();
        float phase = (float) ((Util.getMillis() * speed % SHIMMER_PERIOD_MILLIS) / SHIMMER_PERIOD_MILLIS);
        shader.safeGetUniform("OutlinePhase").set(phase);
        shader.safeGetUniform("OutlineStrength").set(speed > 0.0D ? strength : 0.0F);
        shader.safeGetUniform("SurfaceTint").set(tint ? tintStrength() : -1.0F);
        PowderRimRenderer.setupOutlineMask(shader);
    }
}
