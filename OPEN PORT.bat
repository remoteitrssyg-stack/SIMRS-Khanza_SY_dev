@echo off
setlocal EnableExtensions
title Konfigurasi Firewall SIMRS - Terminal dan Layar
color 0B

echo.
echo ==========================================================
echo          PEMBUKAAN PORT FIREWALL APLIKASI SIMRS
echo ==========================================================
echo.
echo Script ini akan membuat DUA rule firewall terpisah:
echo.
echo   [1] SIMRS TERMINAL : TCP 51888 - 51892
echo   [2] SIMRS LAYAR    : TCP 51893 - 51897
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
echo LANGKAH 1/2 - MEMBUKA PORT SIMRS TERMINAL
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
echo LANGKAH 2/2 - MEMBUKA PORT SIMRS LAYAR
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

echo.
if "%TERMINAL_OK%"=="1" if "%LAYAR_OK%"=="1" (
    echo [SUKSES] Kedua kelompok port telah ditambahkan ke Windows Firewall.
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
