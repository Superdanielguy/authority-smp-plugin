// a shockwave ring: param = its thickness in thousandths of the radius; col.a = strength
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    vec2 p = uv * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) return vec4(0.0);
    float ang = atan(p.y, p.x);
    float th = max(param * 0.001, 0.015);
    float n = pnoise(ang, t * 0.05, 8.0, 0.0);
    float d = abs(r - (0.93 - th) - (n - 0.5) * th * 1.2);
    float ring = exp(-d * d / (th * th) * 2.2);
    float wake = smoothstep(0.93, 0.25, r) * smoothstep(0.0, 0.8, r) * 0.18 * (0.5 + n);
    float sparks = pow(pnoise(ang, r * 4.0 - t * 0.3, 40.0, 5.0), 7.0) * ring * 6.0;
    vec3 c = col.rgb * (ring * 1.1 + wake) + hotOf(col.rgb, 0.75) * (pow(ring, 4.0) * 0.9 + sparks);
    return addOut(c, col.a * smoothstep(1.0, 0.96, r));
}
