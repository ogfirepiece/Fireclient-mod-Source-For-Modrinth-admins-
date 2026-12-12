#!/bin/sh
for f in versions/*.properties; do
  v=$(basename "$f" .properties)
  mc=$(grep '^minecraft_version=' "$f" | cut -d= -f2)
  api=$(grep '^fabric_api_version=' "$f" | cut -d= -f2)
  echo "=== Minecraft $mc ==="
  ./gradlew clean build -Pminecraft_version="$mc" -Pfabric_api_version="$api" || exit 1
  mkdir -p "build/libs-$v" && cp build/libs/*.jar "build/libs-$v/"
done
