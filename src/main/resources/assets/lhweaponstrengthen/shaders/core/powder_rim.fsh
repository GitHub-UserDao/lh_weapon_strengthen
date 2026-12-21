#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;
uniform ivec4 Crop;
uniform int SearchRadius;
uniform float Reach;
uniform float SurfaceTint;
uniform vec4 Tint;
out vec4 fragColor;

vec2 strokeTexel(ivec2 pixel) {
    vec4 texel = texelFetch(Sampler3, pixel, 0);
    // Interpolate with premultiplied brightness so transparent texels cannot darken the seam.
    return vec2(texel.r, 1.0) * texel.a;
}

vec2 sampleStroke(vec2 uv, ivec2 size) {
    ivec2 low = ivec2(floor(uv));
    ivec2 high = ivec2((low.x + 1) % size.x, min(low.y + 1, size.y - 1));
    vec2 weight = smoothstep(vec2(0.20), vec2(0.80), fract(uv));
    vec2 rowLow = mix(strokeTexel(low), strokeTexel(ivec2(high.x, low.y)), weight.x);
    vec2 rowHigh = mix(strokeTexel(ivec2(low.x, high.y)), strokeTexel(high), weight.x);
    return mix(rowLow, rowHigh, weight.y);
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy) - Crop.xy;
    vec4 mask = texelFetch(Sampler0, pixel, 0);
    if (mask.a > 0.5) {
        if (SurfaceTint <= 0.0) discard;
        // The pack may jitter depth on sloping faces while our post-composite tint stays still.
        gl_FragDepth = max(0.0, texelFetch(Sampler2, pixel, 0).r - mask.b / 512.0 - 0.000002);
        fragColor = vec4(Tint.rgb * mix(0.46, 1.0, mask.r), Tint.a * mask.g * SurfaceTint);
        return;
    }
    if (SearchRadius == 0) discard;

    int best = SearchRadius * SearchRadius + 1;
    ivec2 seed = pixel;
    // The horizontal pass gives the nearest solid pixel on each row. Walk outwards until
    // the vertical distance alone is already farther than the best candidate.
    for (int row = 0; row <= SearchRadius && row * row < best; ++row) {
        for (int direction = 0; direction < 2; ++direction) {
            if (row == 0 && direction == 1) continue;
            int y = pixel.y + (direction == 0 ? row : -row);
            if (y < 0 || y >= Crop.w) continue;
            vec4 value = texelFetch(Sampler1, ivec2(pixel.x, y), 0);
            if (value.a < 0.5) continue;
            int dx = int(round(value.r * 255.0)) - 128;
            int distanceSquared = dx * dx + row * row;
            if (distanceSquared < best) {
                best = distanceSquared;
                seed = ivec2(pixel.x + dx, y);
            }
        }
    }
    if (best > SearchRadius * SearchRadius) discard;

    float normalized = (sqrt(float(best)) - 0.5) / Reach;
    if (normalized >= 1.0) discard;

    ivec2 size = textureSize(Sampler3, 0);
    // The closest seed can stay fixed around a convex corner or jump across a recess.
    // Use the fragment position for the texture column so both sides share one mapping.
    float along = dot(vec2(pixel), vec2(1.39, 1.03)) / max(1.0, Reach * 0.13);
    float column = mod(along, float(size.x));
    float row = clamp(float(size.y) - 0.5 - normalized * float(size.y), 0.0, float(size.y - 1));
    vec2 stroke = sampleStroke(vec2(column, row), size);
    float brightness = stroke.x / max(stroke.y, 0.001);
    float fade = smoothstep(0.0, 0.22, normalized) * (1.0 - smoothstep(0.42, 1.0, normalized));
    float alpha = fade * mix(0.18, 0.88, brightness) * stroke.y * Tint.a;
    if (alpha < 0.025) discard;

    gl_FragDepth = max(0.0, texelFetch(Sampler2, seed, 0).r - 0.000002);
    fragColor = vec4(Tint.rgb * mix(0.52, 1.24, brightness), alpha);
}
