@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 (
  echo Java 17 veya daha yeni bir JDK kurun ve tekrar deneyin.
  pause
  exit /b 1
)
if not exist "lib" mkdir "lib"
if not exist "lib\postgresql-42.7.15.jar" (
  echo PostgreSQL JDBC surucusu indiriliyor...
  powershell -NoProfile -Command "$ErrorActionPreference='Stop'; $url='https://jdbc.postgresql.org/download/postgresql-42.7.15.jar'; Invoke-WebRequest -UseBasicParsing $url -OutFile 'lib\jdbc.tmp'; Move-Item -Force -LiteralPath 'lib\jdbc.tmp' -Destination 'lib\postgresql-42.7.15.jar'"
  if errorlevel 1 (
    echo Indirme tamamlanamadi. KURULUM.md dosyasindaki cevrimdisi kurulum adimini uygulayin.
    pause
    exit /b 1
  )
)
java -Dfile.encoding=UTF-8 -cp "Havalimani.jar;lib\postgresql-42.7.15.jar" Havalimani
if errorlevel 1 pause
