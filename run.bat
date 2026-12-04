@echo off
rem Jalankan dari folder proyek:  run.bat
cd /d "%~dp0"
if exist out rmdir /s /q out
dir /s /b src\main\*.java > sumber.txt
javac -d out @sumber.txt
del sumber.txt
java -cp out kasir.Main
