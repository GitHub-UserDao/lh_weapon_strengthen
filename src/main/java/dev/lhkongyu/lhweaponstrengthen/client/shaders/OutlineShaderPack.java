package dev.lhkongyu.lhweaponstrengthen.client.shaders;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;

/** 仅客户端按需访问此接口，方法签名、Mixin 目标和模组依赖均不直接引用 Iris 类。 */
public enum OutlineShaderPack {
    VANILLA, WORLD, SHADOW;

    private static final Api API = findApi();
    private static boolean failed;

    public static boolean available() {
        return API != null;
    }

    public static OutlineShaderPack current(boolean gui) {
        if (API == null) return VANILLA;
        if (failed) return gui ? VANILLA : WORLD;
        try {
            if (!(boolean) API.enabled.invoke(API.instance)) return VANILLA;
            if ((boolean) API.shadow.invoke(API.instance)) return SHADOW;
            return gui ? VANILLA : WORLD;
        } catch (ReflectiveOperationException | LinkageError e) {
            failed = true;
            LogUtils.getLogger().warn("Iris state query failed, deferring world outlines", e);
            return gui ? VANILLA : WORLD;
        }
    }

    private static Api findApi() {
        try {
            Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            return new Api(type.getMethod("getInstance").invoke(null), type.getMethod("isShaderPackInUse"),
                    type.getMethod("isRenderingShadowPass"));
        } catch (ClassNotFoundException absent) {
            return null;
        } catch (ReflectiveOperationException | LinkageError e) {
            LogUtils.getLogger().warn("Could not initialize optional Iris API", e);
            return null;
        }
    }

    private record Api(Object instance, Method enabled, Method shadow) {}
}
