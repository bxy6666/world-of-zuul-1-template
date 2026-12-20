"""Build a portable candidate and smoke-test the extracted JAR in two JVMs."""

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
LAUNCHERS = {"play.cmd": "--solo", "demo.cmd": "--demo", "console.cmd": ""}


def launcher(arguments):
    """Keep data relative to the extracted game, including paths with spaces."""
    return (
        '@echo off\r\n'
        'setlocal\r\n'
        'pushd "%~dp0" || exit /b 1\r\n'
        'chcp 65001 >nul\r\n'
        f'java -Dfile.encoding=UTF-8 -jar "{NAME}.jar" {arguments}\r\n'
        'set "result=%errorlevel%"\r\n'
        'popd\r\n'
        'if not "%result%"=="0" (echo Check that Java 17 or newer is available. & pause)\r\n'
        'exit /b %result%\r\n'
    ).encode("ascii")


def verify(folder, java):
    """Compare a real save and restart against the desktop regression route."""
    command = [java, "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-jar", f"{NAME}.jar"]
    help_page = subprocess.run(command + ["--help"], cwd=folder, check=True, capture_output=True,
                               timeout=15).stdout.decode("utf-8")
    if not all(mode in help_page for mode in LAUNCHERS.values() if mode) or (folder / "data").exists():
        raise RuntimeError("Missing launch mode or unexpected save directory")
    (TARGET / "candidate-help.log").write_text(help_page, encoding="utf-8")
    for stage in ("before", "after"):
        script = (ROOT / "docs/testing" / f"desktop-{stage}.txt").read_bytes()
        if stage == "after":
            script = b"help save\nsave list\n" + script
        run = subprocess.run(
            command + ["--save", "Lin", "data/校园 进度.db"],
            cwd=folder, input=script, capture_output=True, check=True, timeout=30,
        )
        output = run.stdout.decode("utf-8")
        (TARGET / f"candidate-{stage}.log").write_text(output, encoding="utf-8")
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
        archive = root / f"{NAME}-candidate.zip"
        with ZipFile(archive, "w", compression=ZIP_DEFLATED) as package:
            package.write(jar, f"{NAME}/{jar.name}")
            package.write(ROOT / "docs/testing/CANDIDATE.md", f"{NAME}/README.md")
            for filename, arguments in LAUNCHERS.items():
                package.writestr(f"{NAME}/{filename}", launcher(arguments))
        with ZipFile(archive) as package:
            if package.testzip() is not None:
                raise RuntimeError("Invalid candidate ZIP")
            package.extractall(root / "校园 测试")
        verify(root / "校园 测试" / NAME, java)
        digest = hashlib.sha256(archive.read_bytes()).hexdigest()
        shutil.copyfile(archive, TARGET / archive.name)
        (TARGET / f"{archive.name}.sha256").write_bytes(f"{digest}  {archive.name}\n".encode("ascii"))
        print(f"{digest}  {archive.name}")


if __name__ == "__main__":
    main()
