#!/usr/bin/env bash
# Packs the CastSMP textures into a Fabric mod (no code: Fabric loads a mod's assets like a resource pack).
# usage: castsmp-mod/build.sh <build number> <source version>   ->   castsmp-mod/build/CastSMPMod-1.0.<n>.jar
set -euo pipefail
cd "$(dirname "$0")"
n="$1"; src="$2"
rm -rf build && mkdir -p build/jar
cp -r src/. build/jar/
sed "s/\${version}/1.0.$n/" fabric.mod.json > build/jar/fabric.mod.json
echo "$src" > build/jar/castsmp_src.txt
(cd build/jar && zip -qr -X "../CastSMPMod-1.0.$n.jar" .)
echo "built build/CastSMPMod-1.0.$n.jar"
