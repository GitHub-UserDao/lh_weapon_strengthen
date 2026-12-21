package dev.lhkongyu.lhweaponstrengthen.registry;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** 武器附着粒子的六种运动风格。这里只保存资源和参数，服务端也能安全读取。 */
public sealed interface CoatingPattern {
    int interval();
    Layer layer();

    default Layer layerAt(long slot) {
        return layer();
    }

    /** 半径、纵向位移和横向摆幅均以武器跨度为单位。正值上升，负值下落。 */
    record Layer(List<ResourceLocation> frames, int lifetime, float radius, float travel, float sway) {
        public Layer {
            frames = List.copyOf(frames);
            if (frames.isEmpty() || lifetime < 1 || !Float.isFinite(radius) || radius <= 0
                    || !Float.isFinite(travel) || !Float.isFinite(sway)) {
                throw new IllegalArgumentException("Invalid coating layer");
            }
        }
    }

    /** 贴图路径相对于 textures/particle，可指定命名空间，默认使用本模组。 */
    static Layer layer(String prefix, int first, int count, int lifetime, float radius, float travel, float sway) {
        ResourceLocation path = prefix.contains(":") ? new ResourceLocation(prefix)
                : new ResourceLocation(LHWeaponStrengthen.MODID, prefix);
        var frames = new ArrayList<ResourceLocation>();
        for (int i = 0; i < count; i++) {
            frames.add(new ResourceLocation(path.getNamespace(),
                    "textures/particle/" + path.getPath() + (first + i) + ".png"));
        }
        return new Layer(frames, lifetime, radius, travel, sway);
    }

    /** 火焰风格。逐帧播放火苗，调小 interval 可增加密度，调小 travel 可让火焰贴近武器。 */
    record Flame(int interval, Layer layer) implements CoatingPattern {}

    /** 冰霜风格。layer 为冰晶，mist 为寒气，按生成批次交替出现。spin 只控制冰晶转角。 */
    record Frost(int interval, Layer layer, Layer mist, float spin) implements CoatingPattern {
        public Frost {
            if (mist == null || !Float.isFinite(spin)) throw new IllegalArgumentException("Invalid frost coating");
        }

        @Override public Layer layerAt(long slot) {
            return (slot & 1) == 0 ? layer : mist;
        }
    }

    /** 鲜血风格。swellTicks 指定切换到第二帧的时刻，releaseTick 指定离刃时刻，slideLimit 限制沿刃滑动距离。 */
    record Blood(int interval, Layer layer, int swellTicks, int releaseTick, float slideLimit) implements CoatingPattern {
        public Blood {
            if (layer.frames().size() < 2 || swellTicks < 1 || releaseTick <= swellTicks
                    || layer.lifetime() <= releaseTick || !Float.isFinite(slideLimit) || slideLimit < 0) {
                throw new IllegalArgumentException("Invalid blood coating");
            }
        }
    }

    /** 樱花风格。spin 为正反翻转角度，releaseTick 为花瓣脱离武器、开始独立飘落的时刻。 */
    record Petal(int interval, Layer layer, float spin, int releaseTick) implements CoatingPattern {
        public Petal(int interval, Layer layer, float spin) {
            this(interval, layer, spin, Math.min(3, layer.lifetime() - 1));
        }

        public Petal {
            if (!Float.isFinite(spin) || releaseTick < 0 || releaseTick >= layer.lifetime()) {
                throw new IllegalArgumentException("Invalid petal coating");
            }
        }
    }

    /** 上升风格。按 travel 和 sway 上浮摇摆，spin 为额外转角，设为 0 时仅随摆动倾斜。 */
    record Rising(int interval, Layer layer, float spin) implements CoatingPattern {
        public Rising {
            if (!Float.isFinite(spin)) throw new IllegalArgumentException("Invalid rising particle rotation");
        }
    }

    /** 闪电风格。radiusRange 为半径的随机增量上限，每次有 1/burstOneIn 的概率在 burstDelay 刻后追加电弧。 */
    record Lightning(int interval, Layer layer, float radiusRange, int burstOneIn, int burstDelay) implements CoatingPattern {
        public Lightning {
            if (!Float.isFinite(radiusRange) || radiusRange < 0 || burstOneIn < 1 || burstDelay < 0) {
                throw new IllegalArgumentException("Invalid lightning coating");
            }
        }
    }
}
