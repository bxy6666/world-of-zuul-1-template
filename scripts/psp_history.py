"""Rebuild PSP records through a main version or historical candidate in a full clone."""

import argparse
import csv
from datetime import datetime, timedelta, timezone
import io
from pathlib import Path
import re
import subprocess
import sys

BASE = "9c688399fe804257567817fe9840b65fcbd81d23"
RELEASE = "v1.0.0"
# Each value is the last original update included in that milestone.
VERSIONS = {
    "v0.1.0": 4, "v0.2.0": 9, "v0.3.0": 12, "v0.4.0": 14, "v0.5.0": 16,
    "v0.6.0": 18, "v0.7.0": 19, "v0.8.0": 20, "v0.9.0": 24, RELEASE: 28,
}
# Retain the two historical CLI queries without requiring obsolete candidate tags.
CHECKPOINTS = {**VERSIONS, "v1.0.0-rc.2": 26, "v1.0.0-rc.3": 27}
UPDATE_PRS = (
    2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30, 32,
    40, 42, 45, 48, 53, 56, 59, 63, 65, 67, 69, 73,
)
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


def records():
    """Read the frozen PSP tables. Their column layouts changed after V04, V09 and V16."""
    result = {}
    for filename in ("README.md", "DAY02.md"):
        text = git("show", f"{RELEASE}:docs/psp/{filename}")
        for line in text.splitlines():
            if not re.match(r"^\| V\d\d(?: / P\d\d)? \|", line):
                continue
            cells = [cell.strip() for cell in line.strip("|").split("|")]
            number = int(cells[0][1:3])
            check(number not in result, f"重复的更新行 V{number:02}")
            result[number] = cells
    check(set(result) == set(range(1, len(UPDATE_PRS) + 1)), "缺少更新记录或表格格式已改变")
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


def tests_at_first_checkpoint(updates):
    """V03 has an explicit count. V04 reran the same test sources."""
    first = git("show", f"{RELEASE}:docs/psp/DAY01.md")
    match = re.search(r"^\| V03 .*?(\d+) 项测试通过", first, re.MULTILINE)
    unchanged = not git("diff", "--name-only", updates[2], updates[3], "--", "src/test")
    check(match and unchanged and re.search(r"^\| V04 .*再次执行全部测试", first, re.MULTILINE),
          "缺少首日测试证据")
    return int(match[1])


def release_history():
    """Resolve update boundaries from merged PRs, including both GitHub title formats."""
    log = git("log", "--first-parent", "--reverse", "--format=%H %ct %P%x09%s",
              f"{BASE}..refs/tags/{RELEASE}")
    mainline, updates = [], []
    for line in log.splitlines():
        metadata, subject = line.split("\t", 1)
        row = metadata.split()
        mainline.append(row)
        match = re.search(r"^Merge pull request #(\d+)\b|\(#(\d+)\)$", subject)
        if not match:
            continue
        pr = int(match[1] or match[2])
        if pr in UPDATE_PRS:
            check(len(row) == 4 and len(updates) < len(UPDATE_PRS)
                  and pr == UPDATE_PRS[len(updates)],
                  f"PR #{pr} 的合并顺序或父提交异常")
            updates.append(row[0])
    check(mainline and mainline[0][2] == BASE, "未找到模板与主线的连续历史")
    check(len(updates) == len(UPDATE_PRS) and updates[-1] == mainline[-1][0],
          "首发主线缺少版内更新或首发边界不符")
    tags = git("for-each-ref", "--format=%(refname:strip=2) %(*objectname)", "refs/tags")
    annotated = dict(line.split(" ", 1) for line in tags.splitlines() if " " in line)
    for name, last in VERSIONS.items():
        check(annotated.get(name) == updates[last - 1],
              f"{name} 缺失或未指向 PR #{UPDATE_PRS[last - 1]} 的合并提交，请核对附注标签")
    return mainline, updates


def summarize(end):
    expected = CHECKPOINTS[end]
    check(git("rev-parse", "--is-shallow-repository") == "false",
          "请使用完整克隆并获取标签。浅克隆缺少主线和分支历史。")
    check(not git("rev-parse", "--show-prefix"), "请在仓库根目录运行")
    mainline, updates = release_history()
    cutoff = updates[expected - 1]
    span = f"{BASE}..{cutoff}"
    entries = records()
    first_tests = tests_at_first_checkpoint(updates)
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
        if sha not in updates:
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
                  f"V{number} 的设计与标注记录未指向本次更新中两次独立的 Java 修改")
            row["review_pairs"] = (row["review_pairs"] or 0) + 1
            evidence.append((number, matches[0][0], matches[1][0]))
        if sha == cutoff:
            break
    # Include commits from merged workflow branches and direct changes on master.
    for stamp in git("log", "--no-merges", "--format=%ct", span, "--", ".").splitlines():
        by_date[day(stamp)]["items"] += 1
    rows = list(by_date.values())
    check(number == expected and len(evidence) == max(0, expected - 16),
          "验收点或专项记录数不符")
    check(sum(r["merges"] for r in rows) == int(git("rev-list", "--count", "--merges", span)),
          "检测到嵌套合并，请复核主线统计")
    added, removed = source_delta(BASE, cutoff)
    check(sum(r["added"] - r["deleted"] for r in rows) == added - removed, "净增行数不一致")
    return rows, evidence


def markdown(rows, evidence, end):
    def total(field):
        return sum(r[field] or 0 for r in rows)

    lines = [
        f"# 工程记录 · 截至 {end} 的 {CHECKPOINTS[end]} 项更新", "",
        f"从完整克隆的根目录执行 `python scripts/psp_history.py --through {end}` 可复算下表。"
        "加 `--format csv --output target/psp.csv` 可导出数据。", "",
        "| 北京日期 | 更新原编号 | 分项 | 合并（含流程与复查） | src 增 / 删 | 估算分钟 | 全套通过 | 专项配对 | 日末主线 |",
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
        f"- 从模板 `9c68839` 统计到 {end} 对应的合并提交 `{rows[-1]['revision']}`。按提交时间换算到北京时间，分项只统计发生文件变化的非合并提交。"
        "按原 PR 编号识别版内更新，按十个主版本标签核对阶段终点。合并列括号内是流程调整和复查，已计入总数。",
        "- 对每次主线变更与第一父提交执行 `git diff -M --numstat`，累计 src 下的生产代码、资源和测试。"
        "V03 原样迁移六个文件计零行。不同更新中重复编辑的行会分别计入，文档和构建产物不计。"
        f"全期净增 {total('added') - total('deleted')} 行。",
        f"- 初始估算与回归结果取自首发快照的[过程记录]({REMOTE}/blob/{RELEASE}/docs/psp/README.md)"
        f"和[第二日表]({REMOTE}/blob/{RELEASE}/docs/psp/DAY02.md)。"
        "首日以 V03 的 18 项为依据，V04 测试源码未变并复跑全套。每日列出统计范围内最后一次全套测试的通过数。"
        "本人净工时与修复时长缺少原始记录，未用提交间隔或运行时长推算。", "",
    ]
    if not evidence:
        return "\n".join(lines)
    lines += [
        "## 设计与标注专项", "",
        "从原编号 V17 起，核对每项更新中的两条记录是否指向不同的生产 Java 源码提交。下表提供人工复核入口。"
        "早期更新未执行该项配对规则，表中以破折号表示。", "",
        "| 更新原编号 | R07 设计改进 | R05 源码标注 |", "| --- | --- | --- |",
    ]
    for number, design, comments in evidence:
        lines.append(f"| V{number} | [{design[:7]}]({REMOTE}/commit/{design}) | "
                     f"[{comments[:7]}]({REMOTE}/commit/{comments}) |")
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--format", choices=("md", "csv"), default="md")
    parser.add_argument("--output", type=Path, help="UTF-8 output file, defaults to stdout")
    parser.add_argument("--through", choices=CHECKPOINTS, default=RELEASE, help="Main version or historical candidate to include")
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
