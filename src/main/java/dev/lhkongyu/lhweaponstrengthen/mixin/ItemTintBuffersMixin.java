package dev.lhkongyu.lhweaponstrengthen.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import dev.lhkongyu.lhweaponstrengthen.renderType.ItemOutlineRenderType;
import java.util.SortedMap;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderBuffers.class)
public abstract class ItemTintBuffersMixin {
    @Shadow @Final private SortedMap<RenderType, BufferBuilder> fixedBuffers;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void lh_miracle_road$queueItemTintAfterBase(CallbackInfo ci) {
        for (RenderType layer : new RenderType[]{ItemOutlineRenderType.getTintRenderType(),
                ItemOutlineRenderType.getTridentTint()}) {
            fixedBuffers.put(layer, new BufferBuilder(layer.bufferSize()));
        }
    }
}
