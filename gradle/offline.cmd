@echo off
setlocal
pushd "%~dp0.." || exit /b 1
call gradlew.bat --offline --console=plain %*
set "status=%errorlevel%"
if not "%status%"=="0" (
    echo.
    echo Offline task failed. Check the error above and the client logs.
    pause
) else if /i "%~1"=="build" (
    echo.
    dir /b "build\libs\*.jar"
    echo Output: %CD%\build\libs
    pause
)
popd
exit /b %status%
