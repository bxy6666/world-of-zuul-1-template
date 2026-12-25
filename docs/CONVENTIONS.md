# Java 编码与测试约定

本项目用 Java 17 编译和运行，源码、配置文件和文档使用 UTF-8。生产代码与测试按相同包路径组织，保留原始包名前缀 `cn.edu.whut.sept.zuul`。

## 代码结构

- 类和接口使用大驼峰命名，方法和变量使用小驼峰命名，常量使用大写字母及下划线。布尔查询优先使用 `is`、`has` 或 `can` 开头的动词短语。
- 缩进使用四个空格，花括号和声明同行，分支与循环使用花括号。每行尽量控制在 120 个字符内，拆行时按逻辑分组。
- 单个方法围绕一个可说明的操作组织。把解析输入、应用游戏规则和显示结果分开，界面不能绕过引擎直接修改游戏状态。
- 字段默认私有，尽量用 `final` 表明稳定的引用。共享数据提供只读视图或副本，变更从明确的操作入口进入。
- 指定文本文件和网络消息的字符集。用 try-with-resources 关闭当前方法拥有的文件和连接，调用方提供的全局输入输出流由调用方管理。
- 输入无效时给出可操作的提示并保持状态一致。处理异常时保留原因，日志中不包含密码、令牌和个人账号信息。

## 注释及文档

- 用 `package-info.java` 概括包职责。在类、构造方法和公共接口上写 Javadoc，说明调用者需要了解的行为、约束和副作用。
- 用 `@param` 标明参数含义与单位，用 `@return` 解释返回值和空值含义，必要时用 `@throws` 说明失败条件。对状态迁移、边界处理和实现取舍写简短行内注释。
- 保留模板作者署名。重构时同步修正旧注释，尤其检查方法提前返回、无效输入和状态保持等容易与说明不一致的分支。

从 `v0.6.0` 起，每项源码更新按[两项专项提交要求](DEVELOPMENT_PLAN.md#每版的设计优化与源码标注)分别验收设计优化和源码标注。审阅本次涉及的包、类、方法与参数，按职责和行为变化更新 Javadoc。对关键代码片段及语句使用 `//` 或 `/* … */` 说明原因。例如，返回多步时要先检查整段路径，以免中途遇到门禁后丢失已经弹出的历史记录。

在 Windows 项目根目录运行 [`.\scripts\verify.ps1`](../scripts/verify.ps1) 执行 Maven 验证和严格 Javadoc 检查。脚本与 [GitHub Actions](../.github/workflows/java.yml) 均通过 Maven 获取测试依赖，使用 `-private -Xdoclint:all -Werror` 检查游戏源码、JUnit 测试和桌面验收程序。打开 `target/apidocs/index.html` 可以对照查看命令实现及其测试。评审时还需对照源码检查参数单位、失败条件与状态变化是否准确。

## 回归测试

测试方法名描述操作和可观察结果，每例独立创建状态。用对象级测试定位规则错误，再用脚本驱动控制台验证调用链。

| 测试类 | 基线行为 | 后续扩展时保留的检查 |
| --- | --- | --- |
| `CommandTest` | 三个合法词、非法词、参数存在性 | 原始命令依然可识别，缺少参数与未知命令可区分 |
| `RoomTest` | 空出口、有向连接、同方向覆盖 | 不依赖散列表遍历顺序，检查实际目的房间 |
| `ConsoleTest` | 两词解析、帮助、原五房间往返、失败移动和退出 | 失败后可继续游戏，合法退出停止读取，原地图路线仍可走通 |

v0.2.0 起，`Parser` 接受一行文本，保留全部参数。`go` 要求一个方向，`quit` 不接受参数。v1.0.0 起，`help` 可附带一个命令名，例如 `help back`。测试用 `say` 处理器验证多词及中文输入。控制台测试通过 `StringReader` 和独立输出流运行，输入结束和合法退出都可以结束循环。打包后仍用原始输入文件验证 Main 和实际控制台。

### 桌面与命令一致性

- 方向、物品和任务操作沿用引擎命令。按钮应标明对应指令，探索记录保留实际输入、命令结果与失败原因。`look` 和 `items` 的详情可在展开记录里核对。取消确认时不提交命令。
- 修改桌面后，在有图形会话的环境运行 [`verify-desktop.ps1`](../scripts/verify-desktop.ps1)。检查最小窗口、18 号字、键盘焦点、关闭动效与存档重启，按[验收记录](testing/V28-DESKTOP.md)核对结果。
- 界面截图从实际运行的游戏中采集，保留操作与反馈，不在图内叠加图题。更新[截图索引](screenshots/README.md)时标明适用日期，历史图与当前操作分开引用。

## 提交前检查

1. 在项目根目录运行 Windows 的 `.\mvnw.cmd clean verify` 或 Linux、macOS 的 `./mvnw clean verify`。
2. 检查测试汇总和 `target/surefire-reports/` 中的失败详情。修复缺陷时保留能够重现问题的用例。
3. 使用 `git diff --cached --check` 检查选定修改，确认未混入构建产物、运行中的数据库和本机专属路径。

## 自动质量检查

从仓库根目录运行。Windows 的 `scripts/verify.ps1` 依次执行 Maven、覆盖率门槛和严格 Javadoc。Linux 和 macOS 可用以下命令复验。覆盖率脚本使用 Python 3 标准库。

```sh
./mvnw -B -ntp clean verify
python3 scripts/coverage.py
javadoc -classpath "$(cat target/javadoc-classpath.txt)" \
  -quiet -private -Xdoclint:all -Werror -encoding UTF-8 -docencoding UTF-8 -charset UTF-8 \
  -d target/apidocs -sourcepath src/main/java:src/test/java \
  -subpackages cn.edu.whut.sept.zuul scripts/desktop/SoloProbe.java
```

| 检查 | 范围和通过条件 | 本地结果 |
| --- | --- | --- |
| JUnit | 测试全部通过，覆盖命令、地图、存档、回环连接和离屏绘制 | `target/surefire-reports/` |
| Checkstyle | 按[项目规则](../config/checkstyle.xml)检查生产与测试源码的命名、导入、花括号、控制流等，违规数为零 | `target/checkstyle-result.xml` |
| SpotBugs | 以 Max 分析生产类，High 优先级问题为零。该门槛不表示没有中低优先级提示 | `target/spotbugsXml.xml` |
| JaCoCo | 浏览逐行标记与未走到的分支。由[脚本](../scripts/coverage.py)核对下表的三个门槛 | `target/site/jacoco/index.html` |

| 范围 | 源码口径 | 行覆盖率 | 分支覆盖率 |
| --- | --- | --- | --- |
| 核心 | 23 个源文件，包含解析、命令分派、会话引擎、房间、玩家、物品、剧情、任务、结算 | ≥ 90% | ≥ 80% |
| 业务 | 核心加上 GameSnapshot、InventoryView、ManualSlot、PositionStore、SaveSchema 和 SaveView | ≥ 80% | 展示 |
| 全项目 | 所有生产代码，包括入口、控制台、Socket 和 Swing | 展示 | 展示 |

以 XML 中每个源文件的行号统计，内部类在同一源码行上只计一次。有可执行指令的行进入分母，至少执行一条指令计作覆盖。分支按已走到的选择数除以全部选择数。门槛使用取整前的计数比较。缺失报告或遗漏可执行源文件会失败。只有抽象方法的 GameCommand 没有可执行行。

常规覆盖率只记录 Surefire 测试虚拟机实际执行的生产代码。外部 Java 进程的结果由断言和系统测试日志单独验证。工作区路径含中文时，代理和数据文件使用相对路径。代理仅复制到 target 供测试使用，不进入游戏包。CI 把各项结果保存在 java-verification 构件中。
