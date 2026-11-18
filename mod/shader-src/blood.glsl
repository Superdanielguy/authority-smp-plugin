// a pool / splatter of blood (normal blending): param = seed; col.a = how wet it still is
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    vec2 p = uv * 2.0 - 1.0;
    float r = length(p);
    float a = atan(p.y, p.x);
    float edge = 0.5 + 0.28 * pnoise(a, param * 0.37, 6.0, param);
    float m = smoothstep(edge, edge - 0.04, r);
    for (int i = 0; i < 8; i++) {
        float fi = float(i);
        vec2 c = vec2(h21(vec2(fi, param)), h21(vec2(fi + 7.0, param))) * 1.7 - 0.85;
        float s = 0.035 + 0.075 * h21(vec2(fi, param + 3.0));
        m = max(m, smoothstep(s, s * 0.55, length(p - c)));
    }
    float shade = fbm(p * 3.5 + param);
    vec3 c = col.rgb * (0.16 + 0.34 * shade);
    c += vec3(1.0, 0.55, 0.5) * pow(max(0.0, 1.0 - length(p - vec2(-0.18, 0.22)) * 2.6), 3.0) * 0.3 * m;
    return vec4(c, m * col.a * smoothstep(1.0, 0.9, r));
}
