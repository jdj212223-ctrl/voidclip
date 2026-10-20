// Bright pass: only the fluorescent panels (and anything else near white) feed the bloom.
uniform sampler2D DiffuseSampler0;
uniform float Threshold;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec3 c = texture(DiffuseSampler0, texCoord).rgb;
    float l = max(c.r, max(c.g, c.b));
    float knee = smoothstep(Threshold, min(Threshold + 0.2, 1.0), l);
    fragColor = vec4(c * knee, 1.0);
}
