@echo off
setlocal
cd /d "%~dp0"
if exist "%~dp0herramientas-locales.cmd" call "%~dp0herramientas-locales.cmd"
if not defined RUBITEC_MAVEN set "RUBITEC_MAVEN=mvn.cmd"
if not exist "%~dp0backend\target" mkdir "%~dp0backend\target"
if not exist "%~dp0backend\.cache\m2" mkdir "%~dp0backend\.cache\m2"
echo RUBITEC - Comprobacion del backend
echo.
echo Maven descargara las dependencias y ejecutara las pruebas.
echo La primera vez puede tardar varios minutos.
echo El resultado quedara en backend\target\verificacion-local.log
echo.
call "%RUBITEC_MAVEN%" -B -U "-Dmaven.repo.local=%~dp0backend\.cache\m2" -l "%~dp0backend\target\verificacion-local.log" -f "%~dp0backend\pom.xml" verify
set "RUBITEC_RESULTADO=%ERRORLEVEL%"
echo.
if exist "%~dp0backend\target\verificacion-local.log" type "%~dp0backend\target\verificacion-local.log"
echo.
if "%RUBITEC_RESULTADO%"=="0" (
  echo VERIFICACION COMPLETADA. Busca BUILD SUCCESS en el resultado.
) else (
  echo LA VERIFICACION NO TERMINO CORRECTAMENTE. Conserva el registro para revisar el error.
)
echo.
pause
exit /b %RUBITEC_RESULTADO%
