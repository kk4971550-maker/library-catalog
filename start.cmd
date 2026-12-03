@echo off
cd /d "%~dp0"
echo Starting Library Catalog at http://localhost:8080
echo Press Ctrl+C to stop. Java 21 or newer is required.
java -jar dist\library-catalog-1.0.0.jar
pause
