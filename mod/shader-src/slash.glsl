// a blade of light: uv.x runs along the cut, uv.y across it (1 = the leading edge)
// param = how far it has burned away (thousandths); col.a = strength
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    float prog = param * 0.001;
    float x = uv.x, y = uv.y;
    float w = pow(max(sin(3.14159 * x), 0.0), 0.7);
    float yy = (y - 0.5) / max(0.5 * w, 1e-3);
    float shape = smoothstep(1.0, 0.55, abs(yy)) * step(0.001, w);
    float edge = exp(-pow((y - 0.5 - 0.4 * w) / (0.05 * w + 0.008), 2.0)) * step(0.001, w);
    float n = fbm(vec2(x * 7.0 - t * 0.25, y * 2.5));
    float streak = pow(vnoise(vec2(x * 30.0, y * 3.0 - t * 0.5)), 4.0);
    float burn = smoothstep(prog - 0.15, prog + 0.15, n * 0.85 + 0.15 + (1.0 - y) * 0.1);
    float lead = mix(0.12, 1.0, smoothstep(-1.0, 1.0, yy));
    vec3 c = col.rgb * shape * lead * (0.3 + 0.7 * n + streak * 0.7) + hotOf(col.rgb, 0.9) * edge * 1.6
           + hotOf(col.rgb, 0.5) * shape * pow(1.0 - abs(yy), 6.0) * 0.6;
    return addOut(c, col.a * burn);
}
