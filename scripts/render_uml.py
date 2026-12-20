"""Render the project's PlantUML sources with a verified, local PlantUML distribution."""
import argparse
import hashlib
from pathlib import Path
import shutil
import struct
import subprocess
import tempfile
from xml.etree import ElementTree as XML

DIAGRAMS = Path(__file__).resolve().parents[1] / "docs/design/uml"
SHA256 = "71972b58fe9208a78bbed614c806042b8404ca5f24022581d986bd9a1cc9463e"


def render(jar, output, check):
    if hashlib.sha256(jar.read_bytes()).hexdigest() != SHA256:
        raise SystemExit("Expected the official PlantUML 1.2026.10 JAR. See docs/design/uml/README.md")
    sources = sorted(DIAGRAMS.glob("*.puml"))
    if not sources:
        raise SystemExit("Missing UML sources")
    args = ["java", "-Djava.awt.headless=true", "-DPLANTUML_LIMIT_SIZE=8192",
            "-jar", str(jar.resolve()), "-charset", "UTF-8", "-nometadata", "-failfast2"]
    with tempfile.TemporaryDirectory() as scratch:
        work = Path(scratch)
        shutil.copyfile(DIAGRAMS / "theme.iuml", work / "theme.iuml")
        for source in sources:
            shutil.copyfile(source, work / source.name)
        names = [p.name for p in sources]
        subprocess.run(args + ["-tsvg", *names], cwd=work, check=True)
        if output:
            output.mkdir(parents=True, exist_ok=True)
            # Raster output uses the same diagram layout at 4x resolution.
            with (work / "theme.iuml").open("a", encoding="utf-8") as style:
                style.write("skinparam dpi 384\n")
            subprocess.run(args + ["-tpng", *names], cwd=work, check=True)
        for source in sources:
            vector = source.with_suffix(".svg")
            data = (work / vector.name).read_bytes()
            root = XML.fromstring(data)
            labels = [node for node in root.iter() if node.tag.endswith("}text")]
            if not labels or b"is ignored" in data or b"Syntax Error" in data or b"\xef\xbf\xbd" in data:
                raise SystemExit(f"Invalid rendering for {source.name}")
            if check:
                if not vector.exists() or vector.read_bytes() != data:
                    raise SystemExit(f"SVG differs for {source.name}. Check fonts, Java and Graphviz versions.")
            else:
                vector.write_bytes(data)
            detail = ""
            if output:
                png = (work / vector.name).with_suffix(".png")
                width, height = struct.unpack(">II", png.read_bytes()[16:24])
                detail = f", PNG {width}x{height}"
                shutil.copyfile(png, output / png.name)
            print(f"{source.stem}: SVG {root.get('viewBox')}, {len(labels)} labels{detail}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path)
    parser.add_argument("--png", type=Path, help="Also export report images to this directory")
    parser.add_argument("--check", action="store_true", help="Compare SVGs without overwriting them")
    options = parser.parse_args()
    render(options.jar, options.png, options.check)
