#!/usr/bin/env bash
# Packt das Startpaket für SchülerInnen in eine ZIP-Datei zum Austeilen:
#   release/MyKa_Schueler.zip
#     MyKa/src/myka/...      (Vorlagen, Oberfläche, Bilder)
#     MyKa/schachbrett2.txt
#     MyKa/Arbeitsblatt.md
#
# Aufruf (von überall):  scripts/create_schuelerversion.sh
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ZIP="$ROOT/release/MyKa_Schueler.zip"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

mkdir -p "$TMP/MyKa" "$ROOT/release"
cp -r "$ROOT/schueler/." "$TMP/MyKa/"
cp "$ROOT/doc/Arbeitsblatt.md" "$TMP/MyKa/"

rm -f "$ZIP"
if command -v zip >/dev/null 2>&1; then
	(cd "$TMP" && zip -qr "$ZIP" MyKa)
else
	# Ersatz, falls das Programm zip fehlt
	(cd "$TMP" && python3 -m zipfile -c "$ZIP" MyKa)
fi

echo "Erstellt: $ZIP"
