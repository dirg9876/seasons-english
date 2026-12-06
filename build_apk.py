"""Build and sign Seasons using the Android SDK, JDK 17 and Python 3."""

import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
from tempfile import TemporaryDirectory
from zipfile import ZipFile


ROOT = Path(__file__).resolve().parent
APP = ROOT / "app" / "src" / "main"
OUTPUT = ROOT / "build"
APK_NAME = "seasons-english.apk"


def run(*command):
    subprocess.run([str(part) for part in command], check=True)


def validate_lesson():
    path = APP / "assets" / "lesson.json"
    items = json.loads(path.read_text(encoding="utf-8-sig"))
    expected_words = ["spring", "summer", "autumn", "winter"]
    if not isinstance(items, list) or len(items) != len(expected_words):
        raise SystemExit("lesson.json должен содержать четыре карточки Seasons.")
    for item, word in zip(items, expected_words):
        fields = ("word", "translation", "example", "exampleTranslation")
        if not isinstance(item, dict) or any(
            not isinstance(item.get(field), str) or not item[field].strip() for field in fields
        ):
            raise SystemExit(f"Заполни поля карточки {word} в lesson.json.")
        if item["word"].strip().lower() != word:
            raise SystemExit("В lesson.json порядок карточек: Spring, Summer, Autumn, Winter.")


def build(sdk, keystore, version, code):
    android_jar = sdk / "platforms" / "android-35" / "android.jar"
    tools = sdk / "build-tools" / "35.0.0"
    binary = ".exe" if os.name == "nt" else ""
    script = ".bat" if os.name == "nt" else ""
    aapt = tools / ("aapt2" + binary)
    zipalign = tools / ("zipalign" + binary)
    apksigner = tools / ("apksigner" + script)
    d8 = tools / ("d8" + script)
    for path in (android_jar, aapt, zipalign, apksigner, d8, keystore):
        if not path.is_file():
            raise SystemExit(f"Файл сборки не найден: {path}")
    validate_lesson()
    OUTPUT.mkdir(exist_ok=True)

    with TemporaryDirectory(dir=OUTPUT) as temp:
        work = Path(temp)
        resources = work / "resources.zip"
        classes = work / "classes"
        classes.mkdir()
        dex = work / "dex.zip"
        unsigned = work / "unsigned.apk"
        aligned = work / "aligned.apk"
        signed = work / APK_NAME

        run(aapt, "compile", "--dir", APP / "res", "-o", resources)
        run(aapt, "link", "-o", unsigned, "-I", android_jar, "--manifest", APP / "AndroidManifest.xml",
            "--min-sdk-version", 26, "--target-sdk-version", 35, "--version-code", code,
            "--version-name", version, "-A", APP / "assets", resources)
        sources = sorted((APP / "java").rglob("*.java"))
        run("javac", "--release", 8, "-encoding", "UTF-8", "-classpath", android_jar, "-d", classes, *sources)
        run(d8, "--release", "--min-api", 26, "--lib", android_jar, "--output", dex,
            *sorted(classes.rglob("*.class")))
        with ZipFile(dex) as dex_archive, ZipFile(unsigned, "a") as apk:
            apk.writestr("classes.dex", dex_archive.read("classes.dex"))
        run(zipalign, "-f", 4, unsigned, aligned)
        run(apksigner, "sign", "--ks", keystore, "--ks-key-alias", "seasons",
            "--ks-pass", "env:SEASONS_KEY_PASSWORD", "--out", signed, aligned)
        run(apksigner, "verify", "--verbose", "--print-certs", signed)

        apk_bytes = signed.read_bytes()
        metadata = {"versionName": version, "versionCode": code, "size": len(apk_bytes),
                    "sha256": hashlib.sha256(apk_bytes).hexdigest()}
        signed.replace(OUTPUT / APK_NAME)
        (OUTPUT / "update.json").write_text(json.dumps(metadata) + "\n", encoding="utf-8")
        print(f"APK {version}: {OUTPUT / APK_NAME}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--validate-lesson", action="store_true")
    parser.add_argument("--sdk", type=Path, default=os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT"))
    parser.add_argument("--keystore", type=Path)
    parser.add_argument("--version")
    parser.add_argument("--code", type=int)
    args = parser.parse_args()
    if args.validate_lesson:
        validate_lesson()
        return
    if args.sdk is None or args.keystore is None or not os.environ.get("SEASONS_KEY_PASSWORD"):
        parser.error("Для сборки нужны --sdk (или ANDROID_HOME), --keystore и SEASONS_KEY_PASSWORD.")
    if not args.version or not re.fullmatch(r"\d+\.\d+\.\d+", args.version) or not args.code or args.code < 1:
        parser.error("Укажи --version в формате 1.0.1 и положительный --code.")
    build(args.sdk, args.keystore, args.version, args.code)


if __name__ == "__main__":
    main()
