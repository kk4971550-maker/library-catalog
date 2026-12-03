#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
exec java -jar dist/library-catalog-1.0.0.jar
