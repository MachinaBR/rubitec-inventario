@echo off
setlocal
if exist "%~dp0herramientas-locales.cmd" call "%~dp0herramientas-locales.cmd"
if not defined RUBITEC_MAVEN set "RUBITEC_MAVEN=mvn.cmd"
cd /d "%~dp0backend"
java "%~dp0scripts\PrepararAccesoLocal.java" "%~dp0backend"
if errorlevel 1 (
  echo No se pudo preparar el acceso local. Revisa el mensaje anterior.
  pause
  exit /b 1
)
if not exist target mkdir target
if not exist .cache\m2 mkdir .cache\m2
echo RUBITEC - Inicio del backend local
echo.
echo API: http://127.0.0.1:8080/api
echo Comprobacion: http://127.0.0.1:8080/api/health
echo.
echo Conserva esta ventana abierta mientras uses el sistema.
echo El primer arranque puede descargar dependencias adicionales.
echo Registro: backend\target\servidor-local.log
echo.
call "%RUBITEC_MAVEN%" -B "-Dmaven.repo.local=%~dp0backend\.cache\m2" spring-boot:run "-Dspring-boot.run.profiles=local" "-Dspring-boot.run.arguments=--server.address=127.0.0.1 --logging.file.name=target/servidor-local.log"
echo.
echo El backend se detuvo. Conserva el mensaje para revisar cualquier error.
pause
