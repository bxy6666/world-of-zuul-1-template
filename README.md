# World of Zuul · 校园迷踪

深夜停电，校园里只有实验室还亮着一盏应急灯。你需要从值班员那里查清故障，穿过十二个场景寻找维修物资，再用实验笔记和馆藏记录解开最后一道门禁。

**[下载桌面优化版 · v1.0.0](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0-desktop.zip)** · [校验文件](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0-desktop.zip.sha256) · [游戏指南](docs/testing/CANDIDATE.md) · [更新日志](CHANGELOG.md)

**[实训报告](REPORT.md)** · [启动游戏](#运行与验证) · [五项重点扩展](#五项重点扩展) · [演示路线](#三分钟演示) · [UML 图集与依据](docs/design/uml/README.md) · [当前架构与类图](docs/design/FINAL.md) · [测试与质量](docs/testing/V28-DESKTOP.md) · [合并记录](docs/MERGES.md) · [版本演进](#版本演进) · [PSP](docs/psp/README.md)

![校园地图、右侧罗盘和底部命令栏](docs/screenshots/V28-campus.jpg)

## 运行与验证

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

## V28 桌面优化 · 12 月 21 日

夜景地图和十二处房间近景随位置、物品和供电状态更新。可关闭动效，保留门禁、道具与任务反馈。[任务 #74](https://github.com/bxy6666/world-of-zuul-1-template/issues/74) · [PR #75](https://github.com/bxy6666/world-of-zuul-1-template/pull/75) · [分项提交](https://github.com/bxy6666/world-of-zuul-1-template/pull/75/commits) · [10 张 UML 和 1 张 ER 图](docs/design/uml/README.md)

Windows JDK 17 本地通过 **258 项测试**，核心行覆盖率 96.43%、分支覆盖率 90.78%，业务行覆盖率 96.12%，含 Swing 的全项目行覆盖率 53.50%。六个 Windows 入口和首发存档续玩均已复验。[完整验收与线上检查状态](docs/testing/V28-DESKTOP.md)

## 第七日正式发布

12 月 20 日[首发包](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0.zip)增加了命令用法查询、只读存档清单和启动参数校验。用 `help back` 查返回规则，`save list` 看槽位，`java -jar zuul-1.0.0.jar --version` 核对版本号。

首发快照通过 255 项测试，验证了从 rc.3 存档继续通关。[首发数据与复验步骤](docs/testing/DAY07.md) · [当日截图](docs/screenshots/README.md#12-月-20-日--第七日插图) · [对照模板与当前设计](docs/design/FINAL.md)

| 任务 | 源分支 | 分项提交 | PR | Merge | 主线 CI | 标签 |
| --- | --- | --- | --- | --- | --- | --- |
| [V28 首发](https://github.com/bxy6666/world-of-zuul-1-template/issues/72) | [release/v28-final · e7c874f](https://github.com/bxy6666/world-of-zuul-1-template/tree/e7c874f900c11a3b33cdaa8bf0a2a4edaa386509) | [6 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/73/commits) | [#73](https://github.com/bxy6666/world-of-zuul-1-template/pull/73) | **[3459784](https://github.com/bxy6666/world-of-zuul-1-template/commit/3459784ad88606610df9356ccc216d837786a4a8)** | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50616121304) | [v1.0.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0) |
| [V27 复查](https://github.com/bxy6666/world-of-zuul-1-template/issues/70) | [release/v27-verification](https://github.com/bxy6666/world-of-zuul-1-template/tree/release/v27-verification) | [9 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/71/commits) | [#71](https://github.com/bxy6666/world-of-zuul-1-template/pull/71) | **[d98ea21](https://github.com/bxy6666/world-of-zuul-1-template/commit/d98ea21)** | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50613304167) | — |
| [V27](https://github.com/bxy6666/world-of-zuul-1-template/issues/68) | [release/v27-verification · 0bfd269](https://github.com/bxy6666/world-of-zuul-1-template/tree/0bfd2693195d684c6fe78c97d52932de7f33aaec) | [15 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/69/commits) | [#69](https://github.com/bxy6666/world-of-zuul-1-template/pull/69) | **[7be2f7f](https://github.com/bxy6666/world-of-zuul-1-template/commit/7be2f7f)** | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50574450898) | [v1.0.0-rc.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0-rc.3) |
| [V26](https://github.com/bxy6666/world-of-zuul-1-template/issues/66) | [quality/v26-save-overview](https://github.com/bxy6666/world-of-zuul-1-template/tree/quality/v26-save-overview) | [6 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/67/commits) | [#67](https://github.com/bxy6666/world-of-zuul-1-template/pull/67) | [3e2aaee](https://github.com/bxy6666/world-of-zuul-1-template/commit/3e2aaeeaebef11602149dba947ab16beec7bbc89) | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50571892695) | [v1.0.0-rc.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0-rc.2) |
| [V25](https://github.com/bxy6666/world-of-zuul-1-template/issues/64) | [docs/v25-project-showcase](https://github.com/bxy6666/world-of-zuul-1-template/tree/docs/v25-project-showcase) | [5 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/65/commits) | [#65](https://github.com/bxy6666/world-of-zuul-1-template/pull/65) | [a6856f2](https://github.com/bxy6666/world-of-zuul-1-template/commit/a6856f21fc57046ec600c274959e3ffe9dccec1b) | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50571123042) | [v1.0.0-rc.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0-rc.1) |

## 第六日合并记录

V24 的 224 项测试全部通过，核心逻辑行覆盖率 96.22%、分支覆盖率 90.21%，业务行覆盖率 95.87%，全项目行覆盖率 63.52%。桌面与控制台各用 28 步通关，探索 11/12。Windows 另验三个启动脚本。

[复验命令与质量数据](docs/testing/DAY06.md) · [桌面操作对照图](docs/screenshots/README.md#12-月-19-日--第六日插图) · [合并与分项推送](docs/MERGES.md) · [缺陷记录](docs/psp/README.md#2026-12-19-开发记录)

| 任务 | 源分支 | 分项提交 | PR | Merge | 主线 CI | 标签 |
| --- | --- | --- | --- | --- | --- | --- |
| [V24](https://github.com/bxy6666/world-of-zuul-1-template/issues/60) | [release/v24-candidate](https://github.com/bxy6666/world-of-zuul-1-template/tree/release/v24-candidate) | [10 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/63/commits) | [#63](https://github.com/bxy6666/world-of-zuul-1-template/pull/63) | [72fab92](https://github.com/bxy6666/world-of-zuul-1-template/commit/72fab924a6569733f61013a90ea8d2ed00d3f404) | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50453231187) | [v0.9.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0) |
| [V23](https://github.com/bxy6666/world-of-zuul-1-template/issues/57) | [quality/v23-verification](https://github.com/bxy6666/world-of-zuul-1-template/tree/quality/v23-verification) | [7 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/59/commits) | [#59](https://github.com/bxy6666/world-of-zuul-1-template/pull/59) | [095effe](https://github.com/bxy6666/world-of-zuul-1-template/commit/095effef1756e295169119483ddb645a66db1cf9) | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50451279873) | [v0.9.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0-dev.3) |
| [V22](https://github.com/bxy6666/world-of-zuul-1-template/issues/54) | [test/v22-save-restart](https://github.com/bxy6666/world-of-zuul-1-template/tree/test/v22-save-restart) | [4 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/56/commits) | [#56](https://github.com/bxy6666/world-of-zuul-1-template/pull/56) | [64d7d1c](https://github.com/bxy6666/world-of-zuul-1-template/commit/64d7d1c0c73e3da750ea5d54d793fa7dd80049ce) | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50448181501) | [v0.9.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0-dev.2) |
| [V21](https://github.com/bxy6666/world-of-zuul-1-template/issues/51) | [test/v21-map-boundaries](https://github.com/bxy6666/world-of-zuul-1-template/tree/test/v21-map-boundaries) | [4 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/53/commits) | [#53](https://github.com/bxy6666/world-of-zuul-1-template/pull/53) | [408dbcc](https://github.com/bxy6666/world-of-zuul-1-template/commit/408dbcc340d660f2bc627623b86443cd5da032ff) | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50446632999) | [v0.9.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0-dev.1) |

## 第五日合并记录

[全部分支合并与推送检查](docs/MERGES.md) · [查看 GitHub 已合并 PR](https://github.com/bxy6666/world-of-zuul-1-template/pulls?q=is%3Apr+is%3Amerged)

点 **Merge** 一列的提交号，可以直接在 GitHub 核对两条父提交。点分项数量查看该分支每次提交的变更。

| 任务 | 源分支 | 分项提交 | PR | Merge | 主线 CI | 标签 |
| --- | --- | --- | --- | --- | --- | --- |
| [V20](https://github.com/bxy6666/world-of-zuul-1-template/issues/47) | [feature/v20-solo-desktop](https://github.com/bxy6666/world-of-zuul-1-template/tree/feature/v20-solo-desktop) | [10 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/48/commits) | [#48](https://github.com/bxy6666/world-of-zuul-1-template/pull/48) | [e6c3762](https://github.com/bxy6666/world-of-zuul-1-template/commit/e6c3762cd459b21ab167f8a1539e7ad744005ef5) | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50207460914) | [v0.8.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0) |
| [V19](https://github.com/bxy6666/world-of-zuul-1-template/issues/43) | [feature/v19-save-slots](https://github.com/bxy6666/world-of-zuul-1-template/tree/feature/v19-save-slots) | [8 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/45/commits) | [#45](https://github.com/bxy6666/world-of-zuul-1-template/pull/45) | [0510466](https://github.com/bxy6666/world-of-zuul-1-template/commit/0510466904a2636c1254a6244bc502e3f785ede8) | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50205470973) | [v0.8.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0-dev.3) |
| [V18](https://github.com/bxy6666/world-of-zuul-1-template/issues/41) | [feature/v18-return-route](https://github.com/bxy6666/world-of-zuul-1-template/tree/feature/v18-return-route) | [4 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/42/commits) | [#42](https://github.com/bxy6666/world-of-zuul-1-template/pull/42) | [5146d06](https://github.com/bxy6666/world-of-zuul-1-template/commit/5146d06398e5aeb81ed3765e21dd6b3850a46185) | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50204685962) | [v0.8.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0-dev.2) |
| [V17](https://github.com/bxy6666/world-of-zuul-1-template/issues/39) | [feature/v17-inventory](https://github.com/bxy6666/world-of-zuul-1-template/tree/feature/v17-inventory) | [6 项](https://github.com/bxy6666/world-of-zuul-1-template/pull/40/commits) | [#40](https://github.com/bxy6666/world-of-zuul-1-template/pull/40) | [170f3e7](https://github.com/bxy6666/world-of-zuul-1-template/commit/170f3e7382a3c8647a88c3b70a0d84957ae5dd80) | [通过](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50204214403) | [v0.8.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0-dev.1) |

## 版本演进

[开发分支](https://github.com/bxy6666/world-of-zuul-1-template/branches/all) · [已合并 PR](https://github.com/bxy6666/world-of-zuul-1-template/pulls?q=is%3Apr+is%3Amerged) · [提交历史](https://github.com/bxy6666/world-of-zuul-1-template/commits/master/) · [构建与测试](https://github.com/bxy6666/world-of-zuul-1-template/actions) · [全部标签](https://github.com/bxy6666/world-of-zuul-1-template/tags)

| 里程碑 | 迭代 | 完成内容 | 阶段标签 | 代码变化 |
| --- | --- | --- | --- | --- |
| [12 月 14 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/1?closed=1) | V01–V04 | 原版运行、结构分析与 Javadoc | [v0.1.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0) | [对比模板](https://github.com/bxy6666/world-of-zuul-1-template/compare/9c688399fe804257567817fe9840b65fcbd81d23...v0.1.0) |
| [12 月 15 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/2?closed=1) | V05–V09 | 命令重构、地图加载与双窗口原型 | [v0.2.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.1.0...v0.2.0) |
| [12 月 16 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/3?closed=1) | V10–V12 | 物品、背包、返回与传送 | [v0.3.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.3.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.2.0...v0.3.0) |
| [12 月 17 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/4?closed=1) | V13–V16 | 十二场景、解谜、存读档与单人通关 | [v0.5.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.3.0...v0.5.0) |
| [12 月 18 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/5?closed=1) | V17–V20 | 物品预览、路线回退、多存档与全鼠标通关 | [v0.8.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.5.0...v0.8.0) |
| [12 月 19 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/6?closed=1) | V21–V24 | 边界回归、跨进程读档、质量检查与候选包 | [v0.9.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.8.0...v0.9.0) |
| [12 月 20 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/7) | V25–V28 | 帮助查询、只读列档、UML 图集、验收与正式发布 | [v1.0.0](https://github.com/bxy6666/world-of-zuul-1-template/releases/tag/v1.0.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.9.0...v1.0.0) |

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

下方保留教师模板的任务原文。

---

# 软件工程实训任务一：代码规范与标注

## 任务目的
* 理解软件代码规范的重要性
* 理解代码变化对软件质量带来的影响
* 掌握基于Git的个人代码版本维护方法
* 掌握MarkDown文件编写方法

## 任务内容
* 阅读、理解和标注样例代码
* 分析和学习代码质量特征、设计方法和编程风格
* 运用所学方法，对开源代码进行标注
* 对样例工程进行简单功能扩充和维护

## 任务要求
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


## 任务输出
1. 以UML图表示的样例工程软件结构；
2. 在所有源代码文件中完成源代码标注和扩充，并通过git提交到代码库；；
3. 每位同学在项目根目录下创建一个名称为REPORT.md的文件（与README.md文件同级），以markdown语法格式编写本实训任务的报告，主要包含样例工程的代码结构分析（可以用UML类图及文字进行说明），以及自己改进的功能实现说明；
