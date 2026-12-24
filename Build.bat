@echo off
setlocal
cd /d "%~dp0"
if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
if not defined ANDROID_HOME if exist "%LOCALAPPDATA%\Android\Sdk" set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
echo Building CopyCopy. The first build requires an internet connection.
call gradlew.bat :app:assembleRelease :app:testReleaseUnitTest --console=plain >Build.log 2>&1
if errorlevel 1 goto failed
copy /y app\build\outputs\apk\release\app-release.apk CopyCopy-Dusk.apk
if errorlevel 1 goto failed
echo Ready: %CD%\CopyCopy-Dusk.apk
pause
exit /b 0
:failed
type Build.log
echo Build failed. See Build.log in this folder.
pause
exit /b 1
