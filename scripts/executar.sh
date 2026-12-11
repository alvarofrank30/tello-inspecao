#!/usr/bin/env bash
set -e
cd "$(dirname "$0")/.."

if ! command -v javac >/dev/null 2>&1; then
    echo "JDK 17 ou superior não encontrado (javac). Instale e tente de novo."
    exit 1
fi

rm -rf out
mkdir -p out
javac --release 17 -encoding UTF-8 -d out -sourcepath src/main/java:src/test/java \
    src/main/java/br/edu/tello/Main.java src/main/java/br/edu/tello/MainGui.java src/test/java/br/edu/tello/TestesDeAceitacao.java src/test/java/br/edu/tello/TelloFalso.java src/test/java/br/edu/tello/TelloVirtual.java

if [ "$1" = "console" ]; then
    java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -cp out br.edu.tello.Main
else
    java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -cp out br.edu.tello.MainGui
fi
