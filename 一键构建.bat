@echo off
setlocal
chcp 65001 >nul

set "ROOT=%~dp0"
if "%ROOT:~-1%"=="\" set "ROOT=%ROOT:~0,-1%"
set "NOPAUSE=0"
if /i "%~1"=="--no-pause" set "NOPAUSE=1"

set "JDK=%ROOT%\tools\jdk-17.0.21.1+2"
set "SDK=%ROOT%\tools\android-sdk"
set "GRADLE=%ROOT%\tools\gradle\gradle-8.9\bin\gradle.bat"
set "APK_OUT=%ROOT%\app\build\outputs\apk\release\app-release.apk"

echo ================================================
echo  PinkDiet - One-click Release Build
echo ================================================
echo Project: %ROOT%
echo.

if not exist "%JDK%\bin\java.exe" goto no_jdk
if not exist "%SDK%\platforms\android-35" goto no_sdk
if not exist "%GRADLE%" goto no_gradle

set "JAVA_HOME=%JDK%"
set "ANDROID_HOME=%SDK%"
set "ANDROID_SDK_ROOT=%SDK%"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "SDK_FWD=%SDK:\=/%"
> "%ROOT%\local.properties" echo sdk.dir=%SDK_FWD%

echo [1/2] Building release APK ...
call "%GRADLE%" --project-dir "%ROOT%" :app:assembleRelease --no-daemon
if errorlevel 1 goto build_fail

if not exist "%APK_OUT%" goto no_apk
echo [2/2] Copying APK ...
copy /Y "%APK_OUT%" "%ROOT%\PinkDiet-v1.3.apk" >nul
if errorlevel 1 goto copy_fail

echo.
echo [OK] APK is ready:
echo   %ROOT%\PinkDiet-v1.3.apk
for %%F in ("%ROOT%\PinkDiet-v1.3.apk") do echo   Size: %%~zF bytes
echo.
goto done

:no_jdk
echo [ERROR] JDK not found: %JDK%
goto failed
:no_sdk
echo [ERROR] Android SDK 35 not found: %SDK%
goto failed
:no_gradle
echo [ERROR] Gradle not found: %GRADLE%
goto failed
:build_fail
echo [ERROR] Gradle build failed. See messages above.
goto failed
:no_apk
echo [ERROR] APK was not produced.
goto failed
:copy_fail
echo [ERROR] Could not copy APK.
goto failed

:failed
echo.
echo Build FAILED. Please read the messages above.
if "%NOPAUSE%"=="0" pause
exit /b 1

:done
if "%NOPAUSE%"=="0" pause
exit /b 0
