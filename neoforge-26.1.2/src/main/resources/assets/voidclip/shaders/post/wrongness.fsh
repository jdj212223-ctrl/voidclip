#version 330

#moj_import <minecraft:globals.glsl>

// Barely-there warping. You'd swear the wallpaper pattern moved.
uniform sampler2D InSampler;

in vec2 texCoord;

layout(std140) uniform WrongnessConfig {
    float Amount;
};

out vec4 fragColor;

void main() {
    float t = GameTime * 6.2831853 * 40.0;
    vec2 uv = texCoord;
    uv.x += sin(uv.y * 21.0 + t) * Amount;
    uv.y += cos(uv.x * 15.0 + t) * Amount * 0.6;
    vec3 c = texture(InSampler, uv).rgb;
    // Faint ghost of the image, offset, as if your eyes aren't quite aligned.
    vec3 g = texture(InSampler, uv + vec2(Amount * 3.0, 0.0)).rgb;
    fragColor = vec4(mix(c, g, clamp(Amount * 60.0, 0.0, 0.25)), 1.0);
}
