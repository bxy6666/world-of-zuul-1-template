# 工程记录 · 截至 v0.9.0 的 24 项更新

从完整克隆的根目录执行 `python scripts/psp_history.py --through v0.9.0` 可复算下表。加 `--format csv --output target/psp.csv` 可导出数据。

| 北京日期 | 更新原编号 | 分项 | 合并（含流程与复查） | src 增 / 删 | 估算分钟 | 全套通过 | 专项配对 | 日末主线 |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| 2026-12-14 | V01–V04 | 9 | 4（0） | 405 / 184 | 245 | 18 | — | [820aa29](https://github.com/bxy6666/world-of-zuul-1-template/commit/820aa29) |
| 2026-12-15 | V05–V09 | 12 | 5（0） | 2962 / 355 | 310 | 68 | — | [00abafe](https://github.com/bxy6666/world-of-zuul-1-template/commit/00abafe) |
| 2026-12-16 | V10–V12 | 4 | 3（0） | 1474 / 121 | 255 | 109 | — | [8096f52](https://github.com/bxy6666/world-of-zuul-1-template/commit/8096f52) |
| 2026-12-17 | V13–V16 | 14 | 8（4） | 1787 / 217 | 370 | 138 | — | [7191aa1](https://github.com/bxy6666/world-of-zuul-1-template/commit/7191aa1) |
| 2026-12-18 | V17–V20 | 32 | 5（1） | 3072 / 179 | 440 | 194 | 4 | [9464427](https://github.com/bxy6666/world-of-zuul-1-template/commit/9464427) |
| 2026-12-19 | V21–V24 | 25 | 4（0） | 749 / 87 | 425 | 224 | 4 | [72fab92](https://github.com/bxy6666/world-of-zuul-1-template/commit/72fab92) |
| 合计 | V01–V24 | 96 | 29（5） | 10449 / 1143 | 2045 | 末版 224 | 8 | — |

## 各日最后一次完整回归的测试数

```mermaid
xychart-beta
    x-axis ["12/14", "12/15", "12/16", "12/17", "12/18", "12/19"]
    y-axis "通过用例数" 0 --> 234
    bar [18, 68, 109, 138, 194, 224]
```

## 统计口径

- 从模板 `9c68839` 统计到 v0.9.0 对应的合并提交 `72fab92`。按提交时间换算到北京时间，分项只统计发生文件变化的非合并提交。按原 PR 编号识别版内更新，按十个主版本标签核对阶段终点。合并列括号内是流程调整和复查，已计入总数。
- 对每次主线变更与第一父提交执行 `git diff -M --numstat`，累计 src 下的生产代码、资源和测试。V03 原样迁移六个文件计零行。不同更新中重复编辑的行会分别计入，文档和构建产物不计。全期净增 9306 行。
- 初始估算与回归结果取自首发快照的[过程记录](https://github.com/bxy6666/world-of-zuul-1-template/blob/v1.0.0/docs/psp/README.md)和[第二日表](https://github.com/bxy6666/world-of-zuul-1-template/blob/v1.0.0/docs/psp/DAY02.md)。首日以 V03 的 18 项为依据，V04 测试源码未变并复跑全套。每日列出统计范围内最后一次全套测试的通过数。本人净工时与修复时长缺少原始记录，未用提交间隔或运行时长推算。

## 设计与标注专项

从原编号 V17 起，核对每项更新中的两条记录是否指向不同的生产 Java 源码提交。下表提供人工复核入口。早期更新未执行该项配对规则，表中以破折号表示。

| 更新原编号 | R07 设计改进 | R05 源码标注 |
| --- | --- | --- |
| V17 | [a3d1dbb](https://github.com/bxy6666/world-of-zuul-1-template/commit/a3d1dbbfa8ebcfffe366976de00bf589f2ccf721) | [ab19f4f](https://github.com/bxy6666/world-of-zuul-1-template/commit/ab19f4fe1abbbaa0bd2914d9e31977b37854dff0) |
| V18 | [e7ad9a6](https://github.com/bxy6666/world-of-zuul-1-template/commit/e7ad9a6b1a12c40c1d18ed8a489a8875b18cf019) | [1513bbd](https://github.com/bxy6666/world-of-zuul-1-template/commit/1513bbdbedca9f29abfdf6126c124fcaec0099b0) |
| V19 | [a8f3d6f](https://github.com/bxy6666/world-of-zuul-1-template/commit/a8f3d6fe9f9616c54f0521c38779878504af462b) | [c79c1a5](https://github.com/bxy6666/world-of-zuul-1-template/commit/c79c1a574827f05e7defa79e599664a9d7ebf6b6) |
| V20 | [b3eed3c](https://github.com/bxy6666/world-of-zuul-1-template/commit/b3eed3c32c2f2ba9f3e5dd5341337d3c5682f881) | [dd10db6](https://github.com/bxy6666/world-of-zuul-1-template/commit/dd10db634f621a5a876d8d2ef5e3c8acc3b6dbae) |
| V21 | [e9d428f](https://github.com/bxy6666/world-of-zuul-1-template/commit/e9d428ffb6b363f85d37d96dd72f568ba7b49f7c) | [22eb668](https://github.com/bxy6666/world-of-zuul-1-template/commit/22eb66863512772bc4666290e0c043ea2c799b13) |
| V22 | [44cfecb](https://github.com/bxy6666/world-of-zuul-1-template/commit/44cfecb116df55bee113e9d46449a42abd90bc3e) | [17e693c](https://github.com/bxy6666/world-of-zuul-1-template/commit/17e693cb3ae43fac832a3642d57f0c35a4ed69b9) |
| V23 | [cf99b8b](https://github.com/bxy6666/world-of-zuul-1-template/commit/cf99b8b46961da545f3229a7c9929ad76af92cd3) | [6bba945](https://github.com/bxy6666/world-of-zuul-1-template/commit/6bba945e5b99810652ac82792ffcf8339f4a7e2f) |
| V24 | [1cb32a9](https://github.com/bxy6666/world-of-zuul-1-template/commit/1cb32a9d604ae0c82d601746255cbc3d49ca64f9) | [b080877](https://github.com/bxy6666/world-of-zuul-1-template/commit/b0808778aa4333255737797eadc142a9a63ea320) |
