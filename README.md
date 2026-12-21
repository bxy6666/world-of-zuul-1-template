# 校园迷踪

**World of Zuul** · 软件工程实践一 · Java 17

**[实训报告](REPORT.md)** · [任务对照](#实训任务与实现) · [构建测试](#构建与测试) · [版本演进](#版本演进)<br>
**[下载游戏](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0-desktop.zip)** · [快速开始](#快速开始) · [演示路线](#三分钟演示) · [操作手册](docs/testing/CANDIDATE.md)

深夜，校园突然停电。值班员发现保险丝烧断了，备用零件却锁在地下仓库。你要从正门出发，穿过校园找齐维修物资，再根据实验笔记和馆藏记录解开数据中心的门禁。

《校园迷踪》从 [World of Zuul 课程模板](https://github.com/bxy6666/world-of-zuul-1-template/tree/9c688399fe804257567817fe9840b65fcbd81d23) 的 5 个房间扩展到 12 个场景。文字版和 Swing 桌面版共用同一套 Java 引擎。在正门点击地图上的实验室，右侧记录会显示 `go south`。

[![校园正门夜景，地图右侧为房间近景和方向罗盘，底栏列出可用命令](docs/screenshots/V28-campus.jpg)](docs/screenshots/V28-campus.jpg)

## 实训任务与实现

[《代码规范与标注》实训报告](REPORT.md)分十章记录了原版的运行结果、改造过程和测试依据。[查看课程原文](#课程任务书)

| 课程要求 | 主要改动与检查 | 源码与验证 |
| --- | --- | --- |
| [样例结构](REPORT.md#chapter-2) | 沿 `go south` 追踪六个类，核对八条出口 | [原版运行](docs/testing/BASELINE.md) · [UML 类图](docs/design/uml/original-classes.svg) |
| [源码标注](REPORT.md#chapter-3) | 按 Javadoc 标注六个类，改正 `quit` 的退出说明 | [六类标注](https://github.com/bxy6666/world-of-zuul-1-template/commit/c9f8ede) · [编码约定](docs/CONVENTIONS.md) |
| [设计重构](REPORT.md#chapter-4) | 拆开分派和输入循环，保留多词参数，检查地图可达性 | [注册表](src/main/java/cn/edu/whut/sept/zuul/CommandRegistry.java) · [地图测试](src/test/java/cn/edu/whut/sept/zuul/CampusMapTest.java) |
| [功能扩展](#五项重点扩展) | 整合物品、返回、玩家负重、桌面操作和存档 | [功能实现](REPORT.md#chapter-5) · [校园主线](REPORT.md#chapter-6) |
| [质量分析](REPORT.md#chapter-7) | 重查标注前后的告警，修复夜景重绘时的随机数问题 | [告警复查](REPORT.md#sec-7-4) · [缩放回归](src/test/java/cn/edu/whut/sept/zuul/CampusPanelTest.java) |
| [软件测试](REPORT.md#chapter-8) | 验证超重 1 g、回退失败、坏档保护和跨进程续玩 | [测试源码](src/test/java/cn/edu/whut/sept/zuul) · [桌面验收](docs/testing/V28-DESKTOP.md) |
| [版本维护](REPORT.md#chapter-9) | 分项提交，经 PR 合并，用标签记录 28 次阶段验收 | [合并记录](docs/MERGES.md) · [个人过程](docs/psp/README.md) |

**为什么要改 `Game.processCommand()`？** 在模板里，只把 `look` 加进 `CommandWords`，帮助页就会列出它。可真正输入 `look`，屏幕上只多了一个提示符，因为分派方法还缺一个分支。

现在 [`LookCommand`](src/main/java/cn/edu/whut/sept/zuul/LookCommand.java) 负责观察，`CommandRegistry` 把名称、处理器和用法登记在一起。[注册测试](src/test/java/cn/edu/whut/sept/zuul/CommandRegistryTest.java) 用临时命令 `echo` 验证识别、执行、帮助同步生效。[查看三组对照实验](REPORT.md#sec-4-1) · [重构前后的类图](docs/design/uml/README.md)

<a name="运行与验证"></a>

## 快速开始

1. 安装 **Java 17 或更高版本**，在终端用 `java -version` 确认。直接玩游戏无需安装 Maven 或 Python。
2. 下载 [zuul-1.0.0-desktop.zip](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0-desktop.zip)（[SHA-256](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0-desktop.zip.sha256)），完整解压到可写目录，进入同名文件夹。
3. Windows 双击 **`play.cmd`**，其他系统在该目录运行 `java -jar zuul-1.0.0.jar --solo`。选择“新游戏”，按 **S** 进入实验室，点“询问值班员”听取第一条线索。

默认玩家“小林”的进度保存在 `data/campus.db`。从首发版升级前先退出游戏并[备份存档](docs/testing/CANDIDATE.md#存档与升级)。发布页的 **Source code** 对应首发源码，体验上图的界面请选文件名带 `-desktop` 的压缩包。

[单人菜单](docs/screenshots/V28-menu.jpg) · [实机截图](docs/screenshots/README.md) · [启动问题](docs/testing/CANDIDATE.md#常见启动问题)

## 三分钟演示

双击 `console.cmd` 或运行 `java -jar zuul-1.0.0.jar`，从正门开始。这个模式只保留本局进度，退出后不会改动桌面版存档。按表中顺序逐条输入，可以看到沿原路返回和读取存档的区别。

| 步骤 | 依次输入 | 核对结果 |
| --- | --- | --- |
| 拿导览图 | `look campus map` → `take campus map` → `items` | 背包多了一张 100 g 的校园导览图 |
| 问值班员 | `go south` → `talk` | 实验室的值班员提示往东找门禁卡 |
| 取卡存档 | `go east` → `take keycard` → `save 2` | 二号档记录办公室和两件物品 |
| 原路返回 | `back list` → `back 2` → `items` | 回到正门，两件物品仍在，合计 120 g |
| 读取进度 | `save list` → `load 2` → `quest` | 回到办公室，下一步要打开地下仓库 |

**超重 1 g 会怎样？** 输入 `quit` 退出，重新打开临时文字版。空背包时依次输入 `take lamp`、`go south`、`take battery`、`take wire`、`items`。手电和电池正好装满 10,000 g，跳线仍留在实验室。

<details>
<summary>查看全部 21 条命令与桌面快捷键</summary>

| 操作 | 输入示例 | 桌面操作 |
| --- | --- | --- |
| 行走和回程 | `go south`、`map`、`back`、`back list`、`back 2` | 点击相邻建筑或右侧罗盘，方向键或 WASD 移动，退格键回退，R 选站 |
| 观察和清点 | `look`、`look campus map`、`items` | 点“观察”，按 B 对照地面与背包。M 切换地图和房间近景 |
| 携带物品 | `take lamp`、`drop lamp`、`drop all`、`eat cookie` | 双击地面物品拾取，双击背包物品使用或食用，放下用按钮 |
| 询问和提示 | `talk`、`quest`、`hint` | E 执行当前操作，Q 查任务，H 逐级查看提示 |
| 解谜和维修 | `unlock warehouse`、`use notebook`、`repair`、`recover keycard` | 按场景提示操作，遗落的任务物品找回后要重新拾取 |
| 进度和设置 | `save list`、`save 2`、`load 2`、`font 18`、`stats` | F5 打开存档面板，选档后保存。可调整字号和查看成绩 |
| 帮助和退出 | `help`、`help back`、`quit` | F2 编辑命令，回车发送，Esc 结束编辑，F3 展开记录 |

需要跨次启动保留文字版进度时，在解压目录运行 `java -jar zuul-1.0.0.jar --save Lin data/night.db`。以后使用相同的玩家名和数据库路径。

</details>

## 五项重点扩展

按课程编号列出。单步与连续返回共用一份移动历史，合为一项。

| 题号与实现 | 可以观察到的行为 | 实机画面与验证 |
| --- | --- | --- |
| [1 · 房间物品](REPORT.md#sec-5-1) | `look` 列出物品和克数，按名称查看拾取后的重量 | [观察](docs/screenshots/V28-commands.png) · [物品测试](src/test/java/cn/edu/whut/sept/zuul/LookCommandTest.java) |
| [2、3 · 返回](REPORT.md#sec-5-2) | `back N` 逐站检查，步数不足或中途受阻时保留来路 | [选站](docs/screenshots/V28-route.png) · [回退测试](src/test/java/cn/edu/whut/sept/zuul/BackCommandTest.java) |
| [5 · 玩家与背包](REPORT.md#sec-5-3) | 吃掉随机出现的魔法饼干，负重上限从 10 kg 升至 15 kg | [背包](docs/screenshots/V28-inventory.png) · [负重测试](src/test/java/cn/edu/whut/sept/zuul/InventoryBoundaryTest.java) |
| [7 · 图形界面](REPORT.md#sec-5-5) | 鼠标可走完全程。M 切换近景，F3 查看命令记录 | [图书馆](docs/screenshots/V28-library.jpg) · [桌面复验](scripts/desktop/SoloProbe.java) |
| [8 · 存档设置](REPORT.md#sec-5-6) | SQLite 为每人保留自动档、三个手动档和字号 | [存档](docs/screenshots/V28-saves.png) · [重启测试](src/test/java/cn/edu/whut/sept/zuul/ConsoleRestartTest.java) |

**可选探索**　从正门向西进酒吧，再向北进[异常传送室](docs/screenshots/V28-portal.jpg)。落点在四个公共房间中随机选择，`back` 会直接回到酒吧。主线无需经过传送室，也不依赖魔法饼干。

**本机双窗口实验**　`demo.cmd` 或 `java -jar zuul-1.0.0.jar --demo` 可以观察两名玩家的位置同步。两人的背包和任务各自独立，实验范围限于本机，未实现账号登录和联网协作。[分开启动服务与客户端](docs/testing/CANDIDATE.md#分开启动本机演示)

<details>
<summary>查看停电主线的完整验证路线（含谜底）</summary>

[第一段输入](docs/testing/desktop-before.txt)从新存档开始，开仓取件、恢复供电，在配电室保存并退出。用同一玩家和数据库重启，按[第二段输入](docs/testing/desktop-after.txt)先走到办公室再读档，验证回到配电室后继续解谜。最终应显示 **28 步、探索 11/12、三项成就**，未到访的是可选的传送室。[命令与结算过程](REPORT.md#sec-8-5)

</details>

## 构建与测试

源码以 `master` 为准。准备完整的 **JDK 17** 和 **Python 3**，首次执行 Maven Wrapper 需要联网。下面的命令在 Windows PowerShell 中运行。

```powershell
git clone https://github.com/bxy6666/world-of-zuul-1-template.git
Set-Location world-of-zuul-1-template
.\scripts\verify.ps1
java -jar target/zuul-1.0.0.jar --solo
```

[验证脚本](scripts/verify.ps1)会构建 JAR、运行 JUnit、检查代码规范和覆盖率，并生成 `target/apidocs/index.html`。需要核对图形界面时，关闭游戏后执行 `.\scripts\verify-desktop.ps1`。Linux 和 macOS 在仓库根目录运行 `./mvnw -B -ntp clean verify` 和 `python3 scripts/coverage.py`，再用上面的 Java 命令启动。

**V28 本地复验**　35 个测试类共 **258 项全部通过**，无跳过。Checkstyle 违规、SpotBugs 高优先级问题和严格 Javadoc 警告均为 0。核心逻辑行覆盖率 **96.43%**，分支覆盖率 **90.78%**。含 Swing 的全项目行覆盖率在两次构建中为 53.50% 和 53.36%，差异来自到站光圈的四行绘制代码。

[测试明细](docs/report/junit.csv) · [覆盖率对照](REPORT.md#sec-7-5) · [桌面验收](docs/testing/V28-DESKTOP.md) · [当前架构](docs/design/FINAL.md) · [需求清单](docs/requirements/REQUIREMENTS.md)

## 版本演进

[七天里程碑与逐版记录](CHANGELOG.md#版本演进) · [合并记录](docs/MERGES.md)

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
