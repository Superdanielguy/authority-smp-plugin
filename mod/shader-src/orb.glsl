// a real sphere of liquid blood (drawn as a sphere mesh: uv = longitude, latitude): a dark body cracked with
// glowing veins that slowly turn, lit up at the edge like VowMOD's orbs. param = seed; col.a = how lit it is
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    float lon = uv.x * 6.2831853, lat = (uv.y - 0.5) * 3.14159265;
    vec3 n = vec3(cos(lat) * cos(lon), sin(lat), cos(lat) * sin(lon));
    float facing = clamp(dot(n, normalize(-viewPos)), 0.0, 1.0);
    float rim = 1.0 - facing;
    float a = t * 0.05;
    vec3 q = vec3(n.x * cos(a) - n.z * sin(a), n.y, n.x * sin(a) + n.z * cos(a)) + vec3(param * 0.37);
    vec2 w = worley(q * 3.2 + vec3(0.0, t * 0.02, 0.0));
    float crack = 1.0 - smoothstep(0.0, 0.08, w.y - w.x);
    vec2 w2 = worley(q * 6.5 + vec3(t * 0.015, 0.0, 2.0));
    float crack2 = (1.0 - smoothstep(0.0, 0.06, w2.y - w2.x)) * 0.5;
    float cracks = clamp(crack + crack2, 0.0, 1.0);
    float ch = fbm3(q * 2.2 + vec3(0.0, t * 0.03, 0.0));
    vec3 core = col.rgb * 0.05, body = col.rgb * 0.28, seam = hotOf(col.rgb, 0.35);
    vec3 c = mix(core, body, smoothstep(0.3, 0.85, ch));
    float pulse = 0.6 + 0.4 * sin(t * 0.25 + ch * 6.28);
    c += seam * cracks * (0.5 + 0.6 * pulse) * (0.6 + 0.4 * col.a);
    c += hotOf(col.rgb, 0.8) * pow(cracks, 3.0) * 0.5 * col.a;
    c += hotOf(col.rgb, 0.25) * pow(rim, 2.2) * 1.3;
    return vec4(c, 1.0);
}
