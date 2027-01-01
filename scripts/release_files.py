"""Writes update.json (read by installed apps) and the release text. Usage: release_files.py CODE NAME DIR"""
import hashlib
import json
import pathlib
import sys

code, name, folder = int(sys.argv[1]), sys.argv[2], pathlib.Path(sys.argv[3])
apk = (folder / "ScanRemote.apk").read_bytes()
notes = json.loads(pathlib.Path("release-notes.json").read_text(encoding="utf-8"))
sha = hashlib.sha256(apk).hexdigest()
info = dict(versionCode=code, versionName=name, sha256=sha, size=len(apk), notes=notes)
(folder / "update.json").write_text(json.dumps(info, ensure_ascii=False, indent=2), encoding="utf-8")
text = "\n\n".join([
    notes["en"], notes["ru"], "---",
    "**Install:** download `ScanRemote.apk` to the TV or box, open it, turn on ScanRemote in Accessibility and scan the code with your phone. Do not use on public Wi-Fi: commands are not encrypted.",
    "**Установка:** скачайте `ScanRemote.apk` на телевизор или приставку, откройте файл, включите ScanRemote в спец. возможностях и наведите камеру телефона на код. Не пользуйтесь в общественном Wi-Fi: команды не шифруются.",
    f"SHA-256: `{sha}`",
])
(folder / "notes.md").write_text(text + "\n", encoding="utf-8")
