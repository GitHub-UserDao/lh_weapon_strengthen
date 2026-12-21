package dev.lhkongyu.lhweaponstrengthen.renderType;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.LHInternalShaders;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;

import java.util.function.Function;

public class CommonRenderType extends RenderType {

    protected static final ShaderStateShard RENDERTYPE_MAGIC = new ShaderStateShard(LHInternalShaders::getRenderTypeMagic);

    // 光柱沿用魔法特效的双面透明混合，只借用原版不计算方向光的着色器。
    // 不使用眼睛材质的叠加混合。透明区域不写深度，仍由场景深度遮挡光柱。
    private static final Function<ResourceLocation, RenderType> MAGIC_BEAM = Util.memoize(texture ->
            create("lhweaponstrengthen_magic_beam", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                    1536, false, true, CompositeState.builder()
                            .setShaderState(RENDERTYPE_EYES_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)));

    public static RenderType magicBeam(ResourceLocation texture) {
        return MAGIC_BEAM.apply(texture);
    }

    public CommonRenderType(String p_173178_, VertexFormat p_173179_, VertexFormat.Mode p_173180_, int p_173181_, boolean p_173182_, boolean p_173183_, Runnable p_173184_, Runnable p_173185_) {
        super(p_173178_, p_173179_, p_173180_, p_173181_, p_173182_, p_173183_, p_173184_, p_173185_);
    }

    public static RenderType magic(ResourceLocation locationIn) {
        return create("magic",
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                1536, false, true,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_MAGIC)
                        .setTextureState(new TextureStateShard(locationIn, false, false))
                        .setTexturingState(new OffsetTexturingStateShard(0, 0))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(NO_OVERLAY)
                        .createCompositeState(false));
    }
}
