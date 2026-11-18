// light: a soft glow (param 0), a starburst flare (param 1) or a halo ring (param 2)
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    vec2 p = uv * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) return vec4(0.0);
    float g = exp(-r * r * 7.0) * 0.8 + exp(-r * 16.0) * 0.9;
    float a = atan(p.y, p.x);
    if (param > 0.5 && param < 1.5) {
        float rays = pow(abs(cos(a * 2.0)), 60.0) * exp(-r * 2.6) + pow(abs(cos(a * 2.0 + 0.785)), 90.0) * exp(-r * 4.5) * 0.6;
        float n = pnoise(a, t * 0.02, 30.0, 4.0);
        rays += pow(n, 5.0) * exp(-r * 3.5) * 0.8;
        g += rays;
    }
    if (param > 1.5) g = exp(-pow((r - 0.75) / 0.08, 2.0)) * 0.9 + exp(-r * r * 9.0) * 0.25;
    g *= smoothstep(1.0, 0.75, r);
    vec3 c = mix(col.rgb, vec3(1.0), clamp(exp(-r * 9.0) * 1.2, 0.0, 1.0));
    return vec4(c, clamp(g, 0.0, 1.0) * col.a);
}
