// a sphere of swirling blood: dark body, glowing veins, a burning rim and a flickering corona
// param = seed; col.a = how lit it is
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    vec2 p = uv * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) return vec4(0.0);
    float R = 0.6;
    float body = smoothstep(R + 0.02, R - 0.02, r);
    float rr = clamp(r / R, 0.0, 1.0);
    float z = sqrt(max(0.0, 1.0 - rr * rr));
    float ang = atan(p.y, p.x);
    vec2 sp = p / R;
    // the surface turns: noise sampled on the sphere, drifting sideways like it's spinning
    vec2 q = vec2(sp.x / (z + 0.35) + t * 0.035 + param, sp.y / (z + 0.35) - t * 0.012);
    float n = fbm(q * 1.6 + fbm(q * 2.4 - t * 0.02) * 1.2);
    float fres = pow(1.0 - z, 2.2);
    vec3 dark = col.rgb * 0.08, mid = col.rgb * 0.55, hot = hotOf(col.rgb, 0.75);
    vec3 c = mix(dark, mid, smoothstep(0.3, 0.72, n));
    c += hot * smoothstep(0.6, 0.78, n) * 0.9 * col.a;
    c += hotOf(col.rgb, 0.3) * fres * 1.4;
    c += vec3(1.0, 0.85, 0.8) * pow(z, 8.0) * 0.6 * col.a;
    // the corona: tongues of light flickering off the edge
    float fl = pnoise(ang, r - t * 0.04, 9.0, param);
    float corona = smoothstep(1.0, R, r) * (1.0 - body);
    corona *= corona * (0.4 + 1.2 * fl);
    vec3 cc = hotOf(col.rgb, 0.2) * (0.7 + fl);
    vec3 rgb = mix(cc, c, body);
    float a = max(body, clamp(corona, 0.0, 1.0) * 0.85);
    return vec4(rgb, a * clamp(col.a * 1.5, 0.0, 1.0));
}
