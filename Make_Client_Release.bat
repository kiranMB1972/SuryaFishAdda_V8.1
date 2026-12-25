@echo off
setlocal
rem ===========================================================================
rem  Make_Client_Release.bat - builds the folder you hand to the hotel:
rem  Release\SuryaFishAdda_Client  (runnable jar, Start/Stop, secrets template, no source code).
rem  Called by:  Build_all.bat release
rem ===========================================================================
cd /d "%~dp0"
set "OUT=%~dp0Release\SuryaFishAdda_Client"
set "JAR="
for %%F in ("%~dp0target\*.jar") do if not "%%~nxF"=="original" set "JAR=%%F"
if not defined JAR ( echo [ERROR] No jar in target. Run Build_all.bat first. & exit /b 1 )
if exist "%OUT%" rmdir /s /q "%OUT%"
mkdir "%OUT%" || exit /b 1
copy /y "%JAR%" "%OUT%\SuryaFishAdda.jar" >nul
copy /y "%~dp0StopApplication.bat" "%OUT%\Stop.bat" >nul
copy /y "%~dp0Check_DB.bat" "%OUT%\Check_DB.bat" >nul 2>&1
copy /y "%~dp0Setup_Keys.bat" "%OUT%\Setup_Keys.bat" >nul 2>&1
if exist "%~dp0sql" xcopy /e /i /q "%~dp0sql" "%OUT%\sql" >nul
if exist "%~dp0kong" xcopy /e /i /q "%~dp0kong" "%OUT%\kong" >nul
if exist "%~dp0services" xcopy /e /i /q "%~dp0services" "%OUT%\services" >nul

rem --- start script: uses a Java 21 that ships next to it (runtime folder) or the PC's own Java ---
> "%OUT%\Start.bat" (
 echo @echo off
 echo cd /d "%%~dp0"
 echo set "JAVA=java"
 echo if exist "%%~dp0runtime\bin\java.exe" set "JAVA=%%~dp0runtime\bin\java.exe"
 echo start "" /min "%%JAVA%%" -Xmx512m -jar SuryaFishAdda.jar
 echo timeout /t 8 ^>nul
 echo java services\edge-launcher\EdgeLauncher.java http://localhost:8093/
)

rem --- optional private Java runtime (small, needs jlink from a JDK 21) ---
where jlink >nul 2>&1 && ( jlink --add-modules java.se,jdk.unsupported,jdk.crypto.ec --strip-debug --no-header-files --no-man-pages --compress=zip-6 --output "%OUT%\runtime" >nul 2>&1 )

rem V9.0: no secrets template any more - Setup_Keys.bat asks for the logins and stores them encrypted
> "%OUT%\READ_ME_FIRST.txt" (
 echo Surya Fish Adda - client copy
 echo 1. Install Java 21 only if the "runtime" folder is missing.
 echo 2. Double-click Setup_Keys.bat and type the logins you have ^(they are stored encrypted^).
 echo 3. Double-click Start.bat. It opens Microsoft Edge. Stop.bat closes the app.
 echo Built by WebNine Technology, Kollegal.
)
echo.
echo [OK] Client package ready: %OUT%
endlocal
