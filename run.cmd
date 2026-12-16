@echo off
setlocal

if /i "%~1"=="imageJ" goto :imagej
echo Usage: .\run imageJ>&2
exit /b 1

:imagej
set "JAVA_HOME=C:\Program Files\Java\jdk-11.0.33.0.3"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo Java was not found at "%JAVA_HOME%".>&2
    exit /b 1
)

where mvn >nul 2>&1
if errorlevel 1 (
    echo Maven was not found on PATH.>&2
    exit /b 1
)

pushd "%~dp0" || exit /b 1

call mvn -Pexec

set "LAUNCH_STATUS=%ERRORLEVEL%"
popd
exit /b %LAUNCH_STATUS%