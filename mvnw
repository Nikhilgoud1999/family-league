#!/bin/sh
# Maven Wrapper – auto-downloads Maven 3.9.7 and pins JAVA_HOME to Java 21 (Homebrew).
set -e

# ── Java 21 (Homebrew) ───────────────────────────────────────────────────────
JAVA21="/opt/homebrew/Cellar/openjdk@21/21.0.11/libexec/openjdk.jdk/Contents/Home"
if [ -d "$JAVA21" ]; then
  export JAVA_HOME="$JAVA21"
fi

# ── Locate Maven from wrapper cache ─────────────────────────────────────────
MAVEN_ZIP="apache-maven-3.9.7"
MVN_CMD="$HOME/.m2/wrapper/dists/$MAVEN_ZIP/2a4cb831/bin/mvn"

if [ ! -f "$MVN_CMD" ]; then
  DIST_URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.7/apache-maven-3.9.7-bin.zip"
  echo "Downloading Maven 3.9.7 …"
  TMPFILE=$(mktemp /tmp/maven-XXXXXX.zip)
  curl -fsSL -o "$TMPFILE" "$DIST_URL"
  mkdir -p "$HOME/.m2/wrapper/dists/$MAVEN_ZIP/2a4cb831"
  unzip -q "$TMPFILE" -d "$HOME/.m2/wrapper/"
  mv "$HOME/.m2/wrapper/$MAVEN_ZIP" "$HOME/.m2/wrapper/dists/$MAVEN_ZIP/2a4cb831/"
  rm "$TMPFILE"
fi

# Fall back to system mvn if wrapper cache missing (Homebrew install)
if [ ! -f "$MVN_CMD" ] && command -v mvn > /dev/null 2>&1; then
  MVN_CMD=$(command -v mvn)
fi

exec "$MVN_CMD" "$@"
