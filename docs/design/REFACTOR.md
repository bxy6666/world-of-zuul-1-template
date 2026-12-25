# 从命令分派到双窗口同步

v0.2.0 把一条移动命令拆为三个步骤。命令处理器找出目标房间，引擎在保存成功后更新位置，服务器再通知两个窗口。控制台和桌面客户端共用相同的移动规则。

## 1. 重构前后的职责

对照[原版六类 UML](ORIGINAL.md#2-原始-uml-类图)，原版 `Game` 在一个类中创建地图、读取指令、选择分支并修改位置。新增命令要同时改动 `CommandWords` 和 `Game.processCommand()`。

| 关注点 | 原版 | v0.2.0 |
| --- | --- | --- |
| 输入 | `Parser` 直接读控制台，最多保留两个词 | `Game` 或服务器读取一行，`Parser` 保留全部参数 |
| 命令 | 词表负责识别，条件链负责执行 | `CommandRegistry` 统一识别、分派并提供帮助列表 |
| 位置 | `Game.currentRoom` 记录唯一位置 | 每个连接持有独立的 `GameEngine`，引擎维护 `GameState` |
| 地图 | `Game.createRooms()` 直接连接五个房间 | `CampusMap` 校验[v0.2.0 五房间地图](https://github.com/bxy6666/world-of-zuul-1-template/blob/v0.2.0/src/main/resources/campus.json)及有向可达性 |
| 输出 | 命令执行时直接打印 | `CommandResult` 携带房间、消息和结束标志，调用方决定如何展示 |

### 图 1　v0.2.0 命令分派类图

![v0.2.0 命令注册、解析与接口实现](uml/refactor-dispatch.svg)

[编辑图源](uml/refactor-dispatch.puml) · [制图依据与复现](uml/README.md)

对应 [v0.2.0 源码](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0/src/main/java/cn/edu/whut/sept/zuul)。图中保留命令分派主路径。实线表示字段引用，虚线空心三角表示实现接口。`HelpCommand` 还持有同一注册表，执行时调用 `names()` 获取命令列表。[v0.2.0 注册表测试](https://github.com/bxy6666/world-of-zuul-1-template/blob/v0.2.0/src/test/java/cn/edu/whut/sept/zuul/CommandRegistryTest.java)只注册一次测试命令 `echo`，再分别检查识别、执行和帮助输出，另行验证重名命令不能覆盖 `quit`。

## 2. 一次移动如何对两个窗口生效

以同一台电脑上的两个 DesktopClient 窗口为例。甲和乙均在校园正门，甲输入 `go south`。服务器将命令交给甲的引擎。`GoCommand` 查找南侧出口并返回实验室，随后引擎通过保存回调调用 `PositionStore.save`。

### 图 2　联机移动与保存时序

![v0.2.0 移动的成功广播与失败回退](uml/refactor-move.svg)

[编辑图源](uml/refactor-move.puml) · [制图依据与复现](uml/README.md)

- **成功时**，两份 `GameSnapshot` 都包含甲在实验室、乙在正门的位置表。甲看到实验室及其出口，乙仍看到正门及其出口。服务器分别将快照放入各连接的发送队列，两个窗口收到消息的先后顺序没有保证。
- **失败时**，甲的引擎保留原位置，服务器只回复甲。无效方向和 `help` 同样只回复请求者，且不会触发位置写入。

可对照 v0.2.0 [位置存储测试](https://github.com/bxy6666/world-of-zuul-1-template/blob/v0.2.0/src/test/java/cn/edu/whut/sept/zuul/PositionStoreTest.java)的 `failedWriteCancelsTheMove` 和[服务器测试](https://github.com/bxy6666/world-of-zuul-1-template/blob/v0.2.0/src/test/java/cn/edu/whut/sept/zuul/GameServerTest.java)中的双客户端场景复核。服务端仅监听 `127.0.0.1`，SQLite 按玩家名保存房间标识。同名重连会恢复上次成功保存的位置。

v0.5.0 已能恢复单人背包、历史与任务状态。v0.7.0 增加[三个手动档与按玩家保存的字号](FINAL.md#sqlite-数据模型)，v1.0.0 增加只读的 `save list` 查询。本机双窗口仍只同步位置，账号认证与局域网协作暂缓。
