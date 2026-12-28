#!/usr/bin/env bash
# Builds versioned release artifacts into ./dist for semantic-release.
# Usage: ./scripts/build-release.sh <semver-version>
# Requires: sbt, zip, and (once docs/report/{pps, spe}/0*.md exists) pandoc + texlive-latex-recommended.
set -euo pipefail

VERSION="$1"
mkdir -p dist

# 1. Build versioned JVM executable Fat JAR
RELEASE_VERSION="$VERSION" sbt jvmApp/assembly
cp modules/jvm-app/target/scala-*/mini-balatro-"${VERSION}".jar "dist/mini-balatro-${VERSION}.jar"

# 2. Build & zip Scala.js optimized output together with web/index.html
RELEASE_VERSION="$VERSION" sbt jsApp/fullLinkJS
JS_OPT_DIR=$(find modules/js-app/target -type d -name "mini-balatro-js-opt" | head -n 1)
if [ -z "$JS_OPT_DIR" ]; then
  echo "Error: Scala.js fullLinkJS output directory not found" >&2
  exit 1
fi
JS_STAGE_DIR="dist/js-bundle"
rm -rf "$JS_STAGE_DIR"
mkdir -p "$JS_STAGE_DIR"
cp -R "$JS_OPT_DIR"/. "$JS_STAGE_DIR"/
cp web/index.html "$JS_STAGE_DIR"/
(cd "$JS_STAGE_DIR" && zip -r "${OLDPWD}/dist/mini-balatro-js-${VERSION}.zip" .)
rm -rf "$JS_STAGE_DIR"

# 3. Compile PPS and SPE Markdown report chapters to PDF once docs/report/{pps, spe}/0*.md exists
build_report() {
  local course="$1"
  local title="$2"
  local dir="docs/report/${course}"
  if compgen -G "${dir}/0*.md" > /dev/null; then
    pandoc "${dir}"/0*.md \
      --resource-path="${dir}" \
      --metadata title="${title} (v${VERSION})" \
      -o "dist/mini-balatro-report-${course}-${VERSION}.pdf"
  fi
}

build_report "pps" "Mini-Balatro — PPS Report"
build_report "spe" "Mini-Balatro — SPE Report"