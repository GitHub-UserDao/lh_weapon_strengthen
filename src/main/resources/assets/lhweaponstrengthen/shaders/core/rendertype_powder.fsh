#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

in vec4 vertexColor;
in vec2 texCoord0;
in vec2 itemPosition;
flat in float powderRadius;

out vec4 fragColor;

void main() {
    float mask = texture(Sampler0, texCoord0).a;
    if (mask < 0.1) {
        discard;
    }

    float alongEdge = dot(itemPosition, vec2(0.68, 0.62));
    ivec2 size = textureSize(Sampler1, 0);
    int row = size.y - 1 - int(powderRadius * float(size.y));
    ivec2 pixel = ivec2(int(fract(alongEdge) * float(size.x)), row);
    vec4 stroke = texelFetch(Sampler1, pixel, 0);
    float fade = smoothstep(0.0, 0.22, powderRadius) * (1.0 - smoothstep(0.42, 1.0, powderRadius));
    fragColor = vec4(vertexColor.rgb * mix(0.52, 1.24, stroke.r),
                     fade * mix(0.18, 0.88, stroke.r) * stroke.a * vertexColor.a * mask);
}
