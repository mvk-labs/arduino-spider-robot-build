# -*- coding: utf-8 -*-
"""
Zero-bloat native Android APK builder for SpiderBot BT (HC-05/HC-06 SPP controller).
Uses installed JDK 17 + Android SDK Build-Tools 35 (aapt2, javac, d8, zipalign, apksigner).
Generates crisp cyber-spider icons and signs with a local build-time keystore (never committed).
"""
import math
import os
import shutil
import subprocess
import sys
import zipfile
from PIL import Image, ImageDraw

APP_DIR = os.path.dirname(os.path.abspath(__file__))
BUILD_DIR = os.path.join(APP_DIR, "build")
RES_DIR = os.path.join(APP_DIR, "res")
SRC_DIR = os.path.join(APP_DIR, "src")
MANIFEST = os.path.join(APP_DIR, "AndroidManifest.xml")
OUT_APK = os.path.join(BUILD_DIR, "SpiderBot-BT-v2.0.apk")

JAVA_HOME = os.environ.get("JAVA_HOME") or ""
if not JAVA_HOME or not os.path.isfile(os.path.join(JAVA_HOME, "bin", "javac.exe")):
    ms_dir = r"C:\Program Files\Microsoft"
    if os.path.isdir(ms_dir):
        jdks = sorted(d for d in os.listdir(ms_dir) if d.lower().startswith("jdk"))
        if jdks:
            JAVA_HOME = os.path.join(ms_dir, jdks[-1])

JDK_BIN = os.path.join(JAVA_HOME, "bin")
SDK_DIR = (
    os.environ.get("ANDROID_HOME")
    or os.environ.get("ANDROID_SDK_ROOT")
    or os.path.join(os.environ.get("LOCALAPPDATA", ""), "Android", "Sdk")
)
BT_DIR = os.path.join(SDK_DIR, "build-tools", "35.0.0")
ANDROID_JAR = os.path.join(SDK_DIR, "platforms", "android-35", "android.jar")

JAVAC = os.path.join(JDK_BIN, "javac.exe")
KEYTOOL = os.path.join(JDK_BIN, "keytool.exe")
AAPT2 = os.path.join(BT_DIR, "aapt2.exe")
D8 = os.path.join(BT_DIR, "d8.bat")
ZIPALIGN = os.path.join(BT_DIR, "zipalign.exe")
APKSIGNER = os.path.join(BT_DIR, "apksigner.bat")

ENV = os.environ.copy()
ENV["JAVA_HOME"] = JAVA_HOME
ENV["PATH"] = JDK_BIN + os.pathsep + ENV.get("PATH", "")


def run(cmd, label):
    print(f"  -> {label}...")
    res = subprocess.run(cmd, env=ENV, capture_output=True, text=True)
    if res.returncode != 0:
        print("STDOUT:", res.stdout)
        print("STDERR:", res.stderr)
        raise RuntimeError(f"Failed step: {label}")
    return res.stdout


def generate_icons():
    sizes = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    base = 512
    img = Image.new("RGBA", (base, base), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # Rounded dark slate icon plate with glowing cyan rim
    d.rounded_rectangle([18, 18, base - 18, base - 18], radius=108, fill=(10, 15, 26, 255), outline=(56, 189, 248, 255), width=14)
    d.rounded_rectangle([42, 42, base - 42, base - 42], radius=88, fill=(15, 23, 42, 255))

    cx, cy = base // 2, base // 2 + 12
    leg_col = (56, 189, 248, 255)
    # 4 spider legs (left & right symmetric, matching quadruped top-down!)
    for side in (-1, 1):
        for y_off, knee_x, knee_y, foot_x, foot_y in (
            (-36, 118, -110, 178, -142),
            (32, 128, 76, 186, 124),
        ):
            p0 = (cx + side * 46, cy + y_off)
            p1 = (cx + side * knee_x, cy + knee_y)
            p2 = (cx + side * foot_x, cy + foot_y)
            d.line([p0, p1, p2], fill=leg_col, width=22, joint="curve")
            for p in (p0, p1, p2):
                r = 12
                d.ellipse([p[0] - r, p[1] - r, p[0] + r, p[1] + r], fill=(125, 211, 252, 255))

    # Central spider chassis (rounded rectangle + inner OLED screen)
    d.rounded_rectangle([cx - 66, cy - 82, cx + 66, cy + 82], radius=34, fill=(17, 24, 39, 255), outline=(56, 189, 248, 255), width=12)
    d.rounded_rectangle([cx - 46, cy - 42, cx + 46, cy + 28], radius=16, fill=(4, 9, 18, 255), outline=(14, 116, 144, 255), width=5)
    # Glowing OLED eyes
    d.ellipse([cx - 32, cy - 22, cx - 6, cy + 4], fill=(34, 211, 238, 255))
    d.ellipse([cx + 6, cy - 22, cx + 32, cy + 4], fill=(34, 211, 238, 255))
    # Tiny smile arc mask
    d.ellipse([cx - 34, cy - 6, cx - 4, cy + 24], fill=(4, 9, 18, 255))
    d.ellipse([cx + 4, cy - 6, cx + 34, cy + 24], fill=(4, 9, 18, 255))

    for folder, px in sizes.items():
        out_dir = os.path.join(RES_DIR, folder)
        os.makedirs(out_dir, exist_ok=True)
        img.resize((px, px), Image.Resampling.LANCZOS).save(os.path.join(out_dir, "ic_launcher.png"))
    print("  -> Launcher icons generated (mdpi..xxxhdpi)")


def main():
    for tool in (JAVAC, KEYTOOL, AAPT2, D8, ZIPALIGN, APKSIGNER, ANDROID_JAR):
        if not os.path.exists(tool):
            raise FileNotFoundError(f"Missing required tool/SDK file: {tool}")

    if os.path.isdir(BUILD_DIR):
        shutil.rmtree(BUILD_DIR)
    gen_dir = os.path.join(BUILD_DIR, "gen")
    cls_dir = os.path.join(BUILD_DIR, "classes")
    dex_dir = os.path.join(BUILD_DIR, "dex")
    for d in (gen_dir, cls_dir, dex_dir):
        os.makedirs(d, exist_ok=True)

    print("Building SpiderBot BT APK...")
    generate_icons()

    # 1. Compile resources
    res_zip = os.path.join(BUILD_DIR, "res.zip")
    run([AAPT2, "compile", "--dir", RES_DIR, "-o", res_zip], "aapt2 compile")

    # 2. Link resources + manifest -> unaligned APK + R.java
    unaligned = os.path.join(BUILD_DIR, "unaligned.apk")
    run([
        AAPT2, "link",
        "-I", ANDROID_JAR,
        "--manifest", MANIFEST,
        "-o", unaligned,
        "--java", gen_dir,
        "--auto-add-overlay",
        res_zip,
    ], "aapt2 link")

    # 3. Collect all .java files (src + generated R.java) and compile
    java_files = []
    for base in (SRC_DIR, gen_dir):
        for r, _, fs in os.walk(base):
            for fn in fs:
                if fn.endswith(".java"):
                    java_files.append(os.path.join(r, fn))
    run([
        JAVAC,
        "--release", "11",
        "-encoding", "UTF-8",
        "-cp", ANDROID_JAR,
        "-d", cls_dir,
        *java_files,
    ], f"javac ({len(java_files)} java files)")

    # 4. Convert .class -> classes.dex via d8
    cls_files = []
    for r, _, fs in os.walk(cls_dir):
        for fn in fs:
            if fn.endswith(".class"):
                cls_files.append(os.path.join(r, fn))
    run([
        D8,
        "--lib", ANDROID_JAR,
        "--min-api", "24",
        "--output", dex_dir,
        *cls_files,
    ], f"d8 ({len(cls_files)} classes)")

    # 5. Add classes.dex to APK zip
    with zipfile.ZipFile(unaligned, "a", compression=zipfile.ZIP_DEFLATED) as zf:
        zf.write(os.path.join(dex_dir, "classes.dex"), "classes.dex")

    # 6. Zipalign
    aligned = os.path.join(BUILD_DIR, "aligned.apk")
    run([ZIPALIGN, "-f", "-p", "4", unaligned, aligned], "zipalign")

    # 7. Sign with build-time keystore (override with KEYSTORE_PATH / KEYSTORE_PASS for persistent signing)
    ks_path = os.environ.get("KEYSTORE_PATH") or os.path.join(BUILD_DIR, "spiderbot_local.jks")
    ks_pass = os.environ.get("KEYSTORE_PASS") or "android123"
    ks_alias = os.environ.get("KEYSTORE_ALIAS") or "spiderbot"
    if not os.path.exists(ks_path):
        run([
            KEYTOOL, "-genkeypair", "-v",
            "-keystore", ks_path,
            "-alias", ks_alias,
            "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000",
            "-storepass", ks_pass, "-keypass", ks_pass,
            "-dname", "CN=SpiderBot BT, OU=Robotics, O=OpenBuild, L=TR, S=TR, C=TR",
        ], "keytool generate local signing key")

    run([
        APKSIGNER, "sign",
        "--ks", ks_path,
        "--ks-pass", f"pass:{ks_pass}",
        "--ks-key-alias", ks_alias,
        "--key-pass", f"pass:{ks_pass}",
        "--out", OUT_APK,
        aligned,
    ], "apksigner sign")

    ver_out = run([APKSIGNER, "verify", "--verbose", OUT_APK], "apksigner verify")
    kb = os.path.getsize(OUT_APK) / 1024.0
    print(f"\nBUILD OK: {OUT_APK} ({kb:.1f} KB)")
    for line in ver_out.splitlines()[:5]:
        print(" ", line)


if __name__ == "__main__":
    main()
