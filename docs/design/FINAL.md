# 校园迷踪的引擎与存档设计

在实验室拾取一件物品后，玩家可以回到正门、关闭游戏，再从桌面继续。三次操作要求保存不同的数据。移动要记住来路，拾取要同时更新背包和地面，重启要从数据库重建整局进度。项目把这些变化收拢到同一份玩家快照，供控制台和图形界面复用。

[原始六类与 UML](ORIGINAL.md) · [早期重构与本机通信](REFACTOR.md) · [校园地图](MAP.md) · [验收路线](../testing/DAY06.md)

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

下图沿一次输入的方向阅读。单人窗口通过后台线程顺序提交操作，界面从已确认的状态刷新。双窗口演示通过回环地址接入本机服务，服务端为每位玩家恢复各自的会话。

```mermaid
flowchart TB
    C["控制台 Game"] --> E["GameEngine"]
    W["校园窗口 CampusWindow"] --> S["单人 SoloDesktop"]
    W --> D["演示 DesktopClient"]
    D -->|"本机 Socket"| G["GameServer"]
    S --> E
    G --> E
    E --> R["命令表与处理器"]
    E -->|"自动保存与手动槽位"| P["PositionStore"]
    P --> DB[("SQLite")]
```

- **输入和反馈**　控制台打印 `CommandResult` 的消息。[SoloDesktop](../../src/main/java/cn/edu/whut/sept/zuul/SoloDesktop.java) 把已提交的玩家状态、背包、进度摘要和操作消息装入 [GameSnapshot](../../src/main/java/cn/edu/whut/sept/zuul/GameSnapshot.java)。窗口从快照绘制地图、路线和按钮。
- **位置演示**　[GameServer](../../src/main/java/cn/edu/whut/sept/zuul/GameServer.java) 只监听 `127.0.0.1`。客户端先发玩家名，再逐行发送命令。服务端逐行返回 JSON 快照。在线位置可见，背包、任务和存档属于本人，演示不包含账号认证和组队协作。
- **存储选择**　无参控制台使用空的自动保存回调和进程内手动槽位。持久化模式通过 [PositionStore](../../src/main/java/cn/edu/whut/sept/zuul/PositionStore.java) 注入保存回调和 `ManualSlot` 实现。测试可单独替换回调，模拟写入失败。

## 核心 UML 与命令扩展

图中只保留命令分派和玩家状态这两条关系。实线箭头表示持有引用，虚线箭头表示调用时创建或使用，空心三角表示实现接口。

```mermaid
classDiagram
    direction TB
    class GameEngine {
        +execute(String line) CommandResult
        +state() GameState
    }
    class Parser {
        +parse(String line) Command
    }
    class CommandRegistry {
        +register(String word, GameCommand handler) void
        +dispatch(Player player, Command input) CommandResult
        +names() String
    }
    class GameCommand {
        <<interface>>
        +execute(Player player, Command input) CommandResult
    }
    GameEngine --> Parser
    GameEngine --> CommandRegistry
    GameEngine --> GameState
    Parser --> CommandRegistry
    Parser ..> Command
    CommandRegistry --> "0..*" GameCommand
    GameCommand <|.. GoCommand
    GameCommand <|.. BackCommand
    GameCommand <|.. SessionAction
    GameState --> "1" Player
    Player --> Room : room
    Player --> Inventory
    Player --> Journey
    Player --> Story
```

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

[SaveSchema.install](../../src/main/java/cn/edu/whut/sept/zuul/SaveSchema.java) 创建三张表。图中的虚线按玩家名表示应用层关联，SQLite 未声明外键。每个已开始的玩家会话对应一行自动进度、至多三行手动进度和至多一行字号设置。

```mermaid
erDiagram
    player_positions ||..o{ manual_saves : "同名玩家的手动进度"
    player_positions ||..o| player_settings : "同名玩家的字号"
    player_positions {
        TEXT player PK
        TEXT room_id
        TEXT progress "可空"
        INTEGER saved_at "可空"
    }
    manual_saves {
        TEXT player PK
        INTEGER slot PK "1 至 3"
        TEXT room_id
        TEXT progress
        INTEGER saved_at "可空"
    }
    player_settings {
        TEXT player PK
        INTEGER font_size "14、16 或 18"
    }
```

| 数据 | 写入和恢复规则 |
| --- | --- |
| `player` 与 `slot` | 自动档按玩家名覆盖。手动档以二者为复合主键。程序内部用 0 指代自动档，手动表只接受 1 至 3。 |
| `room_id` 与 `progress` | 当前位置单独存储。JSON 包含 `history`、`inventory`、`journey` 和 `story`。返回路径按先后顺序保存房间标识，读档时映射到[当前地图](../../src/main/resources/campus.json)，避免递归保存房间出口。 |
| `saved_at` | 新记录写入 Unix 纪元毫秒。旧数据缺少时间时保留空值。累计游玩时间由引擎单独计算，关闭进程期间不累加。 |
| `font_size` | 未设定时显示 14 号字。手动读档及新游戏均保留当前玩家的字号。 |

旧版单手动档通过一次事务迁移到一号槽。新游戏仅替换本人的自动档。覆盖手动档前会在同一事务中验证目标槽位，损坏的记录不能充当空槽，其他槽位仍能使用。详见 [SaveSchemaTest](../../src/test/java/cn/edu/whut/sept/zuul/SaveSchemaTest.java) 和 [ConsoleRestartTest](../../src/test/java/cn/edu/whut/sept/zuul/ConsoleRestartTest.java)。

## 跨进程续玩与通关

下面跟踪[第一段输入](../testing/desktop-before.txt)和[重启后的输入](../testing/desktop-after.txt)。两个 JVM 使用相同的玩家名和数据库文件。第二次启动后先向西移到办公室，再读一号档。这个绕行能区分“恢复了手动档”和“一直停在配电室”两种情况。

```mermaid
sequenceDiagram
    participant A as 首次启动
    participant DB as SQLite 存档
    participant B as 再次启动
    A->>DB: 维修成功，自动保存配电室进度
    A->>DB: save 1，检查并提交一号档
    DB-->>A: 已保存
    Note over A: quit，进程退出
    B->>DB: resume，读取同名玩家自动档
    DB-->>B: 配电室，已恢复供电
    B->>DB: go west，自动档更新为办公室
    B->>DB: load 1，读取手动档
    DB-->>B: 配电室快照
    B->>DB: 校验后写回自动档
    alt 写回成功
        B->>B: 替换当前状态，继续解谜
    else 写回失败
        B->>B: 保留办公室进度，提示失败
    end
```

读档和自动档写回是先后两次存储操作。写回失败分支由 [NumberedSaveTest](../../src/test/java/cn/edu/whut/sept/zuul/NumberedSaveTest.java) 单独验证。下图展示成功路径中的一次完整主线，取得两条线索和维修物资的先后顺序可以调整。

```mermaid
flowchart TD
    A["正门出发，向实验室值班员询问故障"] --> B["从办公室取卡，在酒吧打开仓库"]
    B --> C["取保险丝和工具箱，查阅笔记和馆藏"]
    C --> D{"配电室维修条件齐全？"}
    D -->|"否"| E["按提示补齐物资或调查记录"]
    E --> D
    D -->|"是"| F["消耗保险丝，保留工具箱，恢复供电"]
    F --> G["保存、重启并读回一号档"]
    G --> H{"数据中心的线索和密码正确？"}
    H -->|"否"| I["核对笔记和馆藏顺序"]
    I --> H
    H -->|"是"| J["进入中央控制室，执行 use console"]
    J --> K["保存首次成绩，允许继续探索"]
```

沿这一条验收路线，桌面和控制台均用 28 步探索 11 个场景，未经过可选的传送室。首次恢复系统时，`Score` 固定当时的步数、探索率、耗时和成就。`stats` 可回看这份成绩，`quit` 才结束会话。[PuzzleTest](../../src/test/java/cn/edu/whut/sept/zuul/PuzzleTest.java) 检查门禁、缺件和错码等条件，[EndingTest](../../src/test/java/cn/edu/whut/sept/zuul/EndingTest.java) 检查重启、全探索与首次成绩。
