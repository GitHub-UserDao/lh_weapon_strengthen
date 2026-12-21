#version 150

uniform sampler2D Sampler0;
uniform float WipeProgress;
uniform float SweepProgress;

in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 mask = texture(Sampler0, texCoord0);
    vec2 pixel = floor(texCoord0 * 16.0);
    float remaining = clamp(pixel.y + 1.0 - WipeProgress * 16.0, 0.0, 1.0);
    float alpha = mask.a * vertexColor.a * remaining;
    if (alpha <= 0.0) {
        discard;
    }

    float luminance = dot(mask.rgb, vec3(0.2126, 0.7152, 0.0722));
    vec3 tint = mix(vertexColor.rgb, vec3(1.0), 0.18);
    vec3 border = tint * mix(0.82, 1.0, luminance);

    vec2 center = (pixel + vec2(0.5)) / 16.0;
    float position = dot(center, vec2(0.65, 1.0));
    float sweep = mix(-0.18, 1.83, SweepProgress);
    float highlight = 1.0 - smoothstep(0.025, 0.16, abs(position - sweep));
    fragColor = vec4(mix(border, vec3(1.0), highlight * 0.65), alpha);
}
