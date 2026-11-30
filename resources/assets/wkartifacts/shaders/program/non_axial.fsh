#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float Intensity;
uniform float Time;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec2 center = vec2(0.5, 0.5);
    vec2 dir = texCoord - center;
    float dist = length(dir);
    float offset = dist * Intensity * 0.025;
    vec2 wave = vec2(sin(Time * 15.0 + texCoord.y * 20.0), cos(Time * 15.0 + texCoord.x * 20.0)) * 0.002 * Intensity;
    float r = texture(DiffuseSampler, texCoord + dir * offset + wave).r;
    float g = texture(DiffuseSampler, texCoord + wave).g;
    float b = texture(DiffuseSampler, texCoord - dir * offset + wave).b;
    float vignette = smoothstep(0.3, 0.85, dist) * Intensity * 0.6;
    vec3 color = vec3(r, g, b);
    color = mix(color, vec3(0.5, 0.0, 0.0), vignette);
    fragColor = vec4(color, 1.0);
}