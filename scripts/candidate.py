"""Build the portable game and verify the extracted JAR in two independent JVMs."""

import hashlib
from pathlib import Path
import shutil
import subprocess
import tempfile
from xml.etree import ElementTree
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parents[1]
TARGET = ROOT / "target"
VERSION = ElementTree.parse(ROOT / "pom.xml").findtext("{*}version")
if not VERSION:
    raise SystemExit("Missing project version in pom.xml")
NAME = f"zuul-{VERSION}"
# Keep the V28 desktop update separate from the original archive and its save directory.
FOLDER = f"{NAME}-desktop" if VERSION == "1.0.0" else NAME
ARCHIVE = f"{NAME}-candidate.zip" if "-" in VERSION else f"{FOLDER}.zip"
LAUNCHERS = {
    "play.cmd": "--solo",
    "console.cmd": "",
    "demo.cmd": "--demo",
    "server.cmd": "--server 4242 data/demo.db",
    "client.cmd": "--desktop Lin 4242",
    "client-2.cmd": "--desktop Zhou 4242",
}


def launcher(arguments):
    """Keep data relative to the extracted game, including paths with spaces."""
    return (
        '@echo off\r\n'
        'setlocal DisableDelayedExpansion\r\n'
        'pushd "%~dp0" || exit /b 1\r\n'
        'chcp 65001 >nul\r\n'
        f'java -Dfile.encoding=UTF-8 -jar "{NAME}.jar" {arguments}\r\n'
        'set "result=%errorlevel%"\r\n'
        'popd\r\n'
        'if not "%result%"=="0" (echo See the error above and README.md for help. & pause)\r\n'
        'exit /b %result%\r\n'
    ).encode("ascii")


def verify(folder, java):
    """Compare a real save and restart against the desktop regression route."""
    command = [java, "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-jar", f"{NAME}.jar"]
    version = subprocess.run(command + ["--version"], cwd=folder, check=True, capture_output=True,
                             timeout=15).stdout.decode("utf-8").strip()
    if version != f"World of Zuul {VERSION}":
        raise RuntimeError(f"Version mismatch: {version!r} for {NAME}")
    print(version)
    help_page = subprocess.run(command + ["--help"], cwd=folder, check=True, capture_output=True,
                               timeout=15).stdout.decode("utf-8")
    modes = {args.split()[0] for args in LAUNCHERS.values() if args}
    if not all(mode in help_page for mode in modes) or (folder / "data").exists():
        raise RuntimeError("Missing launch mode or unexpected save directory")
    (TARGET / "package-help.log").write_text(help_page, encoding="utf-8")
    for stage in ("before", "after"):
        script = (ROOT / "docs/testing" / f"desktop-{stage}.txt").read_bytes()
        if stage == "after":
            script = b"help save\nsave list\n" + script
        run = subprocess.run(
            command + ["--save", "Lin", "data/校园 进度.db"],
            cwd=folder, input=script, capture_output=True, check=True, timeout=30,
        )
        output = run.stdout.decode("utf-8")
        (TARGET / f"package-{stage}.log").write_text(output, encoding="utf-8")
        markers = ["还缺少工具箱", "校园恢复供电"] if stage == "before" else [
            "save list", "手动档 1 · 配电室", "手动档 2 · 空",
            "已读取手动存档 · 配电室", "密码错误", "首次通关结算", "探索 11/12（91.7%） · 28 步",
            "成就 · 点亮校园、档案解谜者、守夜人",
        ]
        for marker in markers + ["Good bye."]:
            if marker not in output:
                raise RuntimeError(f"{stage}: missing {marker}")
        print(f"Verified {stage} in a separate JVM")


def main():
    java = shutil.which("java")
    if not java:
        raise SystemExit("Java 17 or newer must be on PATH")
    jar = TARGET / f"{NAME}.jar"
    # Assemble only the executable, launchers and guide. Never package a working save.
    with tempfile.TemporaryDirectory(prefix="zuul-") as tmp:
        root = Path(tmp)
        archive = root / ARCHIVE
        with ZipFile(archive, "w", compression=ZIP_DEFLATED) as package:
            package.write(jar, f"{FOLDER}/{jar.name}")
            package.write(ROOT / "docs/testing/CANDIDATE.md", f"{FOLDER}/README.md")
            for filename, arguments in LAUNCHERS.items():
                package.writestr(f"{FOLDER}/{filename}", launcher(arguments))
        with ZipFile(archive) as package:
            expected = [f"{FOLDER}/{file}" for file in (jar.name, "README.md", *LAUNCHERS)]
            if sorted(package.namelist()) != sorted(expected) or package.testzip() is not None:
                raise RuntimeError("Unexpected files or invalid ZIP checksum")
            package.extractall(root / "校园 测试")
        verify(root / "校园 测试" / FOLDER, java)
        digest = hashlib.sha256(archive.read_bytes()).hexdigest()
        shutil.copyfile(archive, TARGET / archive.name)
        (TARGET / f"{archive.name}.sha256").write_bytes(f"{digest}  {archive.name}\n".encode("ascii"))
        print(f"{digest}  {archive.name}")


if __name__ == "__main__":
    main()
