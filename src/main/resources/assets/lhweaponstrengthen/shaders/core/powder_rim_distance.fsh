#version 150

uniform sampler2D Sampler0;
uniform ivec2 RegionSize;
uniform int SearchRadius;
out vec4 fragColor;

bool covered(ivec2 pixel) {
    return pixel.x >= 0 && pixel.x < RegionSize.x && texelFetch(Sampler0, pixel, 0).a > 0.5;
}

vec4 encodeOffset(int offset) {
    // Bias the signed offset into the red byte. Alpha marks pixels with a valid offset.
    return vec4(float(offset + 128) / 255.0, 0.0, 0.0, 1.0);
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    if (covered(pixel)) {
        fragColor = encodeOffset(0);
        return;
    }
    for (int stepX = 1; stepX <= SearchRadius; ++stepX) {
        if (covered(pixel + ivec2(-stepX, 0))) {
            fragColor = encodeOffset(-stepX);
            return;
        }
        if (covered(pixel + ivec2(stepX, 0))) {
            fragColor = encodeOffset(stepX);
            return;
        }
    }
    fragColor = vec4(0.0);
}
