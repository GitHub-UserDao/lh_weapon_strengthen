package dev.lhkongyu.lhweaponstrengthen.client.shaders;

import net.minecraft.client.renderer.ShaderInstance;

import javax.annotation.Nullable;

public class LHInternalShaders {

    private static ShaderInstance renderTypeMagic;

    private static ShaderInstance renderTypeItemOutline;
    private static ShaderInstance guiDustBorder;
    private static ShaderInstance powder;
    private static ShaderInstance powderMask;
    private static ShaderInstance powderDistance;
    private static ShaderInstance powderRim;

    @Nullable
    public static ShaderInstance getRenderTypeMagic() {
        return renderTypeMagic;
    }

    public static void setRenderTypeMagic(ShaderInstance instance) {
        renderTypeMagic = instance;
    }

    @Nullable
    public static ShaderInstance getRenderTypeItemOutline() {
        return renderTypeItemOutline;
    }

    public static void setRenderTypeItemOutline(ShaderInstance instance) {
        renderTypeItemOutline = instance;
    }

    @Nullable
    public static ShaderInstance getGuiDustBorder() {
        return guiDustBorder;
    }

    public static void setGuiDustBorder(ShaderInstance instance) {
        guiDustBorder = instance;
    }

    @Nullable
    public static ShaderInstance getPowder() {
        return powder;
    }

    public static void setPowder(ShaderInstance instance) {
        powder = instance;
    }

    @Nullable
    public static ShaderInstance getPowderMask() {
        return powderMask;
    }

    public static void setPowderMask(ShaderInstance instance) {
        powderMask = instance;
    }

    @Nullable
    public static ShaderInstance getPowderDistance() {
        return powderDistance;
    }

    public static void setPowderDistance(ShaderInstance instance) {
        powderDistance = instance;
    }

    @Nullable
    public static ShaderInstance getPowderRim() {
        return powderRim;
    }

    public static void setPowderRim(ShaderInstance instance) {
        powderRim = instance;
    }
}
