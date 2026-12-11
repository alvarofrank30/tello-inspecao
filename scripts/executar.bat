@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0.."

where javac >nul 2>nul
if errorlevel 1 (
    echo JDK 17 ou superior nao encontrado ^(javac^). Instale e tente de novo.
    pause
    exit /b 1
)

if exist out rmdir /s /q out
mkdir out
javac --release 17 -encoding UTF-8 -d out -sourcepath "src/main/java;src/test/java" ^
    src/main/java/br/edu/tello/Main.java src/main/java/br/edu/tello/MainGui.java src/test/java/br/edu/tello/TestesDeAceitacao.java src/test/java/br/edu/tello/TelloFalso.java src/test/java/br/edu/tello/TelloVirtual.java
if errorlevel 1 (
    echo.
    echo Erro de compilacao.
    pause
    exit /b 1
)

if /i "%~1"=="console" (
    java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -cp out br.edu.tello.Main
) else (
    java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -cp out br.edu.tello.MainGui
)
if errorlevel 1 pause
