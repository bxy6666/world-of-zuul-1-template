# 个人软件过程记录

每个版本的任务估算在 Issue 中记录，PR 保留差异与验收结果。个人工时按实际开始、结束和中断计算，工具运行耗时单列，未记录的值不得按零统计。日期使用北京时间。

## 首日任务表

| 版本 | 任务 | 估算（分钟） | 本人净工时 | 检查依据 |
| --- | --- | ---: | --- | --- |
| V01 | 初始化、实测和记录 | 45 | 待本人核实 | [运行记录](../testing/BASELINE.md) |
| V02 | 结构与需求分析 | 65 | 待本人核实 | 核对原始 Java 源文件和图表 |
| V03 | 构建与基线回归 | 60 | 待本人核实 | Wrapper 与 Surefire 报告 |
| V04 | 源码标注与 CI | 75 | 待本人核实 | 文档生成与远端检查 |

## 2026-12-14 开发记录

- V01 发现原有 JAVA_HOME 路径缺少编译器。使用进程级 JDK 指定编译器，保留系统默认 Java 17 运行时。八条输入完整执行，退出码为 0。
- 工具辅助范围包括源码整理、文档草拟、自动化运行、截图及 GitHub 发布。个人学习体会和本人净工时不从 Git 时间戳推算。
- V02 对照 Game.createRooms 核对五个节点和八个有向出口。对比条件分派、枚举与命令注册表，选定注册表作为后续方案。两张图完成渲染检查。
- V03 迁移六个原始源文件，Git 显示 100% 相同。首次 Wrapper 构建 9.041 秒，18 项测试全过。另用 Java 17 执行打包产物，八条输入与 V01 一致。
- V04 完成源码标注、Javadoc 验证及 Java 17 构建检查。[首日规模、审查与问题复验](DAY01.md)

## 2026-12-15 开发记录

V05 在测试中注册 echo，验证识别、执行和帮助共用同一注册表。首次校验发现两个新命令缺少构造方法注释，补齐后 26 项测试和严格 Javadoc 均通过。开发过程使用 Codex 辅助编写、测试、审查、截图和推送。个人净工时与个人学习总结待本人核实。

V06 复现首日分析中的输入结束问题，改用可注入的 Reader 读取。空流和最后一行没有换行符的脚本均正常结束。37 项测试通过，额外方向参数会被明确拒绝。

[V06 首轮 PR 检查](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/49447919706)在 Java 17 生成 Javadoc 时失败。Command 和 GameState 的紧凑构造器缺少四项参数说明，本机 JDK 25 未报告。保留两端严格校验选项，补齐参数注释后复验。

V07 迁移[校园地图](../design/MAP.md)并验证只读出口。52 项测试通过。加入带依赖的 Java 17 可执行包，CI 逐行比较原始脚本输出，忽略行尾空白。

V08 通过 64 项测试。Java 17 独立启动三次，Lin 从正门经实验室进入办公室，重新打开后仍在办公室，Zhou 从正门开始。数据库只出现 Lin 的 office 记录。写入失败时保持原位，旧房间缺失时拒绝加载，避免覆盖历史数据。

V09 双端移动与服务器重启恢复实测通过。68 项自动化测试通过。[第二日工作量、规模与评审](DAY02.md)

## 记录方法

- 耗时按“日期、版本、活动、开始、结束、中断分钟、净分钟”记录，估算偏差按（实际减估算）除以估算计算。
- 缺陷按“版本、现象、复现、引入阶段、发现阶段、原因、修复、验证、实际处理时间”追踪。环境问题单列，避免混入产品缺陷密度。
- 规模用 `git diff --numstat -M 前一标签 当前标签 -- src` 汇总，分别说明移动、新增和删除。代码行变化不等同于功能数量。
- 每版自审检查是否满足任务、是否有回归测试或等效证据、注释是否匹配行为、是否误带隐私信息。个人复盘由本人结合具体决策补充。

## 2026-12-16 开发记录

| 版本 | 对应检查点 | 预计分钟 | src 新增行 / 删除行 | 通过测试 | 代码提交 |
| --- | --- | ---: | ---: | ---: | --- |
| V10 | P09 | 45 | 238 / 9 | 78 | [34e29e3](https://github.com/bxy6666/world-of-zuul-1-template/commit/34e29e3) |
| V11 | P10、P11 | 95 | 456 / 69 | 89 | [ef7f97a](https://github.com/bxy6666/world-of-zuul-1-template/commit/ef7f97a) |
| V12 | P12 | 115 | 780 / 43 | 109 | [8745e03](https://github.com/bxy6666/world-of-zuul-1-template/commit/8745e03) |

各行按相邻版本的 `git diff --shortstat` 统计 src 下的代码、资源与测试。测试数为该版本全套用例数。个人实际工时及修复时长待本人核实。使用 Codex 辅助编码、测试、截图和提交。

V11 在本机 Java 17 启动打包产物时发现默认随机算法不可用。改用 java.util.Random 后，重启游戏仍能从传送落点依次退回酒吧和正门。V12 以两个桌面客户端核对位置，复验超重拒绝、全部丢弃和饼干消耗。[版本、Issue 和 PR](../../README.md#版本演进) · [操作截图](../screenshots/README.md)

## 2026-12-17 开发记录

| 版本 | 检查点 | 预计分钟 | src 新增行 / 删除行 | 通过测试 | 代码提交 |
| --- | --- | ---: | ---: | ---: | --- |
| V13 | P13 | 85 | 627 / 169 | 112 | [7a2fbc2](https://github.com/bxy6666/world-of-zuul-1-template/commit/7a2fbc2) |
| V14 | P14 | 75 | 285 / 12 | 118 | [55d432f](https://github.com/bxy6666/world-of-zuul-1-template/commit/55d432f) |
| V15 | P15 | 110 | 381 / 4 | 128 | [ef0c7c0](https://github.com/bxy6666/world-of-zuul-1-template/commit/ef0c7c0) |
| V16 | P16 | 100 | 494 / 32 | 138 | [ff2602b](https://github.com/bxy6666/world-of-zuul-1-template/commit/ff2602b) |

规模按相邻版本的 `git diff --shortstat` 统计 src 下的生产代码、测试和资源。每行的测试数为该版本完整测试集。个人实际工时及修复时间待本人核实。使用 Codex 辅助编码、测试、审查和截图。

Java 17 桌面验收在物资不足时先尝试了一次维修，随后返回仓库和活动中心取件。重启服务器后在配电室续玩，26 步通关。两进程控制台用例跳过了首次试修，读取手动存档后以 24 步通关。两条路线均访问 11 处地点，另有测试覆盖经过传送室的 12 处全探索路线。游戏内计时来自自动操作，不计入个人开发工时。

[验收输入](../testing/night-before.txt) · [重启后输入](../testing/night-after.txt) · [操作截图](../screenshots/README.md) · [版本与合并记录](../../README.md#版本演进)

## 2026-12-18 开发记录

| 版本 / 检查点 | 预计分钟 | src 新增行 / 删除行 | 全套通过 | R07 设计改进 | R05 源码标注 | PR |
| --- | ---: | ---: | ---: | --- | --- | --- |
| V17 / P17 | 100 | 503 / 49 | 143 | [a3d1dbb](https://github.com/bxy6666/world-of-zuul-1-template/commit/a3d1dbb) | [ab19f4f](https://github.com/bxy6666/world-of-zuul-1-template/commit/ab19f4f) | [#40](https://github.com/bxy6666/world-of-zuul-1-template/pull/40) |
| V18 / P18 | 85 | 536 / 27 | 159 | [e7ad9a6](https://github.com/bxy6666/world-of-zuul-1-template/commit/e7ad9a6) | [1513bbd](https://github.com/bxy6666/world-of-zuul-1-template/commit/1513bbd) | [#42](https://github.com/bxy6666/world-of-zuul-1-template/pull/42) |
| V19 / P19 | 125 | 947 / 86 | 183 | [a8f3d6f](https://github.com/bxy6666/world-of-zuul-1-template/commit/a8f3d6f) | [c79c1a5](https://github.com/bxy6666/world-of-zuul-1-template/commit/c79c1a5) | [#45](https://github.com/bxy6666/world-of-zuul-1-template/pull/45) |
| V20 / P20 | 130 | 1086 / 17 | 194 | [b3eed3c](https://github.com/bxy6666/world-of-zuul-1-template/commit/b3eed3c) | [dd10db6](https://github.com/bxy6666/world-of-zuul-1-template/commit/dd10db6) | [#48](https://github.com/bxy6666/world-of-zuul-1-template/pull/48) |

代码变化取各版本相对前一稳定点的 `git diff --shortstat`，范围为 src。四版均通过严格 Javadoc 检查。使用 Codex 辅助编码、测试、审查、截图与提交。估算来自各版 Issue，个人实际投入与修复用时未记录。程序运行计时只反映自动化路线。

| 缺陷 | 发现阶段与原因 | 修复与复验 |
| --- | --- | --- |
| [#44](https://github.com/bxy6666/world-of-zuul-1-template/issues/44) | V19 桌面评审发现单槽异常被用作全局禁用条件 | [47cbf0a](https://github.com/bxy6666/world-of-zuul-1-template/commit/47cbf0a) 区分数据库不可用与单档损坏。令三号档引用无效房间，另两档仍可用，改为 16 号字并读回一号档成功。 |
| [#46](https://github.com/bxy6666/world-of-zuul-1-template/issues/46) | V20 恢复验收发现缺少背包的新版进度被当作纯历史旧档 | [2a9f0ca](https://github.com/bxy6666/world-of-zuul-1-template/commit/2a9f0ca) 保留已有剧情和旅程的异常数据。先复现原断言失败，再核对拒绝恢复后原 JSON 逐字未变，纯历史档仍可升级。 |

[双端操作与结果](../testing/DAY05.md) · [关键截图](../screenshots/README.md) · [版本和任务](../../README.md#版本演进)
