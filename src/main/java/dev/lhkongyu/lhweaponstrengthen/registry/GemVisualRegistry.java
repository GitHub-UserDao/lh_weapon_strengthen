package dev.lhkongyu.lhweaponstrengthen.registry;

import dev.lhkongyu.lhweaponstrengthen.tool.GemVisualTool;
import dev.lhkongyu.lhweaponstrengthen.tool.NameTool;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import static dev.lhkongyu.lhweaponstrengthen.registry.CoatingPattern.layer;

public final class GemVisualRegistry {
    private static final Map<String, Integer> COLORS = new ConcurrentHashMap<>();
    private static final Map<String, Supplier<? extends ParticleOptions>> TRAILS = new ConcurrentHashMap<>();
    private static final Map<String, CoatingPattern> COATINGS = new ConcurrentHashMap<>();
    public static final Map<String, Integer> EXTRA_COLORS = new ConcurrentHashMap<>();
    private static final Map<String, BladePattern> BLADE_PARTICLES = new ConcurrentHashMap<>();

    public enum BladeMode {
        /** 单粒子，沿刀刃外侧连续采样。 */
        SINGLE,
        /** 稀疏生成，首个采样点之后随机跳过部分采样点。 */
        SPARSE,
        /** 成对生成，分别位于刃尖和偏向握柄的一侧。 */
        PAIRED,
        /** 交替生成，奇偶采样点分别使用两种粒子。 */
        ALTERNATING,
        /** 泼洒效果，主粒子沿刃尖生成，副粒子间歇向角色外侧飞出。 */
        SPRAY
    }

    /** 刀光样式，first 为主粒子，second 为副粒子，maxSamples 限制每批采样数，spacing 为最小间距（格）。 */
    public record BladePattern(BladeMode mode, Supplier<? extends ParticleOptions> first,
                               Supplier<? extends ParticleOptions> second, int maxSamples, double spacing) {
        public BladePattern {
            if (mode == null || first == null || (mode != BladeMode.SINGLE && mode != BladeMode.SPARSE && second == null)
                    || maxSamples < 1 || !Double.isFinite(spacing) || spacing <= 0) {
                throw new IllegalArgumentException("Invalid blade particle pattern");
            }
        }

        public ParticleOptions particleAt(int index) {
            return mode == BladeMode.ALTERNATING && (index & 1) != 0 ? second.get() : first.get();
        }
    }

    static {
        registerColorsAndTrails();
        registerBladePatterns();
        registerCoatingPatterns();
    }

    // 描边颜色和投射物拖尾。延迟获取粒子，避免在 Forge 完成注册前访问实例。
    private static void registerColorsAndTrails() {
        // 火焰：橙红描边，投射物沿途生成火苗。
        builtin(NameTool.FLAME,       0xFF5D1D, () -> (SimpleParticleType) ParticleRegistry.FIRE_PARTICLE.get());
        // 黑火焰：深灰描边，投射物沿途生成黑火苗。
        builtin(NameTool.BLACK_FLAME, 0x303030, () -> ParticleRegistry.BLOCK_FIRE.get());
        // 樱花：粉色描边，拖尾使用原版樱花花瓣。
        builtin(NameTool.SAKURA,      0xFF9FC7, () -> ParticleTypes.CHERRY_LEAVES);
        // 闪电：橙金描边，拖尾使用随机旋转和镜像的短电弧。
        builtin(NameTool.LIGHTNING,   0xFF8A1D, () -> ParticleRegistry.RANDOM_LIGHTNING_ARC.get());
        // 暗：紫色描边，拖尾使用暗粒子。
        builtin(NameTool.DARK,        0xB000FF, () -> (SimpleParticleType) ParticleRegistry.DARK.get());
        // 鲜血：红色描边，拖尾使用会下落的血滴。
        builtin(NameTool.BLOOD,       0xFF0000, () -> (SimpleParticleType) ParticleRegistry.BLEED.get());
        // 毒：绿色描边，拖尾使用普通毒粒子。
        builtin(NameTool.POISON,      0x00FF00, () -> (SimpleParticleType) ParticleRegistry.POISON.get());
        // 冰霜：冰蓝描边，拖尾使用冰晶粒子。
        builtin(NameTool.ICE,         0x7FD5FF, () -> ParticleRegistry.FROST.get());
        // 锋利：灰色描边和同色光点拖尾。
        builtin(NameTool.SHARP,       0x8A8A8A, () -> GemVisualTool.photonTrail(0x8A8A8A));
        // 沉重：灰色描边和同色光点拖尾。
        builtin(NameTool.HEAVY,       0x8A8A8A, () -> GemVisualTool.photonTrail(0x8A8A8A));
        // 灵魂：米白描边，拖尾使用快速消散的灵魂粒子。
        builtin(NameTool.SOUL,        0xDBD9BF, () -> ParticleRegistry.FAST_SOUL.get());
        // 神圣：淡金描边，拖尾使用神圣粒子。
        builtin(NameTool.HOLY,        0xFFFF80, () -> ParticleRegistry.HOLY.get());
        // 修理光粉：仅注册薄荷绿色，不指定投射物拖尾。
        builtin(NameTool.REPAIR_LIGHT, 0xACE9CA, null);
    }

    /** 注册内置 RGB 颜色和拖尾粒子提供器，自动补足不透明度。传入 null 时使用默认拖尾。 */
    private static void builtin(String gem, int rgb, Supplier<? extends ParticleOptions> trail) {
        COLORS.put(gem, 0xFF000000 | rgb);
        if (trail != null) TRAILS.put(gem, trail);
    }

    /**
     * 手持武器的持续附着效果，独立于攻击刀光和投射物拖尾。
     * 每种风格的首个参数为生成间隔（游戏刻），间隔越短越密集。每把武器同时最多显示 3 个附着粒子。
     * layer 参数依次为贴图前缀、起始帧号、帧数、寿命（游戏刻）、半径、纵向位移、横向摆幅。
     * 半径、位移和摆幅按武器跨度计算，旋转角度使用弧度。
     */
    private static void registerCoatingPatterns() {
        // 火焰：普通火苗向上飘散，黑火焰生成更密集、贴近刀身。
        registerCoating(NameTool.FLAME, new CoatingPattern.Flame(7,
                layer("flame/fire_", 1, 8, 13, 0.145F, 0.18F, 0.011F)));
        // 黑火焰：缩短生成间隔，减小上升距离和横向摆幅，让黑焰贴近刀刃。
        registerCoating(NameTool.BLACK_FLAME, new CoatingPattern.Flame(4,
                layer("flame/block_fire_", 1, 8, 12, 0.17F, 0.045F, 0.004F)));

        // 冰霜：冰晶和寒气交替出现，末尾参数控制冰晶旋转角度。
        registerCoating(NameTool.ICE, new CoatingPattern.Frost(8,
                layer("blade/frost/frost_", 1, 8, 15, 0.095F, 0.065F, 0.011F),
                layer("blade/dark_frost/dark_frost_", 1, 8, 16, 0.13F, 0.12F, 0.021F), 1.2F));

        // 鲜血：第 4 刻变大，第 10 刻离刃，最大滑动距离为武器跨度的 9%。余下 4 刻用于容忍跳帧。
        registerCoating(NameTool.BLOOD, new CoatingPattern.Blood(15,
                layer("bleed/bleed_", 1, 4, 14, 0.161F, 0, 0), 4, 10, 0.09F));

        // 樱花：随机选择原版花瓣，翻转 3.5 弧度，第 3 刻离刃后独立飘落。
        registerCoating(NameTool.SAKURA, new CoatingPattern.Petal(15,
                layer("minecraft:cherry_", 0, 12, 24, 0.045F, -0.23F, 0.042F), 3.5F, 3));

        // 缓慢上升：末尾参数为旋转角度，填 0 时仅随摆动轻微倾斜。
        // 神圣：小光点旋转上升，作为同组粒子数量和寿命的参照。
        registerCoating(NameTool.HOLY, new CoatingPattern.Rising(9,
                layer("blade/holy/holy_", 1, 8, 21, 0.058F, 0.19F, 0.011F), 1.2F));
        // 毒：使用 poison_spew 贴图，横向摆幅比神圣更大。
        registerCoating(NameTool.POISON, new CoatingPattern.Rising(9,
                layer("blade/poison_spew/poison_spew_", 1, 8, 21, 0.103F, 0.16F, 0.021F), 0));
        // 暗：暗粒子轻微摇摆上升，不额外旋转。
        registerCoating(NameTool.DARK, new CoatingPattern.Rising(9,
                layer("dark/dark_", 1, 8, 21, 0.105F, 0.16F, 0.011F), 0));
        // 灵魂：使用从 0 开始的 11 帧普通灵魂贴图，独立于快速消散的拖尾。
        registerCoating(NameTool.SOUL, new CoatingPattern.Rising(9,
                layer("soul_", 0, 11, 21, 0.095F, 0.19F, 0.021F), 0));

        // 闪电：半径随机增加 0～0.10，每次有 1/4 概率延迟 2 刻追加一道电弧。
        registerCoating(NameTool.LIGHTNING, new CoatingPattern.Lightning(6,
                layer("lightning/lightning_arc_", 1, 8, 8, 0.115F, 0, 0), 0.10F, 4, 2));
    }

    /** 按属性 ID 注册手持武器的附着风格。同一 ID 再次注册时替换旧风格，不改变刀光或投射物。 */
    public static void registerCoating(String gem, CoatingPattern pattern) {
        if (gem == null || gem.isBlank() || pattern == null || pattern.interval() < 1
                || pattern.layer() == null) {
            throw new IllegalArgumentException("Invalid coating registration");
        }
        COATINGS.put(gem, pattern);
    }

    public static CoatingPattern getCoating(String gem) {
        return gem == null ? null : COATINGS.get(gem);
    }

    // 史诗战斗攻击时沿刀光生成的粒子。
    private static void registerBladePatterns() {
        // 火焰：沿刃尖生成火焰动画的后四帧。
        registerBladeParticle(NameTool.FLAME, () -> ParticleRegistry.BLADE_FIRE.get());
        // 黑火焰：沿刃尖生成黑火焰动画的后四帧。
        registerBladeParticle(NameTool.BLACK_FLAME, () -> ParticleRegistry.BLADE_BLOCK_FIRE.get());
        // 鲜血：每批最多采样 4 次，间距至少 0.20 格，血焰伴随向外泼洒的血滴。
        registerBladePattern(NameTool.BLOOD, new BladePattern(BladeMode.SPRAY,
                () -> ParticleRegistry.BLOOD_FLAME.get(), () -> (SimpleParticleType) ParticleRegistry.BLEED.get(), 4, 0.20));
        // 冰霜：寒气和冰晶逐次交替，先生成寒气。
        registerAlternatingBlade(NameTool.ICE, () -> ParticleRegistry.DARK_FROST.get(), () -> ParticleRegistry.FROST.get());
        // 神圣：金色暗纹与神圣光点逐次交替。
        registerAlternatingBlade(NameTool.HOLY, () -> ParticleRegistry.DARK_HOLY.get(), () -> ParticleRegistry.HOLY.get());
        // 闪电：每批最多生成 2 道随机方向的电弧，间距至少 0.36 格。
        registerBladePattern(NameTool.LIGHTNING, new BladePattern(BladeMode.SINGLE,
                () -> ParticleRegistry.RANDOM_LIGHTNING_ARC.get(), null, 2, 0.36));
        // 毒：先喷出毒雾，下一次生成普通毒粒子。
        registerAlternatingBlade(NameTool.POISON, () -> ParticleRegistry.POISON_SPEW.get(),
                () -> (SimpleParticleType) ParticleRegistry.POISON.get());
        // 灵魂：灵魂色暗纹与快速消散的灵魂逐次交替。
        registerAlternatingBlade(NameTool.SOUL, () -> ParticleRegistry.DARK_SOUL.get(), () -> ParticleRegistry.FAST_SOUL.get());
        // 暗：刃尖只生成普通暗粒子。
        registerBladeParticle(NameTool.DARK, () -> (SimpleParticleType) ParticleRegistry.DARK.get());
        // 樱花：每批最多采样 2 次，间距至少 0.65 格，首次之后随机留出空隙。
        registerBladePattern(NameTool.SAKURA, new BladePattern(BladeMode.SPARSE,
                () -> ParticleRegistry.SAKURA_PETALS.get(), null, 2, 0.65));
    }

    /** 注册单粒子刀光，每批最多采样 6 次，相邻采样点至少间隔 0.14 格。 */
    public static void registerBladeParticle(String gem, Supplier<? extends ParticleOptions> particle) {
        registerBladePattern(gem, new BladePattern(BladeMode.SINGLE, particle, null, 6, 0.14));
    }

    /** 注册双层刀光，tip 位于刃尖，inner 略靠近握柄，每批最多生成 3 对。 */
    public static void registerPairedBlade(String gem, Supplier<? extends ParticleOptions> tip,
                                           Supplier<? extends ParticleOptions> inner) {
        registerBladePattern(gem, new BladePattern(BladeMode.PAIRED, tip, inner, 3, 0.28));
    }

    /** 注册交替刀光，每次只生成一种粒子，从 first 开始轮换。 */
    public static void registerAlternatingBlade(String gem, Supplier<? extends ParticleOptions> first,
                                                Supplier<? extends ParticleOptions> second) {
        registerBladePattern(gem, new BladePattern(BladeMode.ALTERNATING, first, second, 6, 0.14));
    }

    /** 按属性 ID 注册或替换刀光样式，可自定义采样数量和间距。 */
    public static void registerBladePattern(String gem, BladePattern pattern) {
        if (gem == null || gem.isBlank()) throw new IllegalArgumentException("Gem ID must not be blank");
        BLADE_PARTICLES.put(gem, pattern);
    }

    public static BladePattern getBladePattern(String gem) {
        return gem == null ? null : BLADE_PARTICLES.get(gem);
    }

    public static ParticleOptions getBladeParticle(String gem) {
        var pattern = getBladePattern(gem);
        return pattern == null ? null : pattern.particleAt(0);
    }

    private GemVisualRegistry() {}

    /** 仅注册扩展属性的 ARGB 颜色，不覆盖已有颜色。 */
    public static void register(String gem, int argb) {
        register(gem, argb, null);
    }

    /**
     * 注册扩展属性的描边颜色和投射物拖尾粒子。
     */
    public static void register(String gem, int argb, ParticleOptions trailParticle) {
        if (gem == null || gem.isBlank()) throw new IllegalArgumentException("Gem ID must not be blank");
        if (argb == 0) throw new IllegalArgumentException("ARGB 0 is reserved for no outline");
        if (getColor(gem) == 0) EXTRA_COLORS.putIfAbsent(gem, argb);
        if (trailParticle != null && Integer.valueOf(argb).equals(EXTRA_COLORS.get(gem))) {
            TRAILS.putIfAbsent(gem, () -> trailParticle);
        }
    }

    public static int getColor(String gem) {
        if (gem == null) return 0;
        Integer color = COLORS.get(gem);
        return color != null ? color : EXTRA_COLORS.getOrDefault(gem, 0);
    }

    /** @deprecated 请使用 {@link #getColor(String)} 获取质变颜色。 */
    @Deprecated
    public static int getRenderColor(String gem, long millis) {
        return getColor(gem);
    }

    public static ParticleOptions getTrailParticle(String gem, ParticleOptions fallback) {
        var trail = gem == null ? null : TRAILS.get(gem);
        return trail == null ? fallback : trail.get();
    }
}
