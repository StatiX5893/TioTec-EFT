@echo off
setlocal
pushd "%~dp0" || exit /b 1

if not exist "%JAVA_HOME%\bin\java.exe" set "JAVA_HOME=C:\Program Files\Java\jdk-21"

set "MAVEN_CMD="
for /f "delims=" %%I in ('where.exe mvn.cmd 2^>nul') do if not defined MAVEN_CMD set "MAVEN_CMD=%%I"
if not defined MAVEN_CMD set "MAVEN_CMD=C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd"

if not exist "%MAVEN_CMD%" (
    echo Maven no encontrado. Agrega Maven a PATH o corrige su ubicacion en este archivo.
    popd
    exit /b 1
)

call "%MAVEN_CMD%" spring-boot:run
set "TIOTEC_EXIT_CODE=%ERRORLEVEL%"
popd
exit /b %TIOTEC_EXIT_CODE%
