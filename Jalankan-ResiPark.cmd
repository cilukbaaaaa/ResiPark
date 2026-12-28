@echo off
setlocal
cd /d "%~dp0"
title ResiPark-1
echo Pastikan MySQL di XAMPP aktif. Menyiapkan ResiPark...
powershell.exe -NoProfile -Command "$ErrorActionPreference='Stop'; $files=(Get-ChildItem -Path src -Filter *.java -Recurse).FullName; javac -encoding UTF-8 -d out $files; if ($LASTEXITCODE -ne 0) {exit $LASTEXITCODE}; $ports=[System.Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners().Port; $port=8080; while ($ports -contains $port) {$port++}; java -cp 'out;lib/*' id.resipark.Main $port"
pause
