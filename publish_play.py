"""Publica o app no Google Play pela API, desta máquina (sem CI e sem Play Console).

Uso:  python publish_play.py [alpha|production] [--draft]
Gera o AAB assinado com a chave de upload, sobe no track e, sem --draft, já envia para revisão.
Chaves em %USERPROFILE%\\.beattrack-upload\\ (docs/GOOGLE_PLAY.md). Precisa de google-auth e requests.
"""
import os
import re
import subprocess
import sys
from pathlib import Path

from google.auth.transport.requests import AuthorizedSession
from google.oauth2 import service_account

PACKAGE = "io.github.netstart.beattrack"
JAVA_HOME = "D:/Programs/jdk/jdk-17.0.21+9"
ANDROID_HOME = "D:/Programs/android-sdk"
API = f"https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE}"
UPLOAD = f"https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/{PACKAGE}"

root = Path(__file__).resolve().parent
keys = Path.home() / ".beattrack-upload"
track = next((a for a in sys.argv[1:] if not a.startswith("--")), "alpha")
status = "draft" if "--draft" in sys.argv else "completed"
assert track in ("alpha", "production"), f"track inválido: {track}"


def ok(r):
    if not r.ok:
        sys.exit(f"Erro da API ({r.status_code}): {r.text}")
    return r.json() if r.content else {}


creds = service_account.Credentials.from_service_account_file(
    keys / "play-service-account.json", scopes=["https://www.googleapis.com/auth/androidpublisher"])
api = AuthorizedSession(creds)

edit = ok(api.post(f"{API}/edits"))["id"]
try:
    # versionCode acima de tudo que já está em qualquer track (o CI usa número do run + "0")
    tracks = ok(api.get(f"{API}/edits/{edit}/tracks")).get("tracks", [])
    codes = [int(c) for t in tracks for r in t.get("releases", []) for c in r.get("versionCodes", [])]
    version = max(codes, default=0) + 1
    print(f"versionCode {version} → {track} ({status})")

    password = re.search(r"senha[^:]*:\s*(\S+)", (keys / "LEIA-senha.txt").read_text(encoding="utf-8")).group(1)
    env = dict(os.environ, JAVA_HOME=JAVA_HOME, ANDROID_HOME=ANDROID_HOME, VERSION_CODE=str(version),
               UPLOAD_KEYSTORE=str(keys / "upload.jks"), UPLOAD_KEY_ALIAS="upload",
               UPLOAD_KEYSTORE_PASSWORD=password, UPLOAD_KEY_PASSWORD=password)
    gradlew = root / "bpm_app" / ("gradlew.bat" if os.name == "nt" else "gradlew")
    subprocess.run([str(gradlew), "bundleRelease"], cwd=root / "bpm_app", env=env, check=True)
    out = root / "bpm_app" / "app" / "build" / "outputs"
    aab = out / "bundle" / "release" / "app-release.aab"

    # AAB de ~300 MB: upload resumível
    session = api.post(f"{UPLOAD}/edits/{edit}/bundles?uploadType=resumable",
                       headers={"X-Upload-Content-Type": "application/octet-stream"})
    ok(session)
    print(f"Enviando {aab.stat().st_size // 2**20} MB…")
    with open(aab, "rb") as f:
        bundle = ok(api.put(session.headers["Location"], data=f, timeout=1800))
    assert bundle["versionCode"] == version, bundle

    mapping = out / "mapping" / "release" / "mapping.txt"
    if mapping.exists():
        with open(mapping, "rb") as f:
            ok(api.post(f"{UPLOAD}/edits/{edit}/apks/{version}/deobfuscationFiles/proguard?uploadType=media",
                        data=f, headers={"Content-Type": "application/octet-stream"}, timeout=600))

    ok(api.put(f"{API}/edits/{edit}/tracks/{track}",
               json={"track": track, "releases": [{"versionCodes": [str(version)], "status": status}]}))
    ok(api.post(f"{API}/edits/{edit}:commit"))
    edit = None
    print("Publicado" + (" e enviado para revisão." if status == "completed" else " como rascunho."))
finally:
    if edit:
        api.delete(f"{API}/edits/{edit}")
