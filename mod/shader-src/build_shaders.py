"""Builds the mod's effect shaders (assets/authoritysmp/shaders/core) from the bodies in this folder.
Each effect is one function  vec4 fx(vec2 uv, vec4 col, float param, float t)  plus the shared lib.glsl.
Run:  python3 build_shaders.py  [--webgl out.html]  (the WebGL page is only for previewing them in a browser)"""
import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'authoritysmp', 'shaders', 'core')
KINDS = ['orb', 'glow', 'beam', 'ring', 'sigil', 'slash', 'aura', 'blood']
# light: drawn premultiplied, so it adds its colour but also dims what's behind it a little (OCCLUDE), which keeps
# red looking red over bright grass and sky instead of washing out to orange / white
LIGHT = {'glow', 'beam', 'ring', 'sigil', 'slash', 'aura'}
OCCLUDE = '0.75'
lib = open(os.path.join(HERE, 'lib.glsl')).read()

VSH = """#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 uv;
out vec4 col;
out float param;
out vec3 viewPos;
out float sphericalVertexDistance;
out float cylindricalVertexDistance;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    viewPos = Position;
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    // the effect's parameter rides in the whole part of u (u = local u + 2 * param)
    float id = floor(UV0.x * 0.5);
    uv = vec2(UV0.x - id * 2.0, UV0.y);
    param = id;
    col = Color;
}
"""

FSH = """#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in vec2 uv;
in vec4 col;
in float param;
in vec3 viewPos;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

{lib}
{body}
void main() {{
    vec4 c = fx(uv, col, param, GameTime * 24000.0);
    // fades into the fog like everything else far away
    c.a *= 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    if (c.a < 0.002) discard;
    c *= ColorModulator;
{finish}
}}
"""

SOLID = {'beam', 'slash', 'ring', 'sigil'}

def finish(k):
    if k in LIGHT: return "    fragColor = vec4(c.rgb * c.a, c.a * " + ('0.92' if k in SOLID else OCCLUDE) + ");"
    return "    fragColor = c;"

def main():
    os.makedirs(OUT, exist_ok=True)
    open(os.path.join(OUT, 'fx.vsh'), 'w').write(VSH)
    for k in KINDS:
        body = open(os.path.join(HERE, k + '.glsl')).read()
        open(os.path.join(OUT, 'fx_' + k + '.fsh'), 'w').write(FSH.format(lib=lib, body=body, finish=finish(k)))
    if '--webgl' in sys.argv:
        out = sys.argv[sys.argv.index('--webgl') + 1]
        import json
        srcs = {k: "#version 300 es\nprecision highp float;\nuniform float T;\nin vec2 uv; in vec4 col; in float param;\nconst vec3 viewPos = vec3(0.0, 0.0, -5.0);\nout vec4 fragColor;\n"
                + lib + open(os.path.join(HERE, k + '.glsl')).read()
                + "\nvoid main(){ vec4 c = fx(uv, col, param, T); if (c.a < 0.002) discard;\n" + finish(k) + " }" for k in KINDS}
        open(out, 'w').write('<script>window.SRC=' + json.dumps(srcs) + '</script>')

main()
