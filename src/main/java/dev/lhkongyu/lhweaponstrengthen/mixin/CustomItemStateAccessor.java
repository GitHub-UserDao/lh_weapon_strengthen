package dev.lhkongyu.lhweaponstrengthen.mixin;

import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderType.CompositeState.class)
public interface CustomItemStateAccessor {
    @Accessor("textureState")
    RenderStateShard.EmptyTextureStateShard lh_miracle_road$textureState();

    @Accessor("shaderState")
    RenderStateShard.ShaderStateShard lh_miracle_road$shaderState();
}
