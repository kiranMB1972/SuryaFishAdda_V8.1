@echo off
rem ==========================================================================================
rem  Setup_Keys.bat (V9.0) - type the logins once: MySQL on this PC, Aiven, Gmail, Outlook, WhatsApp, SMS phone.
rem  Passwords are typed hidden and stored ENCRYPTED in %USERPROFILE%\SuryaFishAdda\secrets.properties - never in this folder or a zip.
rem  Run_All.bat calls it by itself for the MySQL on this PC (Setup_Keys.bat local).
rem ==========================================================================================
setlocal
cd /d "%~dp0"
set "JAR=target\SuryaFishAdda.jar"
if exist "%~dp0SuryaFishAdda.jar" set "JAR=%~dp0SuryaFishAdda.jar"
set "JAVA=java"
if exist "%~dp0runtime\bin\java.exe" set "JAVA=%~dp0runtime\bin\java.exe"
if not exist "%JAR%" ( echo Run Build_all.bat first. & pause & exit /b 1 )
"%JAVA%" -cp "%JAR%" -Dloader.main=com.webnine.suryafishadda.tools.KeySetup org.springframework.boot.loader.launch.PropertiesLauncher %1
set "RC=%errorlevel%"
if "%~1"=="" pause
exit /b %RC%
