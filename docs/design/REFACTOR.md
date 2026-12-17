# 从命令分派到双窗口同步

V05–V09 把一条移动命令拆为三个步骤。命令处理器找出目标房间，引擎在保存成功后更新位置，服务器再通知两个窗口。控制台和桌面客户端共用相同的移动规则。

## 1. 重构前后的职责

对照[原版六类 UML](ORIGINAL.md#2-原始-uml-类图)，原版 `Game` 在一个类中创建地图、读取指令、选择分支并修改位置。新增命令要同时改动 `CommandWords` 和 `Game.processCommand()`。

| 关注点 | 原版 | V09 |
| --- | --- | --- |
| 输入 | `Parser` 直接读控制台，最多保留两个词 | `Game` 或服务器读取一行，`Parser` 保留全部参数 |
| 命令 | 词表负责识别，条件链负责执行 | `CommandRegistry` 统一识别、分派并提供帮助列表 |
| 位置 | `Game.currentRoom` 记录唯一位置 | 每个连接持有独立的 `GameEngine`，引擎维护 `GameState` |
| 地图 | `Game.createRooms()` 直接连接五个房间 | `CampusMap` 校验[地图配置](../../src/main/resources/campus.json)及有向可达性 |
| 输出 | 命令执行时直接打印 | `CommandResult` 携带房间、消息和结束标志，调用方决定如何展示 |

### 图 1　V09 命令分派类图

```mermaid
classDiagram
    direction TB
    Game --> GameEngine
    GameEngine --> GameState
    GameEngine --> Parser
    GameEngine --> CommandRegistry
    Parser --> CommandRegistry
    CommandRegistry --> GameCommand
    class GameCommand {
        <<interface>>
        +execute(Room, Command)
    }
    GameCommand <|.. GoCommand
    GameCommand <|.. HelpCommand
    GameCommand <|.. QuitCommand
```

图中保留命令分派主路径。实线表示字段引用，虚线空心三角表示实现接口。`HelpCommand` 还持有同一注册表，执行时调用 `names()` 获取命令列表。[注册表测试](../../src/test/java/cn/edu/whut/sept/zuul/CommandRegistryTest.java)只注册一次测试命令 `echo`，再分别检查识别、执行和帮助输出，另行验证重名命令不能覆盖 `quit`。

## 2. 一次移动如何对两个窗口生效

以同一台电脑上的两个窗口为例。甲和乙均在校园正门，甲输入 `go south`。服务器将命令交给甲的引擎。`GoCommand` 查找南侧出口并返回实验室，随后引擎通过保存回调调用 `PositionStore.save`。

### 图 2　联机移动与保存时序

```mermaid
sequenceDiagram
    participant A as 窗口甲
    participant B as 窗口乙
    participant S as 服务器
    participant E as 甲的引擎
    participant D as 位置库
    A->>S: go south
    S->>E: 执行命令
    E->>D: 保存 lab
    alt 保存成功
        D-->>E: 写入完成
        E->>E: 更新位置
        E-->>S: 到达实验室
        S-->>A: 甲进入实验室
        S-->>B: 同步甲的位置
    else 保存失败
        D-->>E: 写入异常
        E-->>S: 取消移动
        S-->>A: 提示保存失败
    end
```

- **成功时**，两份 `GameSnapshot` 都包含甲在实验室、乙在正门的位置表。甲看到实验室及其出口，乙仍看到正门及其出口。服务器分别将快照放入各连接的发送队列，两个窗口收到消息的先后顺序没有保证。
- **失败时**，甲的引擎保留原位置，服务器只回复甲。无效方向和 `help` 同样只回复请求者，且不会触发位置写入。

可对照[位置存储测试](../../src/test/java/cn/edu/whut/sept/zuul/PositionStoreTest.java)的 `failedWriteCancelsTheMove` 和[服务器测试](../../src/test/java/cn/edu/whut/sept/zuul/GameServerTest.java)中的双客户端场景复核。V09 的服务端仅监听 `127.0.0.1`，SQLite 按玩家名保存房间标识。使用同名重新连接会恢复上次成功保存的位置，V16 已能恢复单人背包、历史与任务状态。账号认证暂缓，后续优先完善[多槽存档与设置](../requirements/REQUIREMENTS.md#五项重点扩展)。
