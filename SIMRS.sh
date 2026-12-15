#!/bin/bash

DIR="$(cd "$(dirname "$0")" && pwd)"

cd "$DIR" || exit 1

java -jar "$DIR/SIMRSKhanzaRSUD-SY.jar"
