#!/usr/bin/env bash
# Builds build/cobblemon_minimons-<version>.jar with plain javac (no Gradle).
# Needs: JDK 25 (javac + jar on PATH, or JAVA_HOME set), unzip.
# Put every compile-time jar under ./libs (or point LIBS at other folders, ';'-free, space separated).
set -euo pipefail
cd "$(dirname "$0")"

if [ -n "${JAVA_HOME:-}" ]; then
  JH="$JAVA_HOME"; command -v cygpath >/dev/null && JH=$(cygpath -u "$JH")
  PATH="$JH/bin:$PATH"
fi
LIBS="${LIBS:-libs}"
case "$OSTYPE" in msys*|cygwin*) SEP=';' ;; *) SEP=':' ;; esac

rm -rf build && mkdir -p build/classes build/nested

# Fabric API is a jar-in-jar: pull its module jars out so javac can see them.
for f in $(find $LIBS -name 'fabric-api-[0-9]*.jar' 2>/dev/null); do
  unzip -qo "$f" 'META-INF/jars/*.jar' -d build/nested || true
done

CP=$(find $LIBS build/nested -name '*.jar' | sort -u | tr '\n' "$SEP")
[ -n "$CP" ] || { echo "No jars found. Fill ./libs (see README)."; exit 1; }

find src/main/java -name '*.java' > build/sources.txt
javac -encoding UTF-8 --release 25 -proc:none -nowarn -d build/classes -cp "$CP" @build/sources.txt

cp -r src/main/resources/* build/classes/
VERSION=$(grep -o '"version": *"[^"]*"' src/main/resources/fabric.mod.json | head -1 | sed 's/.*"\([^"]*\)"$/\1/')
OUT="build/cobblemon_minimons-$VERSION.jar"
jar cf "$OUT" -C build/classes .
echo "Built $OUT"
