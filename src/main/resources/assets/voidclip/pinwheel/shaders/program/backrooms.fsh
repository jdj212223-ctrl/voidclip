// The backrooms through a cheap camcorder: lens warp that grows the longer you stay, colour bleed,
// fluorescent bloom, per-level grading, vignette and grain.
uniform sampler2D DiffuseSampler0;
uniform sampler2D BloomSampler;

uniform float Time;
uniform float Warp;
uniform float Grain;
uniform float Chroma;
uniform float Vhs;
uniform float Bloom;
uniform float Saturation;
uniform float Contrast;
uniform float Vignette;
uniform vec3 Tint;

in vec2 texCoord;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

void main() {
    vec2 c = texCoord - 0.5;
    float r2 = dot(c, c);

    // Barrel warp, zoomed so the corners stay on screen.
    float k = Warp * 8.0;
    vec2 uv = 0.5 + c * (1.0 + k * r2) / (1.0 + k * 0.5);
    // The old "wrongness": the wallpaper pattern breathing.
    uv.x += sin(uv.y * 21.0 + Time * 0.9) * Warp * 0.35;
    uv.y += cos(uv.x * 15.0 + Time * 0.7) * Warp * 0.2;

    // Tape tracking: a slow band that rolls up the screen and drags the lines inside it sideways.
    float band = smoothstep(0.06, 0.0, abs(fract(uv.y * 0.5 - Time * 0.031) - 0.5) - 0.44);
    float line = floor(uv.y * 270.0);
    uv.x += (hash(vec2(line, floor(Time * 15.0))) - 0.5) * Vhs * (0.0006 + band * 0.004);
    uv = clamp(uv, vec2(0.0005), vec2(0.9995));

    // Chromatic offset: mostly horizontal like a VHS chroma delay, plus a little radial lens fringe.
    vec2 off = vec2(Chroma * (1.0 + band * 2.0 * Vhs), 0.0) + c * Chroma * 2.0;
    vec3 col;
    col.r = texture(DiffuseSampler0, uv + off).r;
    col.g = texture(DiffuseSampler0, uv).g;
    col.b = texture(DiffuseSampler0, uv - off).b;

    // Fluorescent bloom, screen-blended so it washes out rather than clips.
    vec3 glow = texture(BloomSampler, uv).rgb * Bloom;
    col = 1.0 - (1.0 - col) * (1.0 - glow);

    // Grade.
    float lum = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(lum), col, Saturation) * Tint;
    col = (col - 0.5) * Contrast + 0.5;

    col *= 1.0 - Vignette * smoothstep(0.1, 0.55, r2);

    // Grain, stronger in the dark like a real sensor.
    float n = hash(gl_FragCoord.xy + fract(Time * 7.31) * 97.0) - 0.5;
    col += n * Grain * (1.4 - lum);

    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
