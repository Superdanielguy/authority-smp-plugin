// an energy beam: uv.x runs along it, uv.y across; a white-hot core, flowing blood light, twisting strands
// param = its length in tenths of a block (so the flow keeps its scale); col.a = strength
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    float len = max(param * 0.1, 0.3);
    float y = uv.y * 2.0 - 1.0, ay = abs(y);
    float x = uv.x * len;
    float flow = fbm(vec2(x * 1.4 - t * 0.55, y * 1.8));
    float flow2 = fbm(vec2(x * 3.2 - t * 1.1, y * 3.5 + 3.0));
    float core = exp(-ay * ay * 55.0);
    float body = exp(-ay * ay * 5.0) * (0.45 + 0.7 * flow);
    float edge = smoothstep(0.95, 0.35, ay + (flow2 - 0.5) * 0.4) * 0.45;
    float s1 = exp(-pow(y - 0.5 * sin(x * 2.6 - t * 0.8), 2.0) * 90.0);
    float s2 = exp(-pow(y - 0.5 * sin(x * 2.6 - t * 0.8 + 3.14159), 2.0) * 90.0);
    float crack = pow(vnoise(vec2(x * 9.0 - t * 2.0, y * 6.0)), 10.0) * 3.0 * smoothstep(0.9, 0.2, ay);
    vec3 c = col.rgb * body + col.rgb * 0.8 * edge + hotOf(col.rgb, 0.85) * core * 1.5
           + hotOf(col.rgb, 0.45) * (s1 + s2) * 0.7 + hotOf(col.rgb, 0.7) * crack;
    float ends = smoothstep(0.0, min(0.6 / len, 0.3), uv.x) * smoothstep(1.0, 1.0 - min(0.4 / len, 0.2), uv.x);
    return addOut(c, col.a * ends);
}
