@echo off
echo Starting Active Student APK Updater...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0update_and_run_emulator.ps1"
pause

