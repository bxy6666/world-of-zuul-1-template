"""Rebuild the PSP history through a tagged checkpoint from a full local checkout."""

import argparse
import csv
from datetime import datetime, timedelta, timezone
import io
from pathlib import Path
import re
import subprocess
import sys

BASE = "9c688399fe804257567817fe9840b65fcbd81d23"
BASELINE = "v0.9.0"
RELEASE = "v1.0.0"
CHECKPOINTS = {BASELINE: 24, "v1.0.0-rc.2": 26, "v1.0.0-rc.3": 27, RELEASE: 28}
BEIJING = timezone(timedelta(hours=8))
REMOTE = "https://github.com/bxy6666/world-of-zuul-1-template"


def git(*args):
    """Read commit objects and tracked evidence, even if the working tree changed."""
    return subprocess.check_output(["git", *args], encoding="utf-8").strip()


def check(ok, reason):
    if not ok:
        raise ValueError(reason)


def day(timestamp):
    return datetime.fromtimestamp(int(timestamp), BEIJING).date().isoformat()


def records(end):
    """Read the frozen PSP tables. Their column layouts changed after V04, V09 and V16."""
    result = {}
    for filename in ("README.md", "DAY02.md"):
        text = git("show", f"{end}:docs/psp/{filename}")
        for line in text.splitlines():
            if not re.match(r"^\| V\d\d(?: / P\d\d)? \|", line):
                continue
            cells = [cell.strip() for cell in line.strip("|").split("|")]
            number = int(cells[0][1:3])
            check(number not in result, f"重复的版本行 V{number:02}")
            result[number] = cells
    check(set(result) == set(range(1, CHECKPOINTS[end] + 1)), "缺少版本记录或表格格式已改变")
    return result


def source_delta(parent, commit):
    """Count a move at the boundary where it happened, before later rewrites."""
    stats = git("diff", "--numstat", "-M", parent, commit, "--", "src")
    added = removed = 0
    for line in stats.splitlines():
        plus, minus, path = line.split("\t", 2)
        check(plus.isdigit() and minus.isdigit(), f"src 包含非文本文件 {path}")
        added += int(plus)
        removed += int(minus)
    return added, removed


def tests_at_first_checkpoint():
    """V03 has an explicit count. V04 reran the same test sources."""
    first = git("show", f"{BASELINE}:docs/psp/DAY01.md")
    match = re.search(r"^\| V03 .*?(\d+) 项测试通过", first, re.MULTILINE)
    unchanged = not git("diff", "--name-only", "v0.1.0-dev.3", "v0.1.0", "--", "src/test")
    check(match and unchanged and re.search(r"^\| V04 .*再次执行全部测试", first, re.MULTILINE),
          "缺少首日测试证据")
    return int(match[1])


def summarize(end):
    expected = CHECKPOINTS[end]
    span = f"{BASE}..{end}"
    check(git("rev-parse", "--is-shallow-repository") == "false",
          "请使用完整克隆并获取标签。浅克隆缺少主线和分支历史。")
    check(not git("rev-parse", "--show-prefix"), "请在仓库根目录运行")
    tags = git("for-each-ref", "--format=%(*objectname) %(refname:short)",
               "refs/tags/v0.*", "refs/tags/v1.0.0-rc.*", f"refs/tags/{RELEASE}")
    versions = {line.split()[0] for line in tags.splitlines() if len(line.split()) == 2}
    log = git("log", "--first-parent", "--reverse", "--format=%H %ct %P", span)
    mainline = [line.split() for line in log.splitlines()]
    check(mainline and mainline[0][2] == BASE, "未找到模板与主线的连续历史")
    check(len(versions.intersection(row[0] for row in mainline)) == expected,
          f"V01–V{expected} 附注标签不完整，请先执行 git fetch --tags")
    entries = records(end)
    first_tests = tests_at_first_checkpoint()
    by_date = {}
    evidence = []
    number = 0
    for sha, timestamp, parent, *other in mainline:
        date = day(timestamp)
        row = by_date.setdefault(date, dict(date=date, first=number + 1, last=number,
            items=0, merges=0, workflow_merges=0, added=0, deleted=0, estimate_min=0,
            tests=None, review_pairs=None, revision=""))
        row["revision"] = sha[:7]
        row["merges"] += bool(other)
        plus, minus = source_delta(parent, sha)
        row["added"] += plus
        row["deleted"] += minus
        if sha not in versions:
            row["workflow_merges"] += bool(other)
            continue
        number += 1
        check(len(other) == 1, f"V{number:02} 缺少双亲合并")
        cells = entries[number]
        row["last"] = number
        row["estimate_min"] += int(cells[2 if number <= 4 or 10 <= number <= 16 else 1])
        if number == 4:
            row["tests"] = first_tests
        elif number > 4:
            row["tests"] = int(cells[4 if number <= 16 else 3])
        if number >= 17:
            # Only count the two distinct changes explicitly identified by each PSP entry.
            refs = [re.search(r"/commit/([0-9a-f]+)", cell)[1] for cell in cells[4:6]]
            changed = git("rev-list", "--no-merges", f"{parent}..{sha}", "--", "src/main/java")
            matches = [[obj for obj in changed.splitlines() if obj.startswith(ref)] for ref in refs]
            check(all(len(m) == 1 for m in matches) and matches[0] != matches[1],
                  f"V{number} 的设计与标注记录未指向本版两次独立的 Java 修改")
            row["review_pairs"] = (row["review_pairs"] or 0) + 1
            evidence.append((number, matches[0][0], matches[1][0]))
    # Include commits from merged workflow branches and direct changes on master.
    for stamp in git("log", "--no-merges", "--format=%ct", span, "--", ".").splitlines():
        by_date[day(stamp)]["items"] += 1
    rows = list(by_date.values())
    check(number == expected and len(rows) == (6 if end == BASELINE else 7) and len(evidence) == expected - 16, "验收点或专项记录数不符")
    check(sum(r["merges"] for r in rows) == int(git("rev-list", "--count", "--merges", span)),
          "检测到嵌套合并，请复核主线统计")
    added, removed = source_delta(BASE, end)
    check(sum(r["added"] - r["deleted"] for r in rows) == added - removed, "净增行数不一致")
    return rows, evidence


def markdown(rows, evidence, end):
    def total(field):
        return sum(r[field] or 0 for r in rows)

    lines = [
        f"# 工程记录 · V01–V{CHECKPOINTS[end]}", "",
        f"从完整克隆的根目录执行 `python scripts/psp_history.py --through {end}` 可复算下表。"
        "加 `--format csv --output target/psp.csv` 可导出数据。", "",
        "| 北京日期 | 版本 | 分项 | 合并（其中未打标签） | src 增 / 删 | 估算分钟 | 全套通过 | 专项配对 | 日末主线 |",
        "| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |",
    ]
    for r in rows:
        lines.append(
            "| {date} | V{first:02}–V{last:02} | {items} | {merges}（{workflow_merges}） | "
            "{added} / {deleted} | {estimate_min} | {tests} | {pairs} | "
            "[{revision}]({repo}/commit/{revision}) |".format(
                **r, pairs=r["review_pairs"] or "—", repo=REMOTE))
    lines += [
        f"| 合计 | V01–V{CHECKPOINTS[end]} | {total('items')} | {total('merges')}（{total('workflow_merges')}） | "
        f"{total('added')} / {total('deleted')} | {total('estimate_min')} | "
        f"末版 {rows[-1]['tests']} | {len(evidence)} | — |", "",
        "## 各日最后一次完整回归的测试数", "",
        "```mermaid", "xychart-beta",
        "    x-axis [" + ", ".join('"' + r['date'][5:].replace("-", "/") + '"' for r in rows) + "]",
        f"    y-axis \"通过用例数\" 0 --> {max(r['tests'] for r in rows) + 10}",
        "    bar [" + ", ".join(str(r['tests']) for r in rows) + "]",
        "```", "", "## 统计口径", "",
        f"- 范围为 `9c68839..{end}`。按提交时间换算到北京时间，分项只统计发生文件变化的非合并提交。"
        "合并列括号内列出未打版本标签的合并，包含流程调整和复查，已计入总数。12 月 17、18 日的版本标签之后仍有流程调整，"
        "按当天最后一次主线提交截止。",
        "- 对每次主线变更与第一父提交执行 `git diff -M --numstat`，累计 src 下的生产代码、资源和测试。"
        "V03 原样迁移六个文件计零行。跨版本重复编辑会再次计入，文档和构建产物不计。"
        f"全期净增 {total('added') - total('deleted')} 行。",
        f"- 估算与各版回归结果取自 {end} 时的[版本记录](README.md)和[第二日表](DAY02.md)。"
        "[首日](DAY01.md)以 V03 的 18 项为依据，V04 测试源码未变并复跑全套。每日列出日末版本的套件数。"
        "本人净工时与修复时长缺少原始记录，未用提交间隔或运行时长推算。", "",
        "## 设计与标注专项", "",
        "V17 起逐版检查两个记录是否指向本版不同的生产 Java 源码提交。下表提供人工复核入口。"
        "早期版本未执行该项配对规则，表中以破折号表示。", "",
        "| 版本 | R07 设计改进 | R05 源码标注 |", "| --- | --- | --- |",
    ]
    for number, design, comments in evidence:
        lines.append(f"| V{number} | [{design[:7]}]({REMOTE}/commit/{design}) | "
                     f"[{comments[:7]}]({REMOTE}/commit/{comments}) |")
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--format", choices=("md", "csv"), default="md")
    parser.add_argument("--output", type=Path, help="UTF-8 output file, defaults to stdout")
    parser.add_argument("--through", choices=CHECKPOINTS, default=RELEASE, help="Last annotated checkpoint")
    args = parser.parse_args()
    rows, evidence = summarize(args.through)
    if args.format == "csv":
        buffer = io.StringIO()
        writer = csv.DictWriter(buffer, fieldnames=rows[0].keys(), lineterminator="\n")
        writer.writeheader()
        writer.writerows(rows)
        text = buffer.getvalue()
    else:
        text = markdown(rows, evidence, args.through)
    if args.output:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_bytes(text.encode("utf-8"))
    else:
        sys.stdout.buffer.write(text.encode("utf-8"))


if __name__ == "__main__":
    try:
        main()
    except (ValueError, subprocess.CalledProcessError) as exc:
        raise SystemExit(f"统计中止，{exc}") from exc
