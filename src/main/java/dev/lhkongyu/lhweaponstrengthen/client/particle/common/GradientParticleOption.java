package dev.lhkongyu.lhweaponstrengthen.client.particle.common;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

import java.util.Locale;

public record GradientParticleOption(ParticleType<GradientParticleOption> type, float red, float green,
                                     float blue, float size, int endColor) implements ParticleOptions {
    private static final int SOLID_COLOR = -1;
    private static final String GRADIENT_ARGUMENT = " gradient";

    public static Codec<GradientParticleOption> codec(ParticleType<GradientParticleOption> type) {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.fieldOf("red").forGetter(GradientParticleOption::red),
                Codec.FLOAT.fieldOf("green").forGetter(GradientParticleOption::green),
                Codec.FLOAT.fieldOf("blue").forGetter(GradientParticleOption::blue),
                Codec.FLOAT.fieldOf("size").forGetter(GradientParticleOption::size),
                Codec.INT.optionalFieldOf("end_color", SOLID_COLOR).forGetter(GradientParticleOption::endColor)
        ).apply(instance, (red, green, blue, size, endColor) -> new GradientParticleOption(type, red, green, blue, size, endColor)));
    }

    public static final Deserializer<GradientParticleOption> DESERIALIZER = new Deserializer<>() {
        @Override
        public GradientParticleOption fromCommand(ParticleType<GradientParticleOption> type, StringReader reader)
                throws CommandSyntaxException {
            reader.expect(' ');
            float red = reader.readFloat();
            reader.expect(' ');
            float green = reader.readFloat();
            reader.expect(' ');
            float blue = reader.readFloat();
            reader.expect(' ');
            float size = reader.readFloat();
            if (!reader.getRemaining().startsWith(GRADIENT_ARGUMENT + " ")) {
                return new GradientParticleOption(type, red, green, blue, size, SOLID_COLOR);
            }

            reader.setCursor(reader.getCursor() + GRADIENT_ARGUMENT.length());
            int endRed = readColorChannel(reader);
            int endGreen = readColorChannel(reader);
            int endBlue = readColorChannel(reader);
            return new GradientParticleOption(type, red, green, blue, size, FastColor.ARGB32.color(0, endRed, endGreen, endBlue));
        }

        @Override
        public GradientParticleOption fromNetwork(ParticleType<GradientParticleOption> type, FriendlyByteBuf buffer) {
            float red = buffer.readFloat();
            float green = buffer.readFloat();
            float blue = buffer.readFloat();
            float size = buffer.readFloat();
            // 粒子参数位于原版粒子数据包的末尾。
            int endColor = buffer.isReadable() ? buffer.readInt() : SOLID_COLOR;
            return new GradientParticleOption(type, red, green, blue, size, endColor);
        }
    };

    public GradientParticleOption {
        red = Mth.clamp(red, 0.0F, 1.0F);
        green = Mth.clamp(green, 0.0F, 1.0F);
        blue = Mth.clamp(blue, 0.0F, 1.0F);
        size = Math.max(0.01F, size);
        endColor = endColor == SOLID_COLOR ? SOLID_COLOR : endColor & 0xFFFFFF;
    }

    private static int readColorChannel(StringReader reader) throws CommandSyntaxException {
        reader.expect(' ');
        return Math.round(Mth.clamp(reader.readFloat(), 0.0F, 1.0F) * 255.0F);
    }

    public boolean hasGradient() {
        return endColor != SOLID_COLOR;
    }

    public float endRed() {
        return FastColor.ARGB32.red(endColor) / 255.0F;
    }

    public float endGreen() {
        return FastColor.ARGB32.green(endColor) / 255.0F;
    }

    public float endBlue() {
        return FastColor.ARGB32.blue(endColor) / 255.0F;
    }

    @Override
    public ParticleType<?> getType() {
        return type;
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buffer) {
        buffer.writeFloat(red);
        buffer.writeFloat(green);
        buffer.writeFloat(blue);
        buffer.writeFloat(size);
        if (hasGradient()) {
            buffer.writeInt(endColor);
        }
    }

    @Override
    public String writeToString() {
        String text = String.format(Locale.ROOT, "%s %.4f %.4f %.4f %.4f",
                BuiltInRegistries.PARTICLE_TYPE.getKey(getType()), red, green, blue, size);
        return hasGradient() ? text + String.format(Locale.ROOT, "%s %.4f %.4f %.4f",
                GRADIENT_ARGUMENT, endRed(), endGreen(), endBlue()) : text;
    }
}
