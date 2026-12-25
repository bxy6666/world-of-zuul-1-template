# 原始工程分析

本文分析[模板提交 9c68839 的六个类](https://github.com/bxy6666/world-of-zuul-1-template/tree/9c688399fe804257567817fe9840b65fcbd81d23/src/cn/edu/whut/sept/zuul)。前四节描述原版，可对照[首次运行](../testing/BASELINE.md)和[迁移后的 18 项回归测试](../testing/REGRESSION.md)复核。第 5 节说明改造过程，扩展后的行为见[需求与验收](../requirements/REQUIREMENTS.md)。

## 1. 从一条移动命令看六个类

在校园正门输入 `go south` 时，`Parser` 读出两个词，用 `CommandWords` 验证首词，再生成 `Command("go", "south")`。`Game` 从当前 `Room` 查询南侧出口，将当前位置改为计算机实验室并打印描述。下一次输入仍由同一个解析器读取。

| 类 | 长期持有的状态 | 职责与边界 |
| --- | --- | --- |
| `Main` | 无 | Java 入口。`main` 创建 `Game` 并调用 `play`。 |
| `Game` | `parser`、`currentRoom` | 创建房间、设置出口、驱动输入循环、分派命令、修改当前位置并直接输出结果。 |
| `Parser` | `CommandWords`、连接 `System.in` 的 `Scanner` | 每次读取一整行，按空白切分，最多保留两个词，返回命令对象。 |
| `CommandWords` | 类级数组 `validCommands` | 用区分大小写的精确匹配识别 `go`、`quit`、`help`，按数组顺序打印命令。 |
| `Command` | `commandWord`、`secondWord` | 表达一次输入。首词为 `null` 表示未知命令，次词为 `null` 表示未给参数。 |
| `Room` | 描述及按方向索引的出口表 | 按方向查找相邻房间，生成短描述、长描述与出口列表。 |

## 2. 原始 UML 类图

实线箭头表示对象持有的引用，虚线箭头表示创建或短期使用。`Room` 的自关联表示一间房可以指向多个相邻房间。图中省略构造器、`Game` 的欢迎、帮助和退出方法、`Command` 的两个取词方法，以及 `Room` 的 `setExit`、`getShortDescription` 和 `getExitString`。

![模板六类与房间的有向出口](uml/original-classes.svg)

[编辑图源](uml/original-classes.puml) · [制图依据与复现](uml/README.md)

`Game.createRooms()` 使用局部变量创建五个房间。方法返回后，`currentRoom` 和各房间的出口引用共同保持整张地图可达。`Room.setExit` 只写入一个方向，反向出口必须单独设置，同一方向再次写入会覆盖旧值。

| 房间变量 | 场景 | 北 north | 东 east | 南 south | 西 west |
| --- | --- | --- | --- | --- | --- |
| `outside` | 校园正门，起点 | — | theater | lab | pub |
| `theater` | 阶梯教室 | — | — | — | outside |
| `pub` | 校园酒吧 | — | outside | — | — |
| `lab` | 计算机实验室 | outside | office | — | — |
| `office` | 管理办公室 | — | — | — | lab |

## 3. 程序执行流程

![原版输入循环、命令分派和退出路径](uml/original-play.svg)

[编辑图源](uml/original-play.puml) · [制图依据与复现](uml/README.md)

## 4. 原版行为与回归样例

各行均从新游戏开始。箭头表示依次输入多行。出口存储在 `HashMap` 中，断言应比较出口集合，避免依赖遍历顺序。

| 输入 | 根据源码预期的结果 | 关注点 |
| --- | --- | --- |
| `help` | 显示 `go`、`quit`、`help`，仍在正门 | 命令目录 |
| `go south` → `go east` → `go west` → `go north` | 依次经过实验室、办公室、实验室，返回正门 | 双向出口与连续移动 |
| `go` → `go north` → `go east` | 分别提示 `Go where?`、`There is no door!`，最后进入阶梯教室 | 错误后位置保持不变 |
| 空白行、`jump` 或 `GO east` | 均提示无法识别并继续 | 首词区分大小写 |
| `go east extra` | 忽略第三词，进入阶梯教室 | v0.2.0 起拒绝多余参数并保留原位置 |
| `quit now` → `help` → `quit` | 首次提示 `Quit what?`，仍能查看帮助，最后正常退出 | 带参退出不会触发二次确认 |
| 输入流结束且未输入 `quit` | `reader.nextLine()` 可能抛出 `NoSuchElementException` | v0.2.0 起正常退出，见 [ConsoleTest](../../src/test/java/cn/edu/whut/sept/zuul/ConsoleTest.java) |

## 5. 设计问题与取舍

### 如何让新增命令只注册一次

增加 `look` 时，原版需要同时修改 `CommandWords.validCommands` 和 `Game.processCommand()`。只更新前者会出现“帮助里看得到，输入后没有反应”的情况。只更新后者时，解析器会先将命令标成未知。

| 备选方案 | 维护成本与适用范围 |
| --- | --- |
| 将条件链改成 `switch` | 修改量小，仍需同步更新命令词表和中央分派逻辑。 |
| 在枚举项中实现命令 | 可以集中词表和行为，新增命令会持续增加枚举体的职责。 |
| 命令对象与统一注册表 | 每个命令可单独测试，帮助和执行共用一份定义。需要额外维护注册时的重名检查。 |

**项目采用命令对象与统一注册表。** v0.2.0 把三个原有命令迁移为独立处理器。随后将解析和执行交给 `GameEngine`，由控制台显示返回的 `CommandResult`。新增普通命令时，实现 [GameCommand](../../src/main/java/cn/edu/whut/sept/zuul/GameCommand.java) 并在 [CommandRegistry](../../src/main/java/cn/edu/whut/sept/zuul/CommandRegistry.java) 中注册一次即可。解析器、帮助列表和分派方法共用这份定义。

[CommandRegistryTest](../../src/test/java/cn/edu/whut/sept/zuul/CommandRegistryTest.java) 用 `echo` 验证注册后可识别、可执行且出现在帮助中，并检查重名注册不能覆盖 `quit`、未知命令不会改变位置。v0.3.0（P09）按同一路径接入 [look](../../src/main/java/cn/edu/whut/sept/zuul/LookCommand.java)，[房间查看测试](../../src/test/java/cn/edu/whut/sept/zuul/LookCommandTest.java)覆盖空房间和多件物品。需要访问存档或计时器的命令还要定义会话操作，详见[当前分派设计](FINAL.md#核心-uml-与命令扩展)。

### 其他改进点

| 原版证据 | 影响 | 改进与验证 |
| --- | --- | --- |
| `Game` 同时构图、读命令、改位置并打印 | 图形界面和联机服务难以复用规则 | v0.2.0 分离引擎与输入输出，用相同输入比较客户端状态变化。 |
| `Parser` 固定两个词且未检查输入流结束 | 多词参数被截断，脚本结束时可能异常退出 | v0.2.0 按命令校验参数并保留消息正文，覆盖空白、额外参数、输入流结束。 |
| 地图硬编码在 `createRooms` | 扩图需改控制类，出口遗漏不易定位 | v0.2.0 加载地图配置并校验目标引用，P13 校验十二场景可达性。 |
| `Game.currentRoom` 只表示一个位置 | 共用一个世界时无法表达各玩家的独立移动 | P11 引入 `Player`，[双客户端测试](../../src/test/java/cn/edu/whut/sept/zuul/GameServerTest.java)验证甲移动后乙的位置保持不变。 |
| `Game.java` 首段说明位于 `package` 前，退出注释描述了不存在的二次确认 | 生成类文档时可能缺少类说明，行为与文字不一致 | v0.1.0 让注释紧邻对应声明，核对生成文档和退出用例。 |
