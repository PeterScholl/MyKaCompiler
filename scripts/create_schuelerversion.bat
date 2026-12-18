@echo off
rem Packt das Startpaket fuer SchuelerInnen in eine ZIP-Datei zum Austeilen:
rem   release\MyKa_Schueler.zip
rem     MyKa\src\myka\...      (Vorlagen, Oberflaeche, Bilder)
rem     MyKa\schachbrett2.txt
rem     MyKa\Arbeitsblatt.md
rem
rem Aufruf: Doppelklick oder  scripts\create_schuelerversion.bat
rem Benoetigt Windows 10 (ab Version 1803) oder neuer, dort ist tar.exe enthalten.
setlocal

set "ROOT=%~dp0.."
set "ZIP=%ROOT%\release\MyKa_Schueler.zip"
set "TMPDIR=%TEMP%\myka_schueler_%RANDOM%"

mkdir "%TMPDIR%\MyKa" || goto fehler
xcopy "%ROOT%\schueler" "%TMPDIR%\MyKa" /E /I /Q /Y >nul || goto fehler
copy /Y "%ROOT%\doc\Arbeitsblatt.md" "%TMPDIR%\MyKa\" >nul || goto fehler

if not exist "%ROOT%\release" mkdir "%ROOT%\release"
if exist "%ZIP%" del "%ZIP%"

tar -a -c -f "%ZIP%" -C "%TMPDIR%" MyKa || goto fehler

rmdir /S /Q "%TMPDIR%"
echo Erstellt: %ZIP%
pause
exit /b 0

:fehler
if exist "%TMPDIR%" rmdir /S /Q "%TMPDIR%"
echo Fehler beim Erstellen der ZIP-Datei.
pause
exit /b 1
