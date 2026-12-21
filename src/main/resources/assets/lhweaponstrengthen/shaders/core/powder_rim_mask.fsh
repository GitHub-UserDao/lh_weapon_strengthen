#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform ivec4 Crop;
uniform int UseSceneDepth;
uniform float DepthSlopeLimit;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    // Measure the face before any discard. Neighbouring screen pixels can belong to
    // unrelated faces, so compute this on the model instead of differentiating the mask.
    float bias = min(1.25 * fwidth(gl_FragCoord.z), DepthSlopeLimit);
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    if (any(greaterThanEqual(pixel, Crop.zw))) discard;
    vec4 texel = texture(Sampler0, texCoord);
    if (texel.a < 0.1) discard;
    if (UseSceneDepth != 0 && gl_FragCoord.z > texelFetch(Sampler1, pixel + Crop.xy, 0).r + 0.000002) discard;
    // Pack the jitter tolerance into the spare blue channel of the RGBA8 mask.
    float brightness = dot(texel.rgb, vec3(0.2126, 0.7152, 0.0722));
    fragColor = vec4(brightness, texel.a, bias * 512.0, 1.0);
}
