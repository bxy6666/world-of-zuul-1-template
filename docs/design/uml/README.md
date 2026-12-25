# UML 图集与制图依据

2026 年 12 月 20 日核对模板、命令重构和核心玩法三个阶段，12 月 21 日补充 v1.0.0 桌面结构。图集包含 10 张 UML 图和 1 张存档 ER 图。图内只放模型元素和必要的交互说明。项目说明和图注放在各阶段设计页，便于在实验报告中另行编号。

## 按源码快照查图

[模板分析](../ORIGINAL.md) · [v0.2.0 重构](../REFACTOR.md) · [当前设计](../FINAL.md)

| 快照 | 矢量图 | 图源 | 核对重点 |
| --- | --- | --- | --- |
| 模板 9c68839 | [原始六类](original-classes.svg) | [PUML](original-classes.puml) | Main 创建 Game，Game 持有 Parser 和当前位置，Room 通过出口引用相邻房间。 |
| 模板 9c68839 | [原始活动](original-play.svg) | [PUML](original-play.puml) | 区分输入流结束、带参 quit 和正常退出。 |
| v0.2.0 | [命令模式](refactor-dispatch.svg) | [PUML](refactor-dispatch.puml) | 三个处理器实现接收 Room 的接口，帮助命令持有同一张注册表。 |
| v0.2.0 | [联机移动](refactor-move.svg) | [PUML](refactor-move.puml) | Checkpoint 成功返回后才提交移动，两个连接分别发出快照。 |
| v1.0.0 候选 | [逻辑组件](current-components.svg) | [PUML](current-components.puml) | 三种入口共用会话引擎，存储适配器负责装配保存回调。 |
| v1.0.0 候选 | [命令分派](current-dispatch.svg) | [PUML](current-dispatch.puml) | 处理器接收 Player，Entry 同时保存用法和处理器。 |
| v1.0.0 候选 | [玩家快照](current-player.svg) | [PUML](current-player.puml) | 旅行历史允许重复，首次成绩可空。 |
| v1.0.0 候选 | [重启后读档](current-resume.svg) | [PUML](current-resume.puml) | 只展示已找到一号档的路径，自动档写回失败时保留原状态。 |
| v1.0.0 候选 | [主线活动](current-story.svg) | [PUML](current-story.puml) | 维修与授权有不同的前置条件。 |
| v1.0.0 · 桌面优化 | [地图与近景](current-desktop.svg) | [PUML](current-desktop.puml) | 窗口保存最新快照，双视图、侧边罗盘与场景操作共享命令入口。 |
| v1.0.0 候选 · 非 UML | [存档 ER](er-saves.svg) | [PUML](er-saves.puml) | 以玩家名逻辑关联，未在数据库声明外键。 |

## 阅读依据

先查阅 OMG [UML 2.5.1 规范页](https://www.omg.org/spec/UML/2.5.1/)及其[规范正文](https://www.omg.org/spec/UML/2.5.1/PDF)，再对照 PlantUML 项目的官方语法文档。OMG 制定建模语言，本项目选择 PlantUML 官方发行版出图。以下章节号按规范正文编排。

| 视图 | UML 2.5.1 条款 | 在本项目中的用法 |
| --- | --- | --- |
| [类与接口](https://plantuml.com/class-diagram) | 7.5.4、9.4.4、9.5.4、9.6.4、10.4.4、11.4.4 | 类名、属性、操作分栏。用 `+`、`-`、`~` 表示公共、私有和包级可见性。静态成员加下划线。接口实现使用指向接口的虚线空心三角。 |
| 关系与数量 | 7.7.4、11.5.4 | 实线表示结构关联，箭头表示可导航端。虚线依赖从使用者指向被使用者。仅标有证据的多重性，省略端不推断数量。实心菱形标在负责部件生命周期的整体端，地图由窗口传入舞台，画为单向关联。实线空心三角从地图和房间指向共同父类。 |
| [活动](https://plantuml.com/activity-diagram-beta) | 15.2.4、15.3.4，图 15.27、15.28、15.32–15.34 | 实心圆为起点，圆角矩形表示动作，菱形作判定或合流，方括号表示守卫条件。靶心终止本图所描述的活动。 |
| [交互](https://plantuml.com/sequence-diagram) | 17.3.4、17.4.4、17.6.4、17.8 | 生命线按参与实例或角色标识。同步调用用实心箭头，异步通知用开放箭头，返回用虚线。互斥情形用 alt，并行发送用 par。 |
| [组件](https://plantuml.com/component-diagram) | 11.6.4、7.7.4 | 带组件图标的矩形代表逻辑模块。依赖表示使用关系，不表示调用时序或独立部署。 |

图是面向具体场景的投影。省略构造方法、无关成员和外围调用。Java 的基本类型和 `void` 沿用源码名称。活动和交互图按正文段落命名，省略外层图框。数据库另采用[信息工程 ER 记法](https://plantuml.com/ie-diagram)，与 UML 分开阅读。

## 本地重新出图

从 [PlantUML 官方下载页](https://plantuml.com/download)或 [Maven Central](https://repo.maven.apache.org/maven2/net/sourceforge/plantuml/plantuml/1.2026.10/plantuml-1.2026.10.jar) 获取 1.2026.10 版 JAR。将其放在仓库外。脚本校验发行文件 SHA-256，再调用[官方命令行](https://plantuml.com/command-line)从本地源文件渲染。无需上传源码到在线服务。

在仓库根目录执行，示例假定 JAR 放在相邻目录。需要 Python 3、Java 和可用的 Graphviz。

```powershell
python scripts/render_uml.py ../plantuml-1.2026.10.jar --png target/uml-png
python scripts/render_uml.py ../plantuml-1.2026.10.jar --check
```

- 每张图的 `.puml` 与公用 [theme.iuml](theme.iuml) 放在同一目录。调整源码后重新生成 SVG，避免手工改导出文件。
- SVG 供 GitHub 浏览，PNG 按四倍尺寸输出供正文排版。插入时锁定比例，宽图可用 15 cm，纵向图按版心高度缩放。图中没有另加题头或图注。
- 本次基准环境为 Windows、JDK 17.0.2、Microsoft YaHei 和 PlantUML 1.2026.10。跨系统时字体度量或 Graphviz 版本可能改变布局，逐字节检查在相同环境运行。
