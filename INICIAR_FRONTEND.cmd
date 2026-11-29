@echo off
setlocal EnableExtensions
if exist "%~dp0herramientas-locales.cmd" call "%~dp0herramientas-locales.cmd"
if not defined RUBITEC_NPM set "RUBITEC_NPM=npm.cmd"

echo RUBITEC - Interfaz React
echo.
node --version
if errorlevel 1 goto sin_node
call "%RUBITEC_NPM%" --version
if errorlevel 1 goto sin_npm
if /I "%~1"=="--comprobar" (
    echo Node.js y npm disponibles.
    exit /b 0
)

cd /d "%~dp0frontend"
if not exist ".env" (
    copy /Y ".env.example" ".env" >nul
    if errorlevel 1 goto fallo
)
if not exist ".cache\npm" mkdir ".cache\npm"
if not exist "node_modules\.bin\vite.cmd" (
    echo.
    echo Primera ejecucion: descargando las dependencias de React y Vite.
    echo Este paso necesita conexion a Internet.
    if exist "package-lock.json" (
        call "%RUBITEC_NPM%" ci --cache "%~dp0frontend\.cache\npm"
    ) else (
        call "%RUBITEC_NPM%" install --cache "%~dp0frontend\.cache\npm"
    )
    if errorlevel 1 goto fallo
)

echo.
echo Conserva abierta tambien la ventana del backend.
echo Cuando Vite indique Local, abre http://localhost:5173
echo Deja esta ventana abierta mientras utilizas la aplicacion.
echo.
call "%RUBITEC_NPM%" run dev
set "RUBITEC_FRONTEND_EXIT=%ERRORLEVEL%"
echo.
echo La interfaz se detuvo.
pause
exit /b %RUBITEC_FRONTEND_EXIT%

:sin_node
echo.
echo No se encontro Node.js. Instala una version LTS desde https://nodejs.org/
goto fallo

:sin_npm
echo.
echo No se encontro npm. Comprueba la instalacion de Node.js.
goto fallo

:fallo
echo.
echo La interfaz no pudo iniciarse. Conserva el mensaje anterior para revisarlo.
if /I "%~1"=="--comprobar" exit /b 1
pause
exit /b 1
