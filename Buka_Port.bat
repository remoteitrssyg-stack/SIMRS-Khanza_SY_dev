@echo off
setlocal EnableExtensions
title Konfigurasi Firewall SIMRS - Terminal dan Layar
color 0B

echo.
echo ==========================================================
echo          PEMBUKAAN PORT FIREWALL APLIKASI SIMRS
echo ==========================================================
echo.
echo Script ini akan membuat rule firewall berikut:
echo.
echo   [1] SIMRS TERMINAL : TCP 51888 - 51892
echo   [2] SIMRS LAYAR    : TCP 51893 - 51897
echo   [3] APLIKASI JAVA  : TCP 51888 - 51897
echo.
echo Arah koneksi : INBOUND (masuk ke komputer ini)
echo Profil       : Domain, Private, dan Public
echo.
echo Pastikan script dijalankan pada komputer tujuan SIMRS.
echo.

:: Memastikan script berjalan sebagai Administrator.
net session >nul 2>&1
if not "%errorlevel%"=="0" (
    echo [INFO] Hak Administrator belum tersedia.
    echo [INFO] Meminta persetujuan melalui UAC Windows...
    powershell -NoProfile -ExecutionPolicy Bypass -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    exit /b
)

echo [INFO] Hak Administrator terdeteksi.
echo.
echo ----------------------------------------------------------
echo LANGKAH 1/3 - MEMBUKA PORT SIMRS TERMINAL
echo ----------------------------------------------------------

:: Hapus rule lama bernama sama agar aman dijalankan ulang.
netsh advfirewall firewall delete rule name="SIMRS Terminal TCP 51888-51892" >nul 2>&1

netsh advfirewall firewall add rule name="SIMRS Terminal TCP 51888-51892" dir=in action=allow protocol=TCP localport=51888-51892 profile=any
if errorlevel 1 (
    echo [GAGAL] Rule SIMRS TERMINAL tidak berhasil dibuat.
    set "TERMINAL_OK=0"
) else (
    echo [BERHASIL] SIMRS TERMINAL: TCP 51888-51892 telah diizinkan.
    set "TERMINAL_OK=1"
)

echo.
echo ----------------------------------------------------------
echo LANGKAH 2/3 - MEMBUKA PORT SIMRS LAYAR
echo ----------------------------------------------------------

netsh advfirewall firewall delete rule name="SIMRS Layar TCP 51893-51897" >nul 2>&1

netsh advfirewall firewall add rule name="SIMRS Layar TCP 51893-51897" dir=in action=allow protocol=TCP localport=51893-51897 profile=any
if errorlevel 1 (
    echo [GAGAL] Rule SIMRS LAYAR tidak berhasil dibuat.
    set "LAYAR_OK=0"
) else (
    echo [BERHASIL] SIMRS LAYAR: TCP 51893-51897 telah diizinkan.
    set "LAYAR_OK=1"
)

echo.
echo ----------------------------------------------------------
echo LANGKAH 3/3 - MENGIZINKAN APLIKASI JAVA
echo ----------------------------------------------------------

set "JAVA_OK=0"
set "JAVA_EXE="
netsh advfirewall firewall delete rule name="SIMRS Java TCP 51888-51897" >nul 2>&1
netsh advfirewall firewall delete rule name="SIMRS Javaw TCP 51888-51897" >nul 2>&1
for /f "delims=" %%J in ('where java.exe 2^>nul') do if not defined JAVA_EXE set "JAVA_EXE=%%~fJ"

if defined JAVA_EXE (
    netsh advfirewall firewall add rule name="SIMRS Java TCP 51888-51897" dir=in action=allow program="%JAVA_EXE%" protocol=TCP localport=51888-51897 profile=any
    if errorlevel 1 (
        echo [GAGAL] Rule aplikasi Java tidak berhasil dibuat.
    ) else (
        echo [BERHASIL] Aplikasi Java diizinkan pada TCP 51888-51897.
        set "JAVA_OK=1"
    )

    for %%J in ("%JAVA_EXE%") do set "JAVA_DIR=%%~dpJ"
    if exist "%JAVA_DIR%javaw.exe" (
        netsh advfirewall firewall add rule name="SIMRS Javaw TCP 51888-51897" dir=in action=allow program="%JAVA_DIR%javaw.exe" protocol=TCP localport=51888-51897 profile=any
        if errorlevel 1 (
            echo [GAGAL] Rule aplikasi Javaw tidak berhasil dibuat.
            set "JAVA_OK=0"
        ) else (
            echo [BERHASIL] Aplikasi Javaw diizinkan pada TCP 51888-51897.
        )
    )
) else (
    echo [GAGAL] java.exe tidak ditemukan di PATH. Pastikan Java sudah terpasang.
)

echo.
echo ==========================================================
echo                    HASIL KONFIGURASI
echo ==========================================================
if "%TERMINAL_OK%"=="1" (
    echo [OK] SIMRS TERMINAL : TCP 51888-51892
) else (
    echo [GAGAL] SIMRS TERMINAL : TCP 51888-51892
)

if "%LAYAR_OK%"=="1" (
    echo [OK] SIMRS LAYAR    : TCP 51893-51897
) else (
    echo [GAGAL] SIMRS LAYAR    : TCP 51893-51897
)

if "%JAVA_OK%"=="1" (
    echo [OK] APLIKASI JAVA  : TCP 51888-51897
) else (
    echo [GAGAL] APLIKASI JAVA  : TCP 51888-51897
)

echo.
if "%TERMINAL_OK%"=="1" if "%LAYAR_OK%"=="1" if "%JAVA_OK%"=="1" (
    echo [SUKSES] Rule port dan aplikasi Java telah ditambahkan ke Windows Firewall.
) else (
    echo [PERINGATAN] Ada rule yang gagal dibuat. Periksa pesan di atas.
)

echo.
echo CATATAN:
echo - Rule ini hanya mengizinkan koneksi TCP masuk pada Windows Firewall.
echo - Aplikasi SIMRS harus aktif dan mendengarkan pada port yang digunakan.
echo - Jika masih gagal, periksa IP komputer tujuan dan firewall jaringan.
echo - Script ini tidak mengubah konfigurasi MikroTik/router.
echo.
echo Tekan tombol apa saja untuk menutup jendela.
pause >nul
endlocal
