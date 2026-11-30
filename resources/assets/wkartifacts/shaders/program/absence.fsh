#version 150

uniform sampler2D DiffuseSampler;
uniform float Time;
uniform float Intensity;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    float strength = clamp(Intensity, 0.0, 1.0);
    vec2 direction = texCoord - vec2(0.5);
    float dist = length(direction);
    vec2 offset = direction * 0.008 * strength;
    vec3 original;
    original.r = texture(DiffuseSampler, texCoord + offset).r;
    original.g = texture(DiffuseSampler, texCoord).g;
    original.b = texture(DiffuseSampler, texCoord - offset).b;
    vec3 inverted = vec3(1.0) - original;
    float gray = dot(inverted, vec3(0.299, 0.587, 0.114));
    float saturation = 1.0 + 2.5 * strength;
    vec3 vivid = vec3(gray) + (inverted - vec3(gray)) * saturation;
    float flash = pow(strength, 5.0) * 0.18;
    vivid = mix(vivid, vec3(0.85, 0.82, 1.0), flash);
    vec3 color = mix(original, vivid, strength);
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}