"""Run from the project root after Maven has generated the JaCoCo XML report."""

from pathlib import Path
import sys
import xml.etree.ElementTree as ET

REPORT = Path("target/site/jacoco/jacoco.xml")
SOURCES = Path("src/main/java")
PACKAGE = "cn/edu/whut/sept/zuul"


def files(names):
    return {f"{PACKAGE}/{name}.java" for name in names.split()}


CORE = files("""
    BackCommand CampusMap Command CommandRegistry CommandResult GameCommand GameEngine
    GameState GoCommand HelpCommand Inventory InventoryCommands Item Journey LookCommand
    Parser Player PuzzleCommands QuitCommand Room Score SessionAction Story
""")
BUSINESS = CORE | files("GameSnapshot InventoryView ManualSlot PositionStore SaveSchema SaveView")


def read_report():
    """Count each source line once, including code from nested classes on that line."""
    counts = {}
    for package in ET.parse(REPORT).iter("package"):
        for source in package.findall("sourcefile"):
            name = f"{package.attrib['name']}/{source.attrib['name']}".lstrip("/")
            if name in counts:
                raise ValueError(f"Duplicate JaCoCo source: {name}")
            hits = lines = taken = branches = 0
            for line in source.findall("line"):
                ci, mi, cb, mb = (int(line.attrib[key]) for key in ("ci", "mi", "cb", "mb"))
                if min(ci, mi, cb, mb) < 0:
                    raise ValueError(f"Negative counter in {name}")
                hits += ci > 0
                lines += ci + mi > 0
                taken += cb
                branches += cb + mb
            counts[name] = hits, lines, taken, branches

    # Missing adapters would also inflate the project-wide numbers.
    expected = {p.relative_to(SOURCES).as_posix() for p in SOURCES.rglob("*.java")
                if p.name not in {"package-info.java", "module-info.java"}}
    if not expected:
        raise ValueError(f"No Java sources under {SOURCES}")
    executable = {name for name, (_, lines, _, _) in counts.items() if lines}
    # GameCommand declares an abstract method only. ManualSlot has executable nested code.
    missing = (expected | BUSINESS) - files("GameCommand") - executable
    if missing:
        raise ValueError("Missing executable lines for: " + ", ".join(sorted(missing)))
    return counts


def metric(label, covered, total, threshold):
    """Compare integers before rounding percentages for display."""
    if not total:
        raise ValueError(f"No data for {label}")
    passed = threshold is None or covered * 100 >= threshold * total
    rule = "informational" if threshold is None else f">= {threshold}% {'PASS' if passed else 'FAIL'}"
    print(f"{label:<20} {covered:5}/{total:<5} {100 * covered / total:6.2f}%  {rule}")
    return passed


def main():
    counts = read_report()
    passed = True
    for scope, names, line_min, branch_min in (
        ("Core", CORE, 90, 80),
        ("Business", BUSINESS, 80, None),
        ("Project", counts.keys(), None, None),
    ):
        totals = zip(*(counts[name] for name in names if name in counts))
        hits, lines, taken, branches = map(sum, totals)
        passed &= metric(scope + " lines", hits, lines, line_min)
        passed &= metric(scope + " branches", taken, branches, branch_min)
    return 0 if passed else 1


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, ET.ParseError, ValueError, KeyError) as error:
        sys.exit(f"Coverage check failed: {error}")
