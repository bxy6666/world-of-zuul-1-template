# 校园迷踪的引擎与存档设计

在实验室拾取一件物品后，玩家可以回到正门、关闭游戏，再从桌面继续。三次操作要求保存不同的数据。移动要记住来路，拾取要同时更新背包和地面，重启要从数据库重建整局进度。项目把这些变化收拢到同一份玩家快照，供控制台和图形界面复用。

[原始六类与 UML](ORIGINAL.md) · [早期重构与本机通信](REFACTOR.md) · [校园地图](MAP.md) · [桌面验收](../testing/V28-DESKTOP.md)

## 从模板六个类到当前实现

| 模板类 | 原来的职责 | 当前实现和改动理由 |
| --- | --- | --- |
| [Main](../../src/main/java/cn/edu/whut/sept/zuul/Main.java) | 创建 Game 并启动 | 根据启动参数装配控制台、单人桌面或本机演示。无参数仍可运行临时文字游戏。 |
| [Game](../../src/main/java/cn/edu/whut/sept/zuul/Game.java) | 创建地图、循环读写、分派命令、改变房间 | 保留控制台读写和退出循环。地图交给 CampusMap，规则和保存顺序交给 GameEngine。输入流结束可正常退出。 |
| [Parser](../../src/main/java/cn/edu/whut/sept/zuul/Parser.java) | 用 Scanner 读取一行，最多取两个词 | 接受字符串，保留全部参数和大小写。桌面确认框共用分词规则，中文全角空格也能分隔参数。 |
| CommandWords | 通过静态词表识别并打印命令 | [CommandRegistry](../../src/main/java/cn/edu/whut/sept/zuul/CommandRegistry.java) 保存命令词与处理器的对应关系，供识别、执行和帮助查询。 |
| [Command](../../src/main/java/cn/edu/whut/sept/zuul/Command.java) | 保存首词和可选的第二个词 | 用只读参数列表表示多词输入，例如 `take campus map`。空行或未注册的命令词以空引用表示。 |
| [Room](../../src/main/java/cn/edu/whut/sept/zuul/Room.java) | 维护描述与出口 | 增加稳定标识、中文名称、初始物品与传送候选。已发生的物品移动由每局 Inventory 单独记录，避免两个玩家互相拿走物品。 |

## 三种入口如何共用规则

下图按逻辑组件展示使用关系。箭头指向被依赖的组件，各组件随同一个 JAR 交付。单人窗口通过后台线程顺序提交操作，界面从已确认的状态刷新。双窗口演示通过回环地址接入本机服务，服务端为每位玩家恢复各自的会话。

![控制台、单人桌面和本机演示的组件依赖](uml/current-components.svg)

[编辑图源](uml/current-components.puml) · [制图依据与复现](uml/README.md)

- **输入和反馈**　控制台打印 `CommandResult` 的消息。[SoloDesktop](../../src/main/java/cn/edu/whut/sept/zuul/SoloDesktop.java) 把已提交的玩家状态、背包、进度摘要和操作消息装入 [GameSnapshot](../../src/main/java/cn/edu/whut/sept/zuul/GameSnapshot.java)。窗口从快照绘制地图、路线和按钮。
- **位置演示**　[GameServer](../../src/main/java/cn/edu/whut/sept/zuul/GameServer.java) 只监听 `127.0.0.1`。客户端先发玩家名，再逐行发送命令。服务端逐行返回 JSON 快照。在线位置可见，背包、任务和存档属于本人，演示不包含账号认证和组队协作。
- **存储选择**　无参控制台使用空的自动保存回调和进程内手动槽位。持久化模式通过 [PositionStore](../../src/main/java/cn/edu/whut/sept/zuul/PositionStore.java) 注入保存回调和 `ManualSlot` 实现。测试可单独替换回调，模拟写入失败。

## 从地图操作到命令回显

![v1.0.0 桌面窗口、快照、地图和房间近景的关系](uml/current-desktop.svg)

[PlantUML 图源](uml/current-desktop.puml) · [场景与出口](MAP.md) · [命令回显实测](../screenshots/V28-commands.png)

以从正门进入实验室为例，点实验室、点罗盘南侧、按向下方向键和输入 `go south` 都进入 [CampusWindow.submit](../../src/main/java/cn/edu/whut/sept/zuul/CampusWindow.java)。地图先用 `GameSnapshot.directionTo` 确认相邻出口，不能依据画面距离直接跳到目的地。窗口回显实际提交的命令，再用引擎确认的快照刷新位置、物品、任务和返回路线。取消覆盖或全部放下时没有命令发出。

[CampusStage](../../src/main/java/cn/edu/whut/sept/zuul/CampusStage.java) 在大图与预览之间切换同一对画布。地图和 [RoomScene](../../src/main/java/cn/edu/whut/sept/zuul/RoomScene.java) 继承 [NightCampus](../../src/main/java/cn/edu/whut/sept/zuul/NightCampus.java)。图片在后台解码，最后一次请求决定可见场景。图像缓存最多保留五张近期原图，每个画布另存一份按显示尺寸缩放的底图。关掉动效后，灯光、地图位置、门禁和物件仍按快照更新。

输入框获得焦点时，字母、方向键和退格由输入框处理。按 Esc 后恢复移动快捷键。探索记录只省略到站消息末尾的自动保存标志。手动存取、错误提示、房间描述、两列物品总重和帮助列表均可展开查看。

## 核心 UML 与命令扩展

图中只保留命令分派和玩家状态这两条关系。实线箭头表示持有引用，虚线空心三角表示实现接口。注册表以命令名定位私有条目 Entry，再取出用法和处理器。

![用法和处理器共用一个注册条目](uml/current-dispatch.svg)

[编辑图源](uml/current-dispatch.puml) · [制图依据与复现](uml/README.md)

`GameEngine.state()` 返回当前的 `GameState`。玩家的当前位置和历史序列都引用房间。历史有序且允许重复，所以沿环路走回原地仍能逐步返回。背包和按房间标识索引的地面物品属于这一局的 `Inventory`，房间的 `items()` 只给出初始布置。首次通关前，`Journey.ending()` 为空。

![玩家位置、历史、库存和首次成绩](uml/current-player.svg)

[编辑图源](uml/current-player.puml) · [制图依据与复现](uml/README.md)

原版新增命令时，漏改词表会导致解析器拒绝输入，漏改 `Game.processCommand()` 又会导致命令无法执行。现在以 `back 2` 为例，可以沿以下路径定位问题。

1. [Parser](../../src/main/java/cn/edu/whut/sept/zuul/Parser.java) 从同一张命令表识别 `back`，将参数 `2` 留给处理器校验。
2. 注册表用 `LinkedHashMap` 在同一个条目中查找用法说明和 [BackCommand](../../src/main/java/cn/edu/whut/sept/zuul/BackCommand.java)。帮助列表按注册顺序生成，重名注册会抛出异常并保留原实现。
3. 处理器先核对步数，再检查沿途每一站的门禁。全部通过后，`Player.back(2)` 从历史末端一次移除两站，更新位置与步数，保留背包和任务进度。失败时返回原玩家。
4. [GameEngine](../../src/main/java/cn/edu/whut/sept/zuul/GameEngine.java) 收到新的玩家对象后补充计时，调用自动保存回调，成功后才替换 `GameState`。如果写入失败，下一次操作仍从旧位置和旧返回栈出发。

新增普通命令只需提供 `GameCommand` 实现并注册。下面用测试专用的 `say` 演示，标准游戏不会增加这条命令。

```java
CommandRegistry commands = CommandRegistry.standard();
commands.register("say", (player, input) ->
        CommandResult.reply(player, String.join(" ", input.arguments())));
GameEngine engine = new GameEngine(new Room("outside"), commands);
assertEquals("请 到 实验室", engine.execute("  say\t请  到　实验室 ").message());
```

[GameEngineTest](../../src/test/java/cn/edu/whut/sept/zuul/GameEngineTest.java) 验证整行解析和派发。[CommandRegistryTest](../../src/test/java/cn/edu/whut/sept/zuul/CommandRegistryTest.java) 用 `echo` 检查帮助同步、注册表隔离、重复注册和未知输入。三参数重载允许注册时一并传入用法，原两参数形式默认展示命令名。查询 `help back` 只读取说明，不执行返回。[HelpTopicTest](../../src/test/java/cn/edu/whut/sept/zuul/HelpTopicTest.java) 逐个检查内置命令，并用一旦执行就抛出异常的测试处理器验证查询无副作用。`save`、`load`、`font`、`stats` 还需访问存储或计时器，由 [SessionAction](../../src/main/java/cn/edu/whut/sept/zuul/SessionAction.java) 校验参数，再交给引擎执行会话操作。新增这类操作还要定义相应的引擎行为。

## SQLite 数据模型

[SaveSchema.install](../../src/main/java/cn/edu/whut/sept/zuul/SaveSchema.java) 创建三张表。下列 ER 图采用信息工程记法，星号表示非空，PK 标明主键列。虚线按玩家名表示应用层关联，SQLite 未声明外键。每个已开始的玩家会话对应一行自动进度、至多三行手动进度和至多一行字号设置。

![自动进度、手动档和字号的逻辑关联](uml/er-saves.svg)

[编辑图源](uml/er-saves.puml) · [制图依据与复现](uml/README.md)

| 数据 | 写入和恢复规则 |
| --- | --- |
| `player` 与 `slot` | 自动档按玩家名覆盖。手动档以二者为复合主键。程序内部用 0 指代自动档，手动表只接受 1 至 3。 |
| `room_id` 与 `progress` | 当前位置单独存储。JSON 包含 `history`、`inventory`、`journey` 和 `story`。返回路径按先后顺序保存房间标识，读档时映射到[当前地图](../../src/main/resources/campus.json)，避免递归保存房间出口。 |
| `saved_at` | 新记录写入 Unix 纪元毫秒。旧数据缺少时间时保留空值。累计游玩时间由引擎单独计算，关闭进程期间不累加。 |
| `font_size` | 未设定时显示 14 号字。手动读档及新游戏均保留当前玩家的字号。 |

旧版单手动档通过一次事务迁移到一号槽。新游戏仅替换本人的自动档。覆盖手动档前会在同一事务中验证目标槽位，损坏的记录不能充当空槽，其他槽位仍能使用。详见 [SaveSchemaTest](../../src/test/java/cn/edu/whut/sept/zuul/SaveSchemaTest.java) 和 [ConsoleRestartTest](../../src/test/java/cn/edu/whut/sept/zuul/ConsoleRestartTest.java)。

## 跨进程续玩与通关

下面跟踪[第一段输入](../testing/desktop-before.txt)和[重启后的输入](../testing/desktop-after.txt)。两个 JVM 使用相同的玩家名和数据库文件。第二次启动后先向西移到办公室，再读一号档。第一次运行在配电室维修并执行 `save 1`，随后退出。下图从第二次点击“继续游戏”后开始，省略界面刷新和线程调度。这个绕行能区分“恢复了手动档”和“一直停在配电室”两种情况。

![重启后恢复自动档并读回一号档的两种结果](uml/current-resume.svg)

[编辑图源](uml/current-resume.puml) · [制图依据与复现](uml/README.md)

读档和自动档写回是先后两次存储操作。写回失败分支由 [NumberedSaveTest](../../src/test/java/cn/edu/whut/sept/zuul/NumberedSaveTest.java) 单独验证。下图以首次通关为活动终点。为展示前置条件，图中把两条线索放到维修之后，验收脚本在维修前已取得线索。维修本身只检查调查记录、仓库开启情况和两件物资，存读档也不属于通关条件。

![恢复供电、解锁和首次结算的条件](uml/current-story.svg)

[编辑图源](uml/current-story.puml) · [制图依据与复现](uml/README.md)

沿这一条验收路线，桌面和控制台均用 28 步探索 11 个场景，未经过可选的传送室。首次恢复系统时，`Score` 固定当时的步数、探索率、耗时和成就。`stats` 可回看这份成绩，`quit` 才结束会话。[PuzzleTest](../../src/test/java/cn/edu/whut/sept/zuul/PuzzleTest.java) 检查门禁、缺件和错码等条件，[EndingTest](../../src/test/java/cn/edu/whut/sept/zuul/EndingTest.java) 检查重启、全探索与首次成绩。
