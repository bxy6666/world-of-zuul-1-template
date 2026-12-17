# 原始工程分析

本文记录 [模板提交 9c68839 的源码](https://github.com/bxy6666/world-of-zuul-1-template/tree/9c688399fe804257567817fe9840b65fcbd81d23/src/cn/edu/whut/sept/zuul)。图和行为表均由原版代码推导，后续测试应逐项核实。新增功能的期望行为见[需求与验收](../requirements/REQUIREMENTS.md)。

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

实线表示对象持有的引用，虚线表示创建或短期使用。图中省略构造方法和部分私有显示方法。`Room` 的自关联表示一间房可以指向多个相邻房间。

```mermaid
classDiagram
    direction LR
    class Main {
        +main(String[] args) void$
    }
    class Game {
        -Parser parser
        -Room currentRoom
        -createRooms() void
        +play() void
        -processCommand(Command command) boolean
        -goRoom(Command command) void
        -quit(Command command) boolean
    }
    class Parser {
        -CommandWords commands
        -Scanner reader
        +getCommand() Command
        +showCommands() void
    }
    class CommandWords {
        -String[] validCommands$
        +isCommand(String aString) boolean
        +showAll() void
    }
    class Command {
        -String commandWord
        -String secondWord
        +getCommandWord() String
        +getSecondWord() String
        +isUnknown() boolean
        +hasSecondWord() boolean
    }
    class Room {
        -String description
        -HashMap exits
        +setExit(String direction, Room neighbor) void
        +getExit(String direction) Room
        +getShortDescription() String
        +getLongDescription() String
    }
    Main ..> Game : 创建并运行
    Game --> "1" Parser : parser
    Game --> "1" Room : currentRoom
    Game ..> Command : 分派
    Parser --> "1" CommandWords : commands
    Parser ..> Command : 创建
    Room --> "0..*" Room : exits
```

`Game.createRooms()` 使用局部变量创建五个房间。方法返回后，`currentRoom` 和各房间的出口引用共同保持整张地图可达。`Room.setExit` 只写入一个方向，反向出口必须单独设置，同一方向再次写入会覆盖旧值。

| 房间变量 | 场景 | 北 north | 东 east | 南 south | 西 west |
| --- | --- | --- | --- | --- | --- |
| `outside` | 校园正门，起点 | — | theater | lab | pub |
| `theater` | 阶梯教室 | — | — | — | outside |
| `pub` | 校园酒吧 | — | outside | — | — |
| `lab` | 计算机实验室 | outside | office | — | — |
| `office` | 管理办公室 | — | — | — | lab |

## 3. 程序执行流程

```mermaid
flowchart TD
    A["Main.main 创建 Game"] --> B["创建五个房间和八个有向出口，起点为 outside"]
    B --> C["创建 Parser，调用 play 并显示欢迎信息"]
    C --> D["显示提示符，读取一行"]
    D -->|到达输入流末尾| E["原版 nextLine 抛出异常"]
    D -->|有输入行| F["取前两个词，校验首词，生成 Command"]
    F --> G{"processCommand"}
    G -->|未知或空行| H["提示无法识别"]
    G -->|help| I["显示帮助和有效命令"]
    G -->|go| J{"提供方向且出口存在？"}
    J -->|是| K["更新 currentRoom 并显示房间"]
    J -->|否| L["提示缺少方向或无出口"]
    G -->|quit| M{"有第二个词？"}
    M -->|是| N["提示退出命令参数不合法"]
    M -->|否| O["返回 true，跳出循环，显示告别信息"]
    H --> D
    I --> D
    K --> D
    L --> D
    N --> D
```

## 4. 原版行为与回归样例

各行均从新游戏开始。箭头表示依次输入多行。出口存储在 `HashMap` 中，断言应比较出口集合，避免依赖遍历顺序。

| 输入 | 根据源码预期的结果 | 关注点 |
| --- | --- | --- |
| `help` | 显示 `go`、`quit`、`help`，仍在正门 | 命令目录 |
| `go south` → `go east` → `go west` → `go north` | 依次经过实验室、办公室、实验室，返回正门 | 双向出口与连续移动 |
| `go` → `go north` → `go east` | 分别提示 `Go where?`、`There is no door!`，最后进入阶梯教室 | 错误后位置保持不变 |
| 空白行、`jump` 或 `GO east` | 均提示无法识别并继续 | 首词区分大小写 |
| `go east extra` | 忽略第三词，进入阶梯教室 | 记录现有行为，后续明确参数规则 |
| `quit now` → `help` → `quit` | 首次提示 `Quit what?`，仍能查看帮助，最后正常退出 | 带参退出不会触发二次确认 |
| 输入流结束且未输入 `quit` | `reader.nextLine()` 可能抛出 `NoSuchElementException` | 待修正，后续应正常结束 |

## 5. 设计问题与取舍

### 如何让新增命令只注册一次

增加 `look` 时，原版需要同时修改 `CommandWords.validCommands` 和 `Game.processCommand()`。只更新前者会出现“帮助里看得到，输入后没有反应”的情况。只更新后者时，解析器会先将命令标成未知。

| 备选方案 | 维护成本与适用范围 |
| --- | --- |
| 将条件链改成 `switch` | 修改量小，仍需同步更新命令词表和中央分派逻辑。 |
| 在枚举项中实现命令 | 可以集中词表和行为，新增命令会持续增加枚举体的职责。 |
| 命令对象与统一注册表 | 每个命令可单独测试，帮助和执行共用一份定义。需要额外维护注册时的重名检查。 |

**拟采用第三种方案。** V05 先把原有三个命令迁移为独立处理器，V06 再让引擎返回结构化结果。用测试专用命令验证注册后可执行、帮助可见、重复注册被拒绝、未知命令不改变状态。P09 用真实的 `look` 验证扩展时无需修改原有分派流程。

### 其他改进点

| 原版证据 | 影响 | 改进与验证 |
| --- | --- | --- |
| `Game` 同时构图、读命令、改位置并打印 | 图形界面和联机服务难以复用规则 | V06 分离引擎与输入输出，用相同输入比较客户端状态变化。 |
| `Parser` 固定两个词且未检查输入流结束 | 多词参数被截断，脚本结束时可能异常退出 | V06 按命令校验参数并保留消息正文，覆盖空白、额外参数、输入流结束。 |
| 地图硬编码在 `createRooms` | 扩图需改控制类，出口遗漏不易定位 | V07 加载地图配置并校验目标引用，P13 校验十二场景可达性。 |
| `Game.currentRoom` 只表示一个位置 | 共用一个世界时无法表达各玩家的独立移动 | P11 引入 `Player`，[双客户端测试](../../src/test/java/cn/edu/whut/sept/zuul/GameServerTest.java)验证甲移动后乙的位置保持不变。 |
| `Game.java` 首段说明位于 `package` 前，退出注释描述了不存在的二次确认 | 生成类文档时可能缺少类说明，行为与文字不一致 | V04 让注释紧邻对应声明，核对生成文档和退出用例。 |
