package dev.lhkongyu.lhweaponstrengthen.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lhkongyu.lhweaponstrengthen.registry.CoatingPattern;
import dev.lhkongyu.lhweaponstrengthen.registry.GemVisualRegistry;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.data.ClientData;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import java.util.SplittableRandom;
import java.util.function.Consumer;

/** 只采样动作变换后的模型表面，排除描边外壳。所有坐标都已转换到视图空间。 */
public final class WeaponCoatingRenderer {
    // 附着阶段单独采样光照贴图，避免跟随武器进出阴影时忽明忽暗。
    // 两个通道都避开满亮值，保留普通裁切材质和粒子原图的逐帧明暗，不走自发光通道。
    private static final int COATING_LIGHT = LightTexture.pack(11, 11);

    private WeaponCoatingRenderer() {}

    public static boolean held(ItemDisplayContext context) {
        return context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
    }

    // 仅在正常绘制物品时调用，跳过阴影绘制和延迟描边重绘。
    public static void render(ItemStack stack, Level level, boolean left, int ignoredModelLight, MultiBufferSource buffers,
                              Consumer<VertexConsumer> model) {
        if (level == null) return;
        var rules = ClientData.getEquipmentRules();
        if (!(rules == null ? LHWeaponStrengthenConfig.COMMON.ENABLE_WEAPON_COATING_PARTICLES.get()
                : rules.weaponCoatingParticlesEnabled())) return;
        long now = level.getGameTime();
        var coating = DustInfusion.getActive(stack, now);
        if (coating == null) return;

        CoatingPattern pattern = GemVisualRegistry.getCoating(coating.type().gem());
        if (pattern == null) return;

        // 同一帧重复绘制时使用相同的采样序列，防止武器上的粒子跳动。
        long seed = coating.endTick() * 31 + stack.getItem().hashCode() + (left ? 7919 : 0);
        long time = now + (seed & 63);
        var samples = new Samples(pattern);
        int interval = pattern.interval();
        long current = time / interval;
        for (long slot = current; slot >= current - 2; slot--) {
            var random = new SplittableRandom(seed ^ (slot * 0x9E3779B97F4A7C15L));
            int age = (int) (time - slot * interval) - random.nextInt(interval / 2 + 1);
            if (pattern instanceof CoatingPattern.Petal petal
                    && age >= petal.releaseTick() + WeaponParticleRelease.WINDOW) continue;
            var layer = pattern.layerAt(slot);
            if (pattern instanceof CoatingPattern.Lightning arc) {
                samples.add(layer, age, random.nextLong());
                if (random.nextInt(arc.burstOneIn()) == 0) {
                    samples.add(layer, age - arc.burstDelay(), random.nextLong());
                }
            } else if (coating.permanent() || age <= now - (coating.endTick() - coating.durationTicks())) {
                samples.add(layer, age, random.nextLong());
            }
        }
        if (samples.count == 0) return;
        model.accept(samples);
        if (samples.faces == 0) return;
        float size = (float) Math.sqrt(samples.spanSquared);
        if (!(size > 0.0001F && size < 16)) return;
        for (int i = 0; i < samples.count; i++) {
            Sprite sprite = samples.sprites[i];
            if (sprite.slide >= 1) {
                WeaponParticleRelease.blood(stack, sprite.id, sprite.center, sprite.radius * size);
            } else if (pattern instanceof CoatingPattern.Petal petal && sprite.age >= petal.releaseTick()) {
                WeaponParticleRelease.petal(stack, sprite.id, sprite.center, petal, sprite.frame,
                        sprite.radius * size, sprite.angle, sprite.flip, size);
            } else {
                sprite.draw(buffers, size);
            }
        }
    }

    private static final class Sprite {
        final SplittableRandom random;
        final CoatingPattern.Layer layer;
        final long id;
        final int frame, age;
        final float angle, radius, flip, offsetX, offsetY;
        final Vector3f center = new Vector3f();
        float slide;

        Sprite(CoatingPattern pattern, CoatingPattern.Layer layer, int age, long seed) {
            this.layer = layer;
            this.age = age;
            id = seed;
            random = new SplittableRandom(seed);
            if (pattern instanceof CoatingPattern.Lightning arc) {
                frame = age * layer.frames().size() / layer.lifetime();
                angle = random.nextFloat() * 6.2831853F;
                radius = layer.radius() + random.nextFloat() * arc.radiusRange();
                flip = random.nextBoolean() ? 1 : -1;
                offsetX = offsetY = 0;
                return;
            }

            // 随机数的取用顺序不能随粒子年龄变化，否则粒子会跳到其他模型面上。
            float t = Math.min(1, (age + Minecraft.getInstance().getFrameTime()) / layer.lifetime());
            flip = random.nextBoolean() ? 1 : -1;
            float scale = layer.radius() * (0.8F + random.nextFloat() * 0.4F);
            if (pattern instanceof CoatingPattern.Blood blood) {
                // 预留几刻处理跳帧，离刃后的下落只由世界粒子系统负责。
                slide = age >= blood.releaseTick() ? 1 : Math.min(0.999F,
                        (age + Minecraft.getInstance().getFrameTime()) / blood.releaseTick());
                frame = age < blood.swellTicks() ? 0 : 1;
                radius = scale;
                angle = offsetX = offsetY = 0;
                return;
            }
            if (pattern instanceof CoatingPattern.Petal) {
                // 附着时只选定花瓣和初始角度，飘落运动交给独立的世界粒子。
                frame = random.nextInt(layer.frames().size());
                angle = random.nextFloat() * 6.2831853F;
                radius = scale;
                offsetX = offsetY = 0;
                return;
            }
            frame = age * layer.frames().size() / layer.lifetime();
            float phase = random.nextFloat() * 6.2831853F;
            float sway = (float) Math.sin(phase + t * 5) - (float) Math.sin(phase);
            offsetX = sway * layer.sway();
            offsetY = layer.travel() * t;
            if (pattern instanceof CoatingPattern.Frost frost && layer == frost.layer()) {
                angle = phase + t * frost.spin();
            } else if (pattern instanceof CoatingPattern.Rising rising && rising.spin() != 0) {
                angle = phase + t * rising.spin();
            } else {
                angle = sway * 0.09F;
            }
            radius = scale * Math.min(1, (1 - t) * 5);
        }

        void draw(MultiBufferSource buffers, float size) {
            center.add(offsetX * size, offsetY * size, 0);
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(layer.frames().get(frame), false));
            float c = (float) Math.cos(angle) * radius * size;
            float s = (float) Math.sin(angle) * radius * size;
            corner(out, c, s, 0, 1);
            corner(out, c, s, 1, 1);
            corner(out, c, s, 1, 0);
            corner(out, c, s, 0, 0);
        }

        void corner(VertexConsumer out, float c, float s, float u, float v) {
            float x = (2 * u - 1) * flip, y = 1 - 2 * v;
            out.vertex(center.x + c * x - s * y, center.y + s * x + c * y,
                    center.z + radius * 0.07F, 1, 1, 1, 1, u, v,
                    OverlayTexture.NO_OVERLAY, COATING_LIGHT, 0, 0, 1);
        }
    }

    // 用蓄水池采样选取模型面，保证武器旋转时粒子仍附着在同一面上。
    // Nightfall 的三角形通过重复最后一个顶点补成四边形。
    private static final class Samples implements VertexConsumer {
        final CoatingPattern pattern;
        final Sprite[] sprites = new Sprite[3];
        final Vector3f first = new Vector3f();
        final Vector3f sum = new Vector3f();
        final Vector3f lowest = new Vector3f();
        int count, vertices, faces;
        float spanSquared;

        Samples(CoatingPattern pattern) {
            this.pattern = pattern;
        }

        void add(CoatingPattern.Layer layer, int age, long seed) {
            if (age >= 0 && age < layer.lifetime() && count < sprites.length) sprites[count++] = new Sprite(pattern, layer, age, seed);
        }

        @Override public VertexConsumer vertex(double x, double y, double z) {
            float a = (float) x, b = (float) y, c = (float) z;
            if (vertices == 0) first.set(a, b, c);
            if (vertices % 4 == 0 || b < lowest.y) lowest.set(a, b, c);
            spanSquared = Math.max(spanSquared, first.distanceSquared(a, b, c));
            sum.add(a, b, c);
            return this;
        }

        @Override public void endVertex() {
            if (++vertices % 4 != 0) return;
            faces++;
            for (int i = 0; i < count; i++) {
                Sprite sprite = sprites[i];
                if (sprite.random.nextInt(faces) != 0) continue;
                sprite.center.set(sum).mul(0.25F);
                if (sprite.slide > 0 && pattern instanceof CoatingPattern.Blood blood) {
                    // 限制血滴在大面积透明贴图上的滑动距离。
                    float drop = sprite.center.y - lowest.y;
                    float distance = sprite.center.distance(lowest);
                    if (distance > 0) sprite.center.lerp(lowest, sprite.slide * Math.min(drop / distance,
                            blood.slideLimit() * (float) Math.sqrt(spanSquared) / distance));
                }
            }
            sum.zero();
        }

        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
    }
}
