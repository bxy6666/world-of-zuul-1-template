# 软件工程实践一 · World of Zuul 校园迷踪

## 1　实践目标与版本依据

从 [原始版本 9c68839](https://github.com/bxy6666/world-of-zuul-1-template/tree/9c688399fe804257567817fe9840b65fcbd81d23) 出发。首先记录原版游戏的可观察行为，再分析命令分派、地图与交互的依赖关系。后续每项扩展均需通过测试或可重复的操作验证。

[七天计划](docs/DEVELOPMENT_PLAN.md) · [个人仓库任务](https://github.com/bxy6666/world-of-zuul-1-template/issues) · [版本标签](https://github.com/bxy6666/world-of-zuul-1-template/tags)

## 2　原版运行

原版只有 go、help、quit 三条命令。先从校门经实验室到管理办公室并原路返回，确认无出口和错误退出参数不会中断后续输入。

[实测步骤与输出](docs/testing/BASELINE.md) · [报告插图索引](docs/screenshots/README.md)

![图 V01-01 原始程序运行](docs/screenshots/V01-01-original-console.png)

## 3　设计、实现与验证

### 3.1　原始结构及设计取舍

[六类职责与流程图](docs/design/ORIGINAL.md)展示了从输入到位置变化的调用链。Main 启动 Game，Parser 联合 CommandWords 构造 Command。Game 分派命令，Room 负责查询方向对应的相邻房间。五间房由八条有向出口连接，写入一次出口并不会自动连通反方向。

![图 V02-01 原始类图](docs/screenshots/V02-01-classes.png)

以增加 look 为例，原版需要同时修改词表与 Game 的分派代码。如果只加词表，帮助会列出一个没有执行逻辑的命令。把 if 换成 switch 也保留了两处修改点。因此计划在 V05 用同一注册表驱动识别、帮助和执行，先用新命令测试注册，再扩展实际玩法。

[需求与逐版验收表](docs/requirements/REQUIREMENTS.md)将课程要求、八项参考扩展及十项校园玩法分别编号。尚未实现的项目只列目标，测试完成后再填写结果。

### 3.2　迁移到 Maven

V03 将原始包迁移到 src/main/java，保持入口和全部六个类的内容不变。命令测试隔离词表与参数，房间测试验证有向连接，控制台测试通过完整输入脚本检查多个对象协作。18 项测试全部通过。[运行与实测](docs/testing/REGRESSION.md) · [编码及测试约定](docs/CONVENTIONS.md)

## 4　个人过程

[PSP 日志](docs/psp/README.md)按版本记录任务估算、验证依据与已知问题。自动化工具辅助编写的材料、构建用时和个人学习投入分开记录。个人工时和学习体会由本人核实后补充。
