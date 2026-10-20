#version 150

// Barely-there warping. You'd swear the wallpaper pattern moved.
uniform sampler2D DiffuseSampler;
uniform float Time;
uniform float Amount;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

void main() {
    float t = Time * 6.2831853;
    vec2 uv = texCoord;
    uv.x += sin(uv.y * 21.0 + t) * Amount;
    uv.y += cos(uv.x * 15.0 + t) * Amount * 0.6;
    vec3 c = texture(DiffuseSampler, uv).rgb;
    // Faint ghost of the image, offset, as if your eyes aren't quite aligned.
    vec3 g = texture(DiffuseSampler, uv + vec2(Amount * 3.0, 0.0)).rgb;
    fragColor = vec4(mix(c, g, clamp(Amount * 60.0, 0.0, 0.25)), 1.0);
}
