#!/usr/bin/env bash
# Builds versioned release artifacts into ./dist for semantic-release.
# Usage: ./scripts/build-release.sh <semver-version>
# Requires: sbt, zip, and (once docs/report/0*.md exists) pandoc + texlive-latex-recommended.
set -euo pipefail

VERSION="$1"
mkdir -p dist

# 1. Build versioned JVM executable Fat JAR
RELEASE_VERSION="$VERSION" sbt jvmApp/assembly
cp modules/jvm-app/target/scala-*/mini-balatro-"${VERSION}".jar "dist/mini-balatro-${VERSION}.jar"

# 2. Build & zip Scala.js optimized output
RELEASE_VERSION="$VERSION" sbt jsApp/fullLinkJS
JS_OPT_DIR=$(find modules/js-app/target -type d -name "mini-balatro-js-opt" | head -n 1)
if [ -z "$JS_OPT_DIR" ]; then
  echo "Error: Scala.js fullLinkJS output directory not found" >&2
  exit 1
fi
(cd "$JS_OPT_DIR" && zip -r "${OLDPWD}/dist/mini-balatro-js-${VERSION}.zip" .)

# 3. Compile Markdown report chapters to PDF once docs/report/0*.md exists
if compgen -G "docs/report/0*.md" > /dev/null; then
  pandoc docs/report/0*.md \
    --metadata title="Mini-Balatro Report (v${VERSION})" \
    -o "dist/mini-balatro-report-${VERSION}.pdf"
fi