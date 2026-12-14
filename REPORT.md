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

### 3.3　源码标注与持续集成

模板的 Game 类说明原本位于包声明前，导致类说明无法按预期关联。V04 将类说明移到声明处，在 package-info.java 中单独描述包职责。对 quit 的注释也按实际行为修正。带参数时打印提示并读取下一条命令，不会弹出确认步骤。

用 -private、-Xdoclint:all 和 -Werror 生成文档，检查包、类、参数、返回值和异常说明。[生成的包文档](docs/screenshots/V04-03-package.png)中可见全部六个类。执行 [Windows 验证脚本](scripts/verify.ps1)后可在 target/apidocs/index.html 打开完整文档。

GitHub Actions 在 Java 17 上构建、运行单元测试、生成文档，并启动打包产物检查帮助和退出。首次运行出现上传组件的环境警告，更新组件后复验通过。[警告与修复对照](docs/screenshots/README.md)可用于展示问题定位和回归验证。

## 4　个人过程

[PSP 日志](docs/psp/README.md)按版本记录任务估算、验证依据与已知问题。自动化工具辅助编写的材料、构建用时和个人学习投入分开记录。个人工时和学习体会由本人核实后补充。

[首日规模与评审记录](docs/psp/DAY01.md) · [版本演进](README.md#版本演进)
