#!/bin/sh
# Jalankan dari folder proyek:  sh run.sh
cd "$(dirname "$0")" || exit 1
rm -rf out
javac -d out $(find src/main -name '*.java') || exit 1
java -cp out kasir.Main
