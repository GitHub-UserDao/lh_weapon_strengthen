#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler4;
uniform ivec4 OutlineCrop;
uniform float OutlinePhase;
uniform float OutlineStrength;
uniform float SurfaceTint;

in vec4 vertexColor;
in vec2 texCoord0;
in vec2 itemPosition;

out vec4 fragColor;

float band(float position, float width) {
    float distanceToCenter = abs(fract(position + 0.5) - 0.5);
    return 1.0 - smoothstep(width * 0.32, width, distanceToCenter);
}

void main() {
    vec4 mask = texture(Sampler0, texCoord0);
    if (mask.a < 0.1) {
        discard;
    }

    if (SurfaceTint >= 0.0) {
        float brightness = dot(mask.rgb, vec3(0.2126, 0.7152, 0.0722));
        fragColor = vec4(vertexColor.rgb * mix(0.46, 1.0, brightness), vertexColor.a * mask.a * SurfaceTint);
        return;
    }

    if (OutlineCrop.z > 0) {
        ivec2 pixel = ivec2(gl_FragCoord.xy) - OutlineCrop.xy;
        if (all(greaterThanEqual(pixel, ivec2(0))) && all(lessThan(pixel, OutlineCrop.zw))
                && texelFetch(Sampler4, pixel, 0).a > 0.5) discard;
    }

    float path = dot(itemPosition, vec2(0.58, 0.42)) * 0.82 - OutlinePhase;
    float sheen = max(band(path, 0.14), band(path + 0.43, 0.07) * 0.36) * OutlineStrength;
    vec3 base = vertexColor.rgb * 0.76;
    vec3 peak = mix(vertexColor.rgb, vec3(1.0), 0.56);
    fragColor = vec4(mix(base, peak, sheen), vertexColor.a * mask.a * mix(0.86, 1.0, sheen));
}
