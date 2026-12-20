# UML 图集与制图依据

2026 年 12 月 20 日按三个源码快照核对并重绘。图内只放模型元素和必要的交互说明。项目说明和图注放在各阶段设计页，便于在实验报告中另行编号。

## 阅读依据

先查阅 OMG [UML 2.5.1 规范页](https://www.omg.org/spec/UML/2.5.1/)及其[规范正文](https://www.omg.org/spec/UML/2.5.1/PDF)，再对照 PlantUML 项目的官方语法文档。OMG 制定建模语言，本项目选择 PlantUML 官方发行版出图。以下章节号按规范正文编排。

| 视图 | UML 2.5.1 条款 | 在本项目中的用法 |
| --- | --- | --- |
| [类与接口](https://plantuml.com/class-diagram) | 7.5.4、9.4.4、9.5.4、9.6.4、10.4.4、11.4.4 | 类名、属性、操作分栏。用 `+`、`-`、`~` 表示公共、私有和包级可见性。静态成员加下划线。接口实现使用指向接口的虚线空心三角。 |
| 关系与数量 | 7.7.4、11.5.4 | 实线表示结构关联，箭头表示可导航端。虚线依赖从使用者指向被使用者。仅标有证据的多重性，省略端不推断数量。局部变量与共享对象均不据此推断组合。 |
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
