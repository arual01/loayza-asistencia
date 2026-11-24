@echo off
REM Plan B de la exposicion: la app en esta laptop + tunel HTTPS de Cloudflare para el celular.
REM Requiere el archivo .env con los datos de la base de datos.
setlocal
cd /d "%~dp0"
if exist "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot" set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
echo Compilando...
call mvnw.cmd -q -B package -DskipTests || exit /b 1
start "Loayza - servidor" cmd /k "java -jar target\app.jar"
echo Esperando a que arranque el servidor...
timeout /t 25 /nobreak >nul
echo.
echo Abre en el celular la URL https://....trycloudflare.com que aparece abajo.
"C:\Program Files (x86)\cloudflared\cloudflared.exe" tunnel --url http://localhost:8080
