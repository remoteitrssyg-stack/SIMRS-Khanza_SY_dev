@echo off
title Optimize Fast Response - Khanza HMS Service Aplicare
color 0A

echo ========================================
echo OPTIMIZE FAST RESPONSE - APLICARE
echo ========================================
echo.


echo [2] Membersihkan cache DNS...
ipconfig /flushdns
echo ✅ Cache DNS dibersihkan
echo.

REM Jalankan dengan optimasi respons cepat
java -jar -Xms1024m -Xmx2048m -XX:+UseG1GC -XX:+UseStringDeduplication -XX:TieredStopAtLevel=1 -Djava.net.preferIPv4Stack=true KhanzaHMSServiceAplicare.jar

echo.
echo ========================================
echo APLIKASI BERHENTI
echo ========================================
pause 