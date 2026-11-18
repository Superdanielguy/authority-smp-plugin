// a wall of rising light (the side of a cylinder): uv.x around, uv.y up; param = seed; col.a = strength
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    float n = fbm(vec2(uv.x * 7.0 + param, uv.y * 1.6 - t * 0.07));
    float n2 = fbm(vec2(uv.x * 15.0 + 5.0 + param, uv.y * 3.5 - t * 0.14));
    float fl = smoothstep(0.32, 0.78, n * 0.75 + n2 * 0.5 - uv.y * 0.55);
    float base = smoothstep(0.0, 0.08, uv.y) * (0.6 + 0.4 * smoothstep(0.25, 0.0, uv.y));
    float top = pow(1.0 - uv.y, 1.3);
    float rim = exp(-uv.y * 18.0) * 0.8;
    vec3 c = col.rgb * (fl * top + rim) * base + hotOf(col.rgb, 0.6) * pow(fl, 4.0) * top * 0.9;
    return addOut(c, col.a);
}
