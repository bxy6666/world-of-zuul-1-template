# 个人软件过程记录

各项更新的初始估算见 Issue，差异与验收结果见 PR。下表沿用开发时的原编号 V01–V28，所属主版本见[版本演进](../../CHANGELOG.md#版本演进)。日期使用北京时间。个人工时只依据实际记录计算，工具运行耗时单列。

七日数据以 [v1.0.0 首发标签](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0)为界。12 月 21 日的[桌面优化](#2026-12-21-桌面优化)归入同一主版本并单列复验。复算时使用原始合并记录和十个主版本标签。`master` 与 `V10` 中各验收提交的对应关系见[合并记录](../MERGES.md#主分支与交付快照)。

[报告第 3 章](../../REPORT.md#chapter-3)按原任务估算的两倍重估开发工作量。首发前 28 项更新由 2 430 分钟调整为 4 860 分钟，桌面优化由 120 分钟调整为 240 分钟，合计 85 小时。下列历史表格保留各 Issue 的初始估算。整体实践投入周期回顾约为 10 天，逐次净工时未完整记录，详见[第 6.6 节](../../REPORT.md#sec-6-6)。

## 首日任务表

| 更新原编号 | 任务 | 估算（分钟） | 本人净工时 | 检查依据 |
| --- | --- | ---: | --- | --- |
| V01 | 初始化、实测和记录 | 45 | 待本人核实 | [运行记录](../testing/BASELINE.md) |
| V02 | 结构与需求分析 | 65 | 待本人核实 | 核对原始 Java 源文件和图表 |
| V03 | 构建与基线回归 | 60 | 待本人核实 | Wrapper 与 Surefire 报告 |
| V04 | 源码标注与 CI | 75 | 待本人核实 | 文档生成与远端检查 |

## 2026-12-14 开发记录

- V01 发现原有 JAVA_HOME 路径缺少编译器。使用进程级 JDK 指定编译器，保留系统默认 Java 17 运行时。八条输入完整执行，退出码为 0。
- 个人学习体会和本人净工时不从 Git 时间戳推算。
- V02 对照 Game.createRooms 核对五个节点和八个有向出口。对比条件分派、枚举与命令注册表，选定注册表作为后续方案。两张图完成渲染检查。
- V03 迁移六个原始源文件，Git 显示 100% 相同。首次 Wrapper 构建 9.041 秒，18 项测试全过。另用 Java 17 执行打包产物，八条输入与 V01 一致。
- V04 完成源码标注、Javadoc 验证及 Java 17 构建检查。[首日规模、审查与问题复验](DAY01.md)

## 2026-12-15 开发记录

V05 在测试中注册 echo，验证识别、执行和帮助共用同一注册表。首次校验发现两个新命令缺少构造方法注释，补齐后 26 项测试和严格 Javadoc 均通过。个人净工时与个人学习总结待本人核实。

V06 复现首日分析中的输入结束问题，改用可注入的 Reader 读取。空流和最后一行没有换行符的脚本均正常结束。37 项测试通过，额外方向参数会被明确拒绝。

[V06 首轮 PR 检查](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/49447919706)在 Java 17 生成 Javadoc 时失败。Command 和 GameState 的紧凑构造器缺少四项参数说明，本机 JDK 25 未报告。保留两端严格校验选项，补齐参数注释后复验。

V07 迁移[校园地图](../design/MAP.md)并验证只读出口。52 项测试通过。加入带依赖的 Java 17 可执行包，CI 逐行比较原始脚本输出，忽略行尾空白。

V08 通过 64 项测试。Java 17 独立启动三次，Lin 从正门经实验室进入办公室，重新打开后仍在办公室，Zhou 从正门开始。数据库只出现 Lin 的 office 记录。写入失败时保持原位，旧房间缺失时拒绝加载，避免覆盖历史数据。

V09 双端移动与服务器重启恢复实测通过。68 项自动化测试通过。[第二日工作量、规模与评审](DAY02.md)

## 记录方法

- 耗时按“日期、版本、活动、开始、结束、中断分钟、净分钟”记录，估算偏差按（实际减估算）除以估算计算。
- 缺陷按“版本、现象、复现、引入阶段、发现阶段、原因、修复、验证、实际处理时间”追踪。环境问题单列，避免混入产品缺陷密度。
- 规模用 `git diff --numstat -M 前一验收提交 当前验收提交 -- src` 汇总，分别说明移动、新增和删除。代码行变化不等同于功能数量。
- 每项更新自审检查是否满足任务、是否有回归测试或等效证据、注释是否匹配行为、是否误带隐私信息。个人复盘由本人结合具体决策补充。

## 2026-12-16 开发记录

| 更新原编号 | 对应检查点 | 预计分钟 | src 新增行 / 删除行 | 通过测试 | 代码提交 |
| --- | --- | ---: | ---: | ---: | --- |
| V10 | P09 | 45 | 238 / 9 | 78 | [34e29e3](https://github.com/bxy6666/world-of-zuul-1-template/commit/34e29e3) |
| V11 | P10、P11 | 95 | 456 / 69 | 89 | [ef7f97a](https://github.com/bxy6666/world-of-zuul-1-template/commit/ef7f97a) |
| V12 | P12 | 115 | 780 / 43 | 109 | [8745e03](https://github.com/bxy6666/world-of-zuul-1-template/commit/8745e03) |

各行按相邻验收提交的 `git diff --shortstat` 统计 src 下的代码、资源与测试。测试数为该次全套用例数。个人实际工时及修复时长待本人核实。

V11 在本机 Java 17 启动打包产物时发现默认随机算法不可用。改用 java.util.Random 后，重启游戏仍能从传送落点依次退回酒吧和正门。V12 以两个桌面客户端核对位置，复验超重拒绝、全部丢弃和饼干消耗。[版本、Issue 和 PR](../../CHANGELOG.md#版本演进) · [操作截图](../screenshots/README.md)

## 2026-12-17 开发记录

| 更新原编号 | 检查点 | 预计分钟 | src 新增行 / 删除行 | 通过测试 | 代码提交 |
| --- | --- | ---: | ---: | ---: | --- |
| V13 | P13 | 85 | 627 / 169 | 112 | [7a2fbc2](https://github.com/bxy6666/world-of-zuul-1-template/commit/7a2fbc2) |
| V14 | P14 | 75 | 285 / 12 | 118 | [55d432f](https://github.com/bxy6666/world-of-zuul-1-template/commit/55d432f) |
| V15 | P15 | 110 | 381 / 4 | 128 | [ef0c7c0](https://github.com/bxy6666/world-of-zuul-1-template/commit/ef0c7c0) |
| V16 | P16 | 100 | 494 / 32 | 138 | [ff2602b](https://github.com/bxy6666/world-of-zuul-1-template/commit/ff2602b) |

规模按相邻验收提交的 `git diff --shortstat` 统计 src 下的生产代码、测试和资源。每行的测试数为该次完整测试集。个人实际工时及修复时间待本人核实。

Java 17 桌面验收在物资不足时先尝试了一次维修，随后返回仓库和活动中心取件。重启服务器后在配电室续玩，26 步通关。两进程控制台用例跳过了首次试修，读取手动存档后以 24 步通关。两条路线均访问 11 处地点，另有测试覆盖经过传送室的 12 处全探索路线。游戏内计时来自自动操作，不计入个人开发工时。

[验收输入](../testing/night-before.txt) · [重启后输入](../testing/night-after.txt) · [操作截图](../screenshots/README.md) · [版本与合并记录](../../CHANGELOG.md#版本演进)

## 2026-12-18 开发记录

| 更新原编号 / 检查点 | 预计分钟 | src 新增行 / 删除行 | 全套通过 | R07 设计改进 | R05 源码标注 | PR |
| --- | ---: | ---: | ---: | --- | --- | --- |
| V17 / P17 | 100 | 503 / 49 | 143 | [a3d1dbb](https://github.com/bxy6666/world-of-zuul-1-template/commit/a3d1dbb) | [ab19f4f](https://github.com/bxy6666/world-of-zuul-1-template/commit/ab19f4f) | [#40](https://github.com/bxy6666/world-of-zuul-1-template/pull/40) |
| V18 / P18 | 85 | 536 / 27 | 159 | [e7ad9a6](https://github.com/bxy6666/world-of-zuul-1-template/commit/e7ad9a6) | [1513bbd](https://github.com/bxy6666/world-of-zuul-1-template/commit/1513bbd) | [#42](https://github.com/bxy6666/world-of-zuul-1-template/pull/42) |
| V19 / P19 | 125 | 947 / 86 | 183 | [a8f3d6f](https://github.com/bxy6666/world-of-zuul-1-template/commit/a8f3d6f) | [c79c1a5](https://github.com/bxy6666/world-of-zuul-1-template/commit/c79c1a5) | [#45](https://github.com/bxy6666/world-of-zuul-1-template/pull/45) |
| V20 / P20 | 130 | 1086 / 17 | 194 | [b3eed3c](https://github.com/bxy6666/world-of-zuul-1-template/commit/b3eed3c) | [dd10db6](https://github.com/bxy6666/world-of-zuul-1-template/commit/dd10db6) | [#48](https://github.com/bxy6666/world-of-zuul-1-template/pull/48) |

代码变化取各项更新相对前一验收点的 `git diff --shortstat`，范围为 src。四项更新均通过严格 Javadoc 检查。估算来自各项 Issue，个人实际投入与修复用时未记录。程序运行计时只反映自动化路线。

| 缺陷 | 发现阶段与原因 | 修复与复验 |
| --- | --- | --- |
| [#44](https://github.com/bxy6666/world-of-zuul-1-template/issues/44) | V19 桌面评审发现单槽异常被用作全局禁用条件 | [47cbf0a](https://github.com/bxy6666/world-of-zuul-1-template/commit/47cbf0a) 区分数据库不可用与单档损坏。令三号档引用无效房间，另两档仍可用，改为 16 号字并读回一号档成功。 |
| [#46](https://github.com/bxy6666/world-of-zuul-1-template/issues/46) | V20 恢复验收发现缺少背包的新版进度被当作纯历史旧档 | [2a9f0ca](https://github.com/bxy6666/world-of-zuul-1-template/commit/2a9f0ca) 保留已有剧情和旅程的异常数据。先复现原断言失败，再核对拒绝恢复后原 JSON 逐字未变，纯历史档仍可升级。 |

[双端操作与结果](../testing/DAY05.md) · [关键截图](../screenshots/README.md) · [版本和任务](../../CHANGELOG.md#版本演进)

## 2026-12-19 开发记录

| 更新原编号 / 检查点 | 预计分钟 | src 新增行 / 删除行 | 全套通过 | R07 设计改进 | R05 源码标注 | PR |
| --- | ---: | ---: | ---: | --- | --- | --- |
| V21 / P21 | 85 | 267 / 37 | 205 | [e9d428f](https://github.com/bxy6666/world-of-zuul-1-template/commit/e9d428f) | [22eb668](https://github.com/bxy6666/world-of-zuul-1-template/commit/22eb668) | [#53](https://github.com/bxy6666/world-of-zuul-1-template/pull/53) |
| V22 / P22 | 100 | 210 / 9 | 208 | [44cfecb](https://github.com/bxy6666/world-of-zuul-1-template/commit/44cfecb) | [17e693c](https://github.com/bxy6666/world-of-zuul-1-template/commit/17e693c) | [#56](https://github.com/bxy6666/world-of-zuul-1-template/pull/56) |
| V23 / P23 | 130 | 125 / 21 | 211 | [cf99b8b](https://github.com/bxy6666/world-of-zuul-1-template/commit/cf99b8b) | [6bba945](https://github.com/bxy6666/world-of-zuul-1-template/commit/6bba945) | [#59](https://github.com/bxy6666/world-of-zuul-1-template/pull/59) |
| V24 / P24 | 110 | 147 / 20 | 224 | [1cb32a9](https://github.com/bxy6666/world-of-zuul-1-template/commit/1cb32a9) | [b080877](https://github.com/bxy6666/world-of-zuul-1-template/commit/b080877) | [#63](https://github.com/bxy6666/world-of-zuul-1-template/pull/63) |

四个任务的估算合计 425 分钟。个人实际投入及修复用时未记录，暂不计算工时偏差。规模取相邻验收点间的 `git diff --numstat`，仅计 src 下的生产代码、测试和资源。V21 的起点是 `9464427`。表内测试数为各次完整套件，较 V20 的 194 项净增 30 项。四项更新都通过严格 Javadoc 检查。

| 记录 | 首次发现与原因 | 修改与回归结果 |
| --- | --- | --- |
| [#52](https://github.com/bxy6666/world-of-zuul-1-template/issues/52) | V21 地图边界测试中，10 项有 2 项断言失败、2 项错误。可达性遍历遗漏传送落点，探索分母随当前位置缩小。 | [007ce8a](https://github.com/bxy6666/world-of-zuul-1-template/commit/007ce8a)、[e9d428f](https://github.com/bxy6666/world-of-zuul-1-template/commit/e9d428f) 遍历传送候选并保留起始地图总数。单向路尽头的 2/1 改为 2/3，反向孤岛仍会被识别。 |
| [#55](https://github.com/bxy6666/world-of-zuul-1-template/issues/55) | V22 跨进程测试中，损坏的二号档被再次保存，原位置 lab 变成 outside。 | [44cfecb](https://github.com/bxy6666/world-of-zuul-1-template/commit/44cfecb) 把检查和覆盖放在同一事务。复验二号档原文、位置和时间戳不变，三号档仍可写入。 |
| [#58](https://github.com/bxy6666/world-of-zuul-1-template/issues/58) | V23 首次 Max/High 检查报告 1 条夜景重绘告警。每帧重建随机源，工具告警本身不足以证明画面有误。 | [cf99b8b](https://github.com/bxy6666/world-of-zuul-1-template/commit/cf99b8b) 复用生成器并在重绘时重置种子，缩放后还原画面的像素测试通过。高优先级告警降至 0。 |
| [#61](https://github.com/bxy6666/world-of-zuul-1-template/issues/61) | V24 实机撤销选中后，门禁卡的单件操作仍然有效。 | [b0b0087](https://github.com/bxy6666/world-of-zuul-1-template/commit/b0b0087) 两列都无选择时清除详情并禁用单件操作，同时检查跨列切换。 |
| [#62](https://github.com/bxy6666/world-of-zuul-1-template/issues/62) | V24 桌面与命令解析器对全角空格的判定不同，清空背包时没有弹出确认。 | [1cb32a9](https://github.com/bxy6666/world-of-zuul-1-template/commit/1cb32a9) 统一分词。输入 `drop　ALL` 后取消，物品与重量保持不变。 |

前两次回归发现的问题都涉及重建状态。后续测试需同时核对操作结果和应当保留的数据，例如地图分母、未选存档的时间戳与取消操作前的背包内容。

[实测与复验](../testing/DAY06.md) · [操作截图](../screenshots/README.md) · [分项提交及验证](../MERGES.md)

## 2026-12-20 开发记录

| 更新原编号 / 检查点 | 预计分钟 | src 新增行 / 删除行 | 全套通过 | R07 设计改进 | R05 源码标注 | 任务 |
| --- | ---: | ---: | ---: | --- | --- | --- |
| V25 / P25 | 80 | 133 / 30 | 227 | [964c400](https://github.com/bxy6666/world-of-zuul-1-template/commit/964c400) | [5395c30](https://github.com/bxy6666/world-of-zuul-1-template/commit/5395c30) | [#64](https://github.com/bxy6666/world-of-zuul-1-template/issues/64) |
| V26 / P26 | 90 | 162 / 9 | 233 | [27da648](https://github.com/bxy6666/world-of-zuul-1-template/commit/27da648) | [8051a39](https://github.com/bxy6666/world-of-zuul-1-template/commit/8051a39) | [#66](https://github.com/bxy6666/world-of-zuul-1-template/issues/66) |
| V27 / P27 | 180 | 314 / 25 | 253 | [6be4947](https://github.com/bxy6666/world-of-zuul-1-template/commit/6be4947) | [a6289b7](https://github.com/bxy6666/world-of-zuul-1-template/commit/a6289b7) | [#68](https://github.com/bxy6666/world-of-zuul-1-template/issues/68) |
| V28 / P28 | 35 | 35 / 3 | 255 | [cd54038](https://github.com/bxy6666/world-of-zuul-1-template/commit/cd54038) | [c29abf9](https://github.com/bxy6666/world-of-zuul-1-template/commit/c29abf9) | [#72](https://github.com/bxy6666/world-of-zuul-1-template/issues/72) |

估算来自任务创建时的工作量记录。个人实际工时、修复用时与估算偏差没有可核实的数据。

- **V25**　主题帮助与处理器绑定在同一个注册项。首轮严格 Javadoc 检查指出新增私有记录 Entry 的两个参数缺少说明。补齐标注后全套复测通过。实跑首页短路线，从管理办公室退回正门仍携带 120 g 物品，再从二号档恢复到办公室。
- **V26**　重启后先列档，自动档在管理办公室，手动档分别在正门和实验室，三号档为空。读二号档后自动档跟随切回实验室。独立破坏测试库的二号档，再查列表并核对原始值与时间戳。R07 的改动让列表查询不经过数字槽号解析。
- **V27**　启动参数先校验再执行。独立进程验证了错误参数不会创建存档，正常参数下的数据库故障能保留原始错误。全新克隆时 Git 直连超时，改用本机已有的系统代理后完成下载，并用 JDK 17 [复验三个入口](../testing/DAY07.md)。图纸复核时发现了时序图参数警告和条件文本误作链接的问题，纠正语法后重新渲染，并在脚本中阻止带有忽略参数警告的图进入输出。
- **V27 复查**　[PR #71](https://github.com/bxy6666/world-of-zuul-1-template/pull/71) 将严格 Javadoc 扩展到测试类和桌面验收程序，核对原版设计与实际改进。此次合并未单独打标签，src 增加 589 行、删除 7 行，计入当日汇总，未重复计入 V28 的分支改动。
- **V28**　发行版从 JAR 清单读取版本号。直接运行类文件时显示开发版，打包后显示 1.0.0。版本查询和错误参数均未创建存档。六个 Windows 入口分别启动成功。从 rc.3 在配电室保存的一号档继续，在正式版中走完 28 步取得三项成就。[提交与检查](https://github.com/bxy6666/world-of-zuul-1-template/pull/73)

### 如何复算

[前六日数据](HISTORY.md)以 `v0.9.0` 为界。在完整克隆的 `master` 根目录运行当前脚本，按 PR 识别 28 项更新，再用十个附注标签核对主版本终点。`--through` 可指定任一主版本。原有参数 `v1.0.0-rc.2` 和 `v1.0.0-rc.3` 分别定位 PR #67 和 #69 的历史快照，无需保留同名标签。

```powershell
python scripts/psp_history.py --through v1.0.0 --output target/psp-summary.md
python scripts/psp_history.py --through v1.0.0 --format csv --output target/psp.csv
```

从原 V17 起，每次核对 R07 与 R05 是否指向本次分支中不同的生产源码提交。脚本只检查引用、范围和改动路径，具体代码仍要查看链接中的差异。测试数取各日末次完整套件，不能将各次结果相加。

## 2026-12-21 桌面优化

[任务 #74](https://github.com/bxy6666/world-of-zuul-1-template/issues/74) · [PR #75](https://github.com/bxy6666/world-of-zuul-1-template/pull/75) · [分项提交](https://github.com/bxy6666/world-of-zuul-1-template/pull/75/commits) · [验收与复现步骤](../testing/V28-DESKTOP.md)

| 核对项 | 记录 |
| --- | --- |
| 版本与投入 | 并入 `v1.0.0`，原记录见 PR #75。任务估算 120 分钟，个人实际工时和中断时间未记录，无法计算估算偏差。 |
| R07 设计优化 | [b60b855](https://github.com/bxy6666/world-of-zuul-1-template/commit/b60b855) 由快照提供相邻出口和门禁信息，地图、罗盘和文字命令共用移动规则。 |
| R05 代码标注 | [acdfb4d](https://github.com/bxy6666/world-of-zuul-1-template/commit/acdfb4d) 说明原有命令入口、返回栈和桌面重绘的职责，核对参数和失败时的状态。 |
| 规模 | 以首发合并 [3459784](https://github.com/bxy6666/world-of-zuul-1-template/commit/3459784) 为基线，生产 Java 增 1,890 行、删 1,061 行，JUnit 增 120 行、删 2 行。`src` 共增 2,010 行、删 1,063 行，另有 15 张 JPEG。独立桌面验收程序在 `scripts` 下，增 185 行、删 5 行。 |
| 验收 | 本地 258 项 JUnit 全通过。复验命令、鼠标与快捷键的一致性，验证旧档、六个启动入口和主线通关。桌面验收程序另起 JVM，结果与 JaCoCo 分开记录。 |

### 复核办法

首发前有 137 次非合并提交、34 次合并，其中 28 次是版内更新，另外 6 次是流程调整和复查。复算上表时，用下列命令单独查看优化改动。第二个参数指向本轮最后一笔涉及 `src` 的提交，之后的文档与打包修改不改变这份统计。

```powershell
git diff --shortstat 3459784 acdfb4d -- src
git diff --shortstat 3459784 acdfb4d -- src/main/java
git diff --shortstat 3459784 acdfb4d -- src/test/java
git diff --shortstat 3459784 acdfb4d -- scripts/desktop/SoloProbe.java
```

实测发现相邻地点也可能出现在历史路线中。左键优先沿相邻出口前进，右键才在该地点预选回程。回归时分别检查位置、剩余历史和累计步数，避免只看图上的落点。对照首发手册还发现同一版本号下的包名容易混淆，优化包和解压目录均加入 `-desktop`，手册说明旧档迁移方法。
