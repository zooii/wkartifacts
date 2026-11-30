#version 150

uniform sampler2D DiffuseSampler;
uniform float Time;
uniform float Intensity;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 tex = texture(DiffuseSampler, texCoord);
    float gray = dot(tex.rgb, vec3(0.299, 0.587, 0.114));
    vec3 grayColor = vec3(gray);
    float scanline = sin(texCoord.y * 400.0 + Time * 20.0) * 0.08;
    float noise = fract(sin(dot(texCoord, vec2(12.9898, 78.233) + Time)) * 43758.5453) * 0.05;
    grayColor += vec3(scanline);
    grayColor -= vec3(noise);
    vec3 color = mix(tex.rgb, grayColor, clamp(Intensity, 0.0, 1.0));
    fragColor = vec4(color, tex.a);
}