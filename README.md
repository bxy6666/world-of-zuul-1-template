# World of Zuul · 校园迷踪

**[实训报告](REPORT.md)**　·　**[下载桌面版](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0-desktop.zip)**　·　[快速开始](#快速开始)　·　[三分钟演示](#三分钟演示)　·　[构建与测试](#构建与测试)　·　[版本演进](#版本演进)

深夜，校园突然停电。实验室的保险丝烧断了，备用零件却锁在地下仓库。你要从正门出发，穿过校园找齐维修物资，再根据实验笔记和馆藏记录解开数据中心的门禁。

软件工程实践一 · 代码规范与标注。本项目从 [World of Zuul 课程模板](https://github.com/bxy6666/world-of-zuul-1-template/tree/9c688399fe804257567817fe9840b65fcbd81d23) 的 5 个房间扩展到 12 个场景。文字版和 Swing 桌面版共用同一套 Java 引擎。在正门点击地图上的实验室，右侧记录会显示 `go south`。

[![校园正门夜景，地图右侧为房间近景和方向罗盘，底栏列出可用命令](docs/screenshots/V28-campus.jpg)](docs/screenshots/V28-campus.jpg)

## 实训任务与实现

| 课程要求 | 在游戏里做了什么 | 源码与验证 |
| --- | --- | --- |
| [阅读样例与 UML](REPORT.md#chapter-2) | 沿 `go south` 追踪六个类的调用，核对原地图的八条出口 | [原版运行](docs/testing/BASELINE.md) · [六类关系图](docs/design/uml/original-classes.svg) |
| [源码标注](REPORT.md#chapter-3) | 补充包、类、方法和参数说明，删去 `quit` 注释中多写的确认步骤 | [六类标注](https://github.com/bxy6666/world-of-zuul-1-template/commit/c9f8ede) · [编码约定](docs/CONVENTIONS.md) |
| [设计缺陷与重构](REPORT.md#chapter-4) | 拆开命令分派和输入循环，修正多词参数截断，载入地图时检查不可达房间 | [命令注册表](src/main/java/cn/edu/whut/sept/zuul/CommandRegistry.java) · [地图测试](src/test/java/cn/edu/whut/sept/zuul/CampusMapTest.java) |
| [五项功能扩展](#五项重点扩展) | 把物品、返回、玩家负重、桌面操作和存档串成一条停电调查路线 | [功能实现](REPORT.md#chapter-5) · [校园主线](REPORT.md#chapter-6) |
| [代码质量分析](REPORT.md#chapter-7) | 用同一组规则对比标注前后的告警，修复夜景重绘时反复创建随机数生成器的问题 | [告警与修复](REPORT.md#sec-7-4) · [缩放回归](src/test/java/cn/edu/whut/sept/zuul/CampusPanelTest.java) |
| [单元与系统测试](REPORT.md#chapter-8) | 检查超重 1 g、回退失败、坏档保护和跨进程续玩 | [JUnit 源码](src/test/java/cn/edu/whut/sept/zuul) · [桌面验收](docs/testing/V28-DESKTOP.md) |

**从一条 `look` 命令看重构**　在模板中只把 `look` 加进 `CommandWords`，帮助页就会列出它，输入后却只得到下一个提示符。原因是 `Game.processCommand()` 还缺一个分支。现在 [`LookCommand`](src/main/java/cn/edu/whut/sept/zuul/LookCommand.java) 负责观察，`CommandRegistry` 把名称、处理器和用法登记在一起。[注册测试](src/test/java/cn/edu/whut/sept/zuul/CommandRegistryTest.java) 用临时命令 `echo` 验证识别、执行、帮助同步生效。[查看三组对照实验](REPORT.md#sec-4-1) · [重构前后的类图](docs/design/uml/README.md)

## 快速开始

**直接运行游戏**　安装 Java 17 或更高版本，完整解压 `zuul-1.0.0-desktop.zip` 到可写目录。进入同名文件夹，Windows 双击 `play.cmd` 打开单人菜单，其他系统运行 `java -jar zuul-1.0.0.jar --solo`。想体验文字版可双击 `console.cmd`。从首发包升级前，请先退出游戏，按[存档与升级](docs/testing/CANDIDATE.md#存档与升级)备份并复制 `data`。

**选择源码**　桌面优化随 V28 更新，使用 [master](https://github.com/bxy6666/world-of-zuul-1-template/tree/master) 构建。发布页的 Source code 和 `v1.0.0` 标签保留 12 月 20 日首发快照。两版 JAR 均显示 1.0.0，下载时请看清压缩包名中的 `-desktop`。

**从源码构建**　使用完整 JDK 17 或更高版本和 Python 3。Windows 在项目根目录执行下列 PowerShell 命令。首次运行需要联网下载构建依赖。

```powershell
.\scripts\verify.ps1
java -jar target/zuul-1.0.0.jar --solo
```

默认玩家为“小林”，存档写入 `data/campus.db`。**新游戏**从校园正门开始，已有进度时先确认再替换自动档，手动档和字号继续保留。**继续游戏**回到上次停留的地点。切换本地玩家或数据库可执行 `java -jar target/zuul-1.0.0.jar --solo Lin data/night.db`。

在正门点击地图上的计算机实验室，或按 **S** 向南走。抵达后点击金色的“询问值班员”。底栏各项操作都标有对应的英文命令，右侧探索记录显示实际发出的指令和游戏反馈。

| 操作 | 鼠标与键盘 | 示例命令 |
| --- | --- | --- |
| 移动和返回 | 左击相邻建筑或右侧罗盘，方向键和 WASD 也可移动。右击历史地点预览回程，R 选站，退格键退一步 | `go south`、`map`、`back list`、`back 2` |
| 观察和背包 | “观察”列出房间详情。B 打开双列背包，双击地面物品拾取，双击随身物品使用或食用 | `look`、`items`、`take lamp`、`eat cookie` |
| 任务与进度 | E 执行当前操作，Q 查任务，H 看提示。F5 打开存档面板，选择档位后再保存 | `talk`、`quest`、`hint`、`save 2` |
| 画面和记录 | M 交换地图与近景。F2 输入指令，回车发送，Esc 结束编辑。F3 展开记录，可选中复制 | `help`、`help back`、`stats` |

[单人菜单](docs/screenshots/V28-menu.jpg) · [图书馆近景](docs/screenshots/V28-library.jpg) · [指令与反馈](docs/screenshots/V28-commands.png) · [存档面板](docs/screenshots/V28-saves.png) · [桌面复验](docs/testing/V28-DESKTOP.md)

如果已装 JDK 但默认指向 JRE，可给脚本传入 `-JdkHome`，或在本地 `.jdk-home.local` 文件中写一行 JDK 根路径。脚本结束时会恢复原来的环境变量。Linux 和 macOS 运行 `./mvnw -B -ntp clean verify` 和 `python3 scripts/coverage.py`，再用同一条 Java 命令启动。

要体验本机双窗口位置同步原型，在构建后执行 `java -jar target/zuul-1.0.0.jar --demo`。小林和小周分别使用一个窗口，点击方向键或输入命令。金色标记代表自己，青色代表同伴。关闭两个窗口即可结束本机服务。演示进度保存在 `data/demo.db`。各玩家的物品和任务彼此独立。

若要单独启动本机演示服务与客户端，在项目根目录打开两个终端。第一条命令启动本机服务，第二条在另一个终端启动玩家窗口。用同一玩家名重新加入即可续玩。

```powershell
java -jar target/zuul-1.0.0.jar --server 4242 data/night.db
java -jar target/zuul-1.0.0.jar --desktop Lin 4242
```

[早期双窗口原型](docs/testing/DAY02.md) · [架构与移动时序](docs/design/REFACTOR.md) · [第二日过程记录](docs/psp/DAY02.md)

控制台游戏开始后依次输入 `help`、`go south`、`go east`、`quit`，应从正门经过实验室进入管理办公室，最后正常退出。[查看完整原版演示](docs/testing/BASELINE.md)。

要在下一次启动时恢复进度，使用 `java -jar target/zuul-1.0.0.jar --save Lin data/campus.db`。首次启动时记录饼干位置，随后在移动、物品或任务状态改变时自动保存。旧位置存档会保留所在房间，已有返回路径也会保留。无参数启动为临时游戏。

## 三分钟演示

用无参数控制台快速体验，退出后进度会清空。若用桌面演示，请指定新玩家和独立数据库，避免覆盖常用存档。以下路线不涉及谜底。

1. 在正门输入 `look campus map`，再输入 `take campus map` 和 `items`。检查拾取前后的地面、背包和重量。
2. 输入 `go south`、`talk`、`go east`，抵达管理办公室。输入 `take keycard` 拿到门禁卡后输入 `save 2`，把当前任务与背包保存在二号档。
3. 输入 `help back` 查看用法，`back list` 预览两站路线。执行 `back 2` 后回到正门，门禁卡仍在背包。
4. 输入 `save list` 核对二号档的地点和时间，再输入 `load 2` 回到办公室，用 `quest` 核对任务。桌面也可以打开“存档”选择二号档，再右击地图上的历史地点预览回程。

完整主线包含维修、密码和通关结算。[桌面与控制台复验](docs/testing/V28-DESKTOP.md)列出了包含谜底的两段输入。

## 五项重点扩展

| 模板编号 | 玩家能观察到的变化 | 实机图 | 关键测试 |
| --- | --- | --- | --- |
| 1 · 房间物品 | `look` 检查房间和物品，指定多词名称可看详情 | [观察房间](docs/screenshots/V28-look.jpg) | [LookCommandTest](src/test/java/cn/edu/whut/sept/zuul/LookCommandTest.java) |
| 2、3 · 连续返回 | 可预览、退一站或多站。无效步数保留原路线 | [路线预览](docs/screenshots/V28-route.png) | [RoutePreviewTest](src/test/java/cn/edu/whut/sept/zuul/RoutePreviewTest.java) |
| 5 · 玩家与负重 | 独立背包、拾取预览、全部放下确认和随机魔法饼干 | [物品详情与两列总重](docs/screenshots/V28-inventory.png) | [InventoryBoundaryTest](src/test/java/cn/edu/whut/sept/zuul/InventoryBoundaryTest.java) |
| 7 · 桌面交互 | 从新游戏到结算可用鼠标完成，支持中文和字号切换 | [最小窗口](docs/screenshots/V28-compact.jpg) | [桌面探针](scripts/desktop/SoloProbe.java) |
| 8 · 数据与设置 | 自动进度、三个手动档、个人字号，异常槽位单独隔离 | [存档面板](docs/screenshots/V28-saves.png) | [ConsoleRestartTest](src/test/java/cn/edu/whut/sept/zuul/ConsoleRestartTest.java) |

另保留第 4 项随机传送和本机双窗口位置演示。双窗口中的玩家各有独立背包与进度，尚未实现账号登录和协作大厅。[范围说明](docs/requirements/REQUIREMENTS.md) · [开发安排](docs/DEVELOPMENT_PLAN.md) · [截图索引](docs/screenshots/README.md)

原版 `Game.processCommand()` 的连续判断已改成按命令名查找处理器。注册一次即可让解析、分派、帮助列表和主题查询共享同一条定义。[查看示例与设计图](docs/design/FINAL.md#核心-uml-与命令扩展) · [查看扩展测试](src/test/java/cn/edu/whut/sept/zuul/HelpTopicTest.java)

## 停电之夜

从正门输入 `go south`，在计算机实验室输入 `talk` 询问值班员。控制台和桌面版共用以下命令，桌面版还可以直接点击方向与任务按钮。

| 想做什么 | 输入与反馈 |
| --- | --- |
| 确认目标 | `quest` 查看目标和已获线索，`hint` 连续两次给出方向和具体操作，`talk` 询问当地 NPC。 |
| 规划路线 | `map` 区分当前位置、已访问和未访问地点。用 `back list` 预览，`back` 返回一站，`back 3` 原路退三站，步数不足或中途受阻会保留原路线。桌面点“路线”选站。左击相邻地点优先前进，右击历史地点预览返回。传送时探索记录包含入口与落点，返回一步回到出发地。 |
| 取件和维修 | 在酒吧 `unlock warehouse` 或 `use keycard`。在配电室 `repair`，成功时只消耗保险丝。误放关键物品时可输入 `recover 物品名` 将它移到脚下，然后拾取。 |
| 解谜和恢复 | `use notebook` 阅读实验记录，向图书馆管理员核对顺序，在数据中心输入 `unlock 四位数字`。获得权限后在中央控制室输入 `use console`。 |
| 保存和回档 | `save list` 只读查看当前玩家的槽位。用 `save 1` 到 `save 3` 分别保存，`load 2` 读取二号档并更新自动进度。省略编号默认使用一号档。桌面“存档”面板提供覆盖确认，`font 14`、`font 16` 或 `font 18` 设置本人的记录与输入字号。桌面或 `--save` 模式可跨次启动读取，临时模式仅在本局有效。 |
| 查看成绩 | `stats` 记录探索率、成功移动步数、在线耗时与成就。通关后可继续探索，首次成绩保持不变。 |

通关无需随机传送或魔法饼干。想核对完整路线，可依次查阅包含谜底的[第一段输入](docs/testing/night-before.txt)和[重启后输入](docs/testing/night-after.txt)。两段均使用同一数据库和玩家名，首段从空存档开始。[桌面实机截图](docs/screenshots/README.md)

## 试一试

| 场景 | 操作 | 观察结果 |
| --- | --- | --- |
| 在正门找物品 | `look`，用 `look campus map` 查看单件详情，然后 `take campus map` 和 `drop campus map` | 桌面可点“背包”选中物品预览重量、拾取、使用或放下。物品名可以带空格。地图从地面移入背包，再放回地面。 |
| 在实验室检查负重 | 从正门空背包起步，依次输入 `take lamp`、`go south`、`take battery`、`take wire`、`items` | 手电与电池合计 10,000 克。再拿跳线超出 1 克，物品留在实验室。 |
| 传送后原路返回 | 接着输入 `back`、`go west`、`go north`、`back`、`back` | 从酒吧北侧进入传送室，随机抵达正门、教室、实验室或办公室。两次返回依次抵达酒吧与正门。 |
| 提升负重 | `drop all` 腾出空间，在起始区域的五个普通房间用 `look` 找到饼干，执行 `take cookie`、`eat cookie`、`items` | 每局只有一块饼干。食用后负重上限为 15,000 克，重新打开存档仍生效。 |

[背包与重量](docs/screenshots/V28-inventory.png) · [仓库门禁](docs/screenshots/V28-locked.jpg) · [随机传送](docs/screenshots/V28-portal.jpg) · [返回路线](docs/screenshots/V28-route.png)

## 构建与测试

V28 桌面版在 Windows、JDK 17 下通过 **258 项 JUnit 测试**。核心逻辑行覆盖率 96.43%，分支覆盖率 90.78%。包含 Swing 绘制的全项目行覆盖率为 53.50%。[本地复验步骤与结果](docs/testing/V28-DESKTOP.md) · [覆盖范围说明](REPORT.md#sec-7-5)

## 版本演进

[七天开发计划](docs/DEVELOPMENT_PLAN.md) · [个人过程与缺陷记录](docs/psp/README.md) · [分支与合并提交](docs/MERGES.md) · [更新日志](CHANGELOG.md) · [全部标签](https://github.com/bxy6666/world-of-zuul-1-template/tags)

| 里程碑 | 迭代 | 完成内容 | 阶段标签 | 代码变化 |
| --- | --- | --- | --- | --- |
| [12 月 14 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/1?closed=1) | V01–V04 | 原版运行、结构分析与 Javadoc | [v0.1.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0) | [对比模板](https://github.com/bxy6666/world-of-zuul-1-template/compare/9c688399fe804257567817fe9840b65fcbd81d23...v0.1.0) |
| [12 月 15 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/2?closed=1) | V05–V09 | 命令重构、地图加载与双窗口原型 | [v0.2.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.1.0...v0.2.0) |
| [12 月 16 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/3?closed=1) | V10–V12 | 物品、背包、返回与传送 | [v0.3.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.3.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.2.0...v0.3.0) |
| [12 月 17 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/4?closed=1) | V13–V16 | 十二场景、解谜、存读档与单人通关 | [v0.5.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.3.0...v0.5.0) |
| [12 月 18 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/5?closed=1) | V17–V20 | 物品预览、路线回退、多存档与全鼠标通关 | [v0.8.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.5.0...v0.8.0) |
| [12 月 19 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/6?closed=1) | V21–V24 | 边界回归、跨进程读档、质量检查与候选包 | [v0.9.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.8.0...v0.9.0) |
| [12 月 20 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/7) | V25–V28 | 帮助查询、只读列档、UML 图集、验收与正式发布 | [v1.0.0](https://github.com/bxy6666/world-of-zuul-1-template/releases/tag/v1.0.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.9.0...v1.0.0) |

12 月 21 日的[桌面优化](https://github.com/bxy6666/world-of-zuul-1-template/pull/75)和[实训报告](https://github.com/bxy6666/world-of-zuul-1-template/pull/77)继续使用 V28 分支。`v1.0.0` 标签固定在 12 月 20 日的[首发提交](https://github.com/bxy6666/world-of-zuul-1-template/commit/3459784)，[当前桌面版源码](https://github.com/bxy6666/world-of-zuul-1-template/tree/7cda0fba4433d133f16163fbc17452267d3a3bb4)包含新的地图、近景和命令栏。

<details>
<summary>展开逐版记录，查看任务、合并请求和对应源码</summary>

| 阶段 | 内容 | Issue | 合并请求 | 版本 |
| --- | --- | --- | --- | --- |
| V01 | 项目初始化与原版运行 | [#1](https://github.com/bxy6666/world-of-zuul-1-template/issues/1) | [#2](https://github.com/bxy6666/world-of-zuul-1-template/pull/2) | [v0.1.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0-dev.1) |
| V02 | 原始工程分析与需求追踪 | [#3](https://github.com/bxy6666/world-of-zuul-1-template/issues/3) | [#4](https://github.com/bxy6666/world-of-zuul-1-template/pull/4) | [v0.1.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0-dev.2) |
| V03 | Maven 工程与原始回归测试 | [#5](https://github.com/bxy6666/world-of-zuul-1-template/issues/5) | [#6](https://github.com/bxy6666/world-of-zuul-1-template/pull/6) | [v0.1.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0-dev.3) |
| V04 | Javadoc、持续集成与首日验收 | [#7](https://github.com/bxy6666/world-of-zuul-1-template/issues/7) | [#8](https://github.com/bxy6666/world-of-zuul-1-template/pull/8) | [v0.1.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0) |
| V05 | 命令注册与分派 | [#9](https://github.com/bxy6666/world-of-zuul-1-template/issues/9) | [#10](https://github.com/bxy6666/world-of-zuul-1-template/pull/10) | [v0.2.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0-dev.1) |
| V06 | 游戏引擎与多参数解析 | [#11](https://github.com/bxy6666/world-of-zuul-1-template/issues/11) | [#12](https://github.com/bxy6666/world-of-zuul-1-template/pull/12) | [v0.2.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0-dev.2) |
| V07 | JSON 地图与可达性 | [#13](https://github.com/bxy6666/world-of-zuul-1-template/issues/13) | [#14](https://github.com/bxy6666/world-of-zuul-1-template/pull/14) | [v0.2.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0-dev.3) |
| V08 | SQLite 位置恢复 | [#15](https://github.com/bxy6666/world-of-zuul-1-template/issues/15) | [#16](https://github.com/bxy6666/world-of-zuul-1-template/pull/16) | [v0.2.0-dev.4](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0-dev.4) |
| V09 | Swing 双客户端同步原型 | [#17](https://github.com/bxy6666/world-of-zuul-1-template/issues/17) | [#18](https://github.com/bxy6666/world-of-zuul-1-template/pull/18) | [v0.2.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0) |
| V10 | 房间物品与 look | [#19](https://github.com/bxy6666/world-of-zuul-1-template/issues/19) | [#20](https://github.com/bxy6666/world-of-zuul-1-template/pull/20) | [v0.3.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.3.0-dev.1) |
| V11 | 独立玩家、连续返回与随机传送 | [#21](https://github.com/bxy6666/world-of-zuul-1-template/issues/21) | [#22](https://github.com/bxy6666/world-of-zuul-1-template/pull/22) | [v0.3.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.3.0-dev.2) |
| V12 | 背包、负重、魔法饼干与桌面操作 | [#23](https://github.com/bxy6666/world-of-zuul-1-template/issues/23) | [#24](https://github.com/bxy6666/world-of-zuul-1-template/pull/24) | [v0.3.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.3.0) |
| V13 | 十二场景地图与探索记录 | [#25](https://github.com/bxy6666/world-of-zuul-1-template/issues/25) | [#26](https://github.com/bxy6666/world-of-zuul-1-template/pull/26) | [v0.5.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0-dev.1) |
| V14 | 停电主线、NPC 对话和分级提示 | [#27](https://github.com/bxy6666/world-of-zuul-1-template/issues/27) | [#28](https://github.com/bxy6666/world-of-zuul-1-template/pull/28) | [v0.5.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0-dev.2) |
| V15 | 门禁、维修、密码与物品找回 | [#29](https://github.com/bxy6666/world-of-zuul-1-template/issues/29) | [#30](https://github.com/bxy6666/world-of-zuul-1-template/pull/30) | [v0.5.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0-dev.3) |
| V16 | 单人结局、成就与手动存档 | [#31](https://github.com/bxy6666/world-of-zuul-1-template/issues/31) | [#32](https://github.com/bxy6666/world-of-zuul-1-template/pull/32) | [v0.5.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0) |
| V17 | 负重预览与背包操作 | [#39](https://github.com/bxy6666/world-of-zuul-1-template/issues/39) | [#40](https://github.com/bxy6666/world-of-zuul-1-template/pull/40) | [v0.8.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0-dev.1) |
| V18 | 历史路线与按站返回 | [#41](https://github.com/bxy6666/world-of-zuul-1-template/issues/41) | [#42](https://github.com/bxy6666/world-of-zuul-1-template/pull/42) | [v0.8.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0-dev.2) |
| V19 | 三槽存档、玩家字号与旧档保护 | [#43](https://github.com/bxy6666/world-of-zuul-1-template/issues/43) | [#45](https://github.com/bxy6666/world-of-zuul-1-template/pull/45) | [v0.8.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0-dev.3) |
| V20 | 单人菜单、场景按钮与桌面通关 | [#47](https://github.com/bxy6666/world-of-zuul-1-template/issues/47) | [#48](https://github.com/bxy6666/world-of-zuul-1-template/pull/48) | [v0.8.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0) |
| V21 | 传送可达性、单向路与背包边界 | [#51](https://github.com/bxy6666/world-of-zuul-1-template/issues/51) | [#53](https://github.com/bxy6666/world-of-zuul-1-template/pull/53) | [v0.9.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0-dev.1) |
| V22 | 跨进程重启、损坏槽位保护与双连接回归 | [#54](https://github.com/bxy6666/world-of-zuul-1-template/issues/54) | [#56](https://github.com/bxy6666/world-of-zuul-1-template/pull/56) | [v0.9.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0-dev.2) |
| V23 | 覆盖率门槛、静态分析与夜景重绘 | [#57](https://github.com/bxy6666/world-of-zuul-1-template/issues/57) | [#59](https://github.com/bxy6666/world-of-zuul-1-template/pull/59) | [v0.9.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0-dev.3) |
| V24 | 桌面操作确认、解压验收与候选包 | [#60](https://github.com/bxy6666/world-of-zuul-1-template/issues/60) | [#63](https://github.com/bxy6666/world-of-zuul-1-template/pull/63) | [v0.9.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0) |
| V25 | 主题帮助与设计对照 | [#64](https://github.com/bxy6666/world-of-zuul-1-template/issues/64) | [#65](https://github.com/bxy6666/world-of-zuul-1-template/pull/65) | [v1.0.0-rc.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0-rc.1) |
| V26 | 只读槽位清单与过程统计 | [#66](https://github.com/bxy6666/world-of-zuul-1-template/issues/66) | [#67](https://github.com/bxy6666/world-of-zuul-1-template/pull/67) | [v1.0.0-rc.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0-rc.2) |
| V27 | 启动校验、标准 UML 图集与候选包复验 | [#68](https://github.com/bxy6666/world-of-zuul-1-template/issues/68) | [#69](https://github.com/bxy6666/world-of-zuul-1-template/pull/69) | [v1.0.0-rc.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0-rc.3) |
| V28 | 正式发布与[桌面优化](docs/testing/V28-DESKTOP.md) | [#72](https://github.com/bxy6666/world-of-zuul-1-template/issues/72) · [#74](https://github.com/bxy6666/world-of-zuul-1-template/issues/74) | [#73](https://github.com/bxy6666/world-of-zuul-1-template/pull/73) · [#75](https://github.com/bxy6666/world-of-zuul-1-template/pull/75) | [v1.0.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0) |

</details>

## 课程任务书

<details>
<summary>展开查看教师模板中的任务目的、要求与输出</summary>

### 软件工程实训任务一：代码规范与标注

#### 任务目的
* 理解软件代码规范的重要性
* 理解代码变化对软件质量带来的影响
* 掌握基于Git的个人代码版本维护方法
* 掌握MarkDown文件编写方法

#### 任务内容
* 阅读、理解和标注样例代码
* 分析和学习代码质量特征、设计方法和编程风格
* 运用所学方法，对开源代码进行标注
* 对样例工程进行简单功能扩充和维护

#### 任务要求
1. 阅读和描述样例工程
    * fork样例工程，并clone到本地仓库；
    * 在本地开发环境上运行样例工程，理解样例工程的代码逻辑；
    * 精读样例工程软件代码，描述代码结构及部件组成；
    * 以UML图描述样例工程的组成及结构图（类及类之间的关系）
        * 可结合markdown语法和mermaid插件绘制所需图形

2. 标注样例工程中的代码
    * 基于javadoc规范标注代码，对包、类、方法、代码片段、参数和语句等代码层次进行注释（可参考Game类的标注样例）；
    * 注释后的代码提交到本地代码库后，同步推送到远程代码仓库；
    * 可参考ESLint、github/super-linter等开发插件了解关于代码规范的相关知识；

3. 扩充和维护样例工程
    * 对样例代码中的功能设计进行分析，找出若干设计缺陷和改进点，并进行修正或扩充，并集成到工程代码中；
    * 可借助代码质量分析工具或代码规范检查工具对代码质量进行分析，发现潜在问题；

    > 提示：样例工程的代码结构存在一些可以改进的功能点，可参考下列说明进行改进：
    >
    > 在Game类的processCommand()方法中，当用户输入的命令被辨认出来以后，有一系列的if语句用来分派程序到不同的地方去执行。从面向对象的设计原则来看，这种解决方案不太好，因为每当要加入一个新的命令时，就得在这一堆if语句中再加入一个if分支，最终会导致这个方法的代码膨胀得极其臃肿。如何改进程序中的这个设计，使得命令的处理更模块化，且新命令的加入能更轻松？请描述你的解决思路，并对你的解决方案进行实现和测试。

4. 功能扩充点
    * 样例工程“world-of-zuul”具备最基本的程序功能，该项目具有极大的扩展空间，各位同学可选择或自行设计系统结构优化或功能扩充需求，完成3项左右的功能扩充实现；

    > 可供参考的结构优化或功能扩充项包括但不限于以下内容：
    >
    > 1. 扩展游戏，使得一个房间里可以存放任意数量的物件，每个物件可以有一个描述和一个重量值，玩家进入一个房间后，可以通过“look”命令查看当前房间的信息以及房间内的所有物品信息；
    > 2. 在游戏中实现一个“back”命令，玩家输入该命令后会把玩家带回上一个房间；
    > 3. 在游戏中实现一个更高级的“back”命令，重复使用它就可以逐层回退几个房间，直到把玩家带回到游戏的起点；
    > 4. 在游戏中增加具有传输功能的房间，每当玩家进入这个房间，就会被随机地传输到另一个房间；
    > 5. 在游戏中新建一个独立的Player类用来表示玩家，并实现下列功能需求：
    >    * 一个玩家对象应该保存玩家的姓名等基本信息，也应该保存玩家当前所在的房间；
    >    * 玩家可以随身携带任意数量的物件，但随身物品的总重量不能操过某个上限值；
    >    * 在游戏中增加两个新的命令“take”和“drop”，使得玩家可以拾取房间内的指定物品或丢弃身上携带的某件或全部物品，当拾取新的物件时超过了玩家可携带的重量上限，系统应给出提示；
    >    * 在游戏中增加一个新的命令“items”, 可以打印出当前房间内所有的物件及总重量，以及玩家随身携带的所有物件及总重量；
    >    * 在某个或某些房间中随机增加一个magic cookie（魔法饼干）物件，并增加一个“eat cookie”命令，如果玩家找到并吃掉魔法饼干，就可以增长玩家的负重能力；
    > 6. 扩充游戏基本架构，使其支持网络多人游戏模式，具备玩家登陆等功能；
    > 7. 为单机或网络版游戏增加图形化用户界面，用过可以通过图形化界面执行游戏功能；
    > 8. 可以为游戏增加数据库功能，用于保存游戏状态和用户设置；
    > 9. ......

5. 编写测试用例
    * 针对功能改进和扩充，在项目结构中编写单元测试用例，对代码执行单元测试；


#### 任务输出
1. 以UML图表示的样例工程软件结构；
2. 在所有源代码文件中完成源代码标注和扩充，并通过git提交到代码库；；
3. 每位同学在项目根目录下创建一个名称为REPORT.md的文件（与README.md文件同级），以markdown语法格式编写本实训任务的报告，主要包含样例工程的代码结构分析（可以用UML类图及文字进行说明），以及自己改进的功能实现说明；

</details>
