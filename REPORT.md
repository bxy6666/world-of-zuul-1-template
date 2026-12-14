# 软件工程实践一 · World of Zuul 校园迷踪

## 1　实践目标与版本依据

从 [原始版本 9c68839](https://github.com/bxy6666/world-of-zuul-1-template/tree/9c688399fe804257567817fe9840b65fcbd81d23) 出发。首先记录原版游戏的可观察行为，再分析命令分派、地图与交互的依赖关系。后续每项扩展均需通过测试或可重复的操作验证。

[七天计划](docs/DEVELOPMENT_PLAN.md) · [个人仓库任务](https://github.com/bxy6666/world-of-zuul-1-template/issues) · [版本标签](https://github.com/bxy6666/world-of-zuul-1-template/tags)

## 2　原版运行

原版只有 go、help、quit 三条命令。先从校门经实验室到管理办公室并原路返回，确认无出口和错误退出参数不会中断后续输入。

[实测步骤与输出](docs/testing/BASELINE.md) · [报告插图索引](docs/screenshots/README.md)

![图 V01-01 原始程序运行](docs/screenshots/V01-01-original-console.png)

## 3　设计、实现与验证

本报告随版本更新。V02 分析原始类图及改进方案，V03 建立自动化回归基线，V04 验证源码标注和文档生成。功能完成后补充具体实现、对照结果及遗留问题。

## 4　个人过程

[PSP 日志](docs/psp/README.md)按版本记录任务估算、验证依据与已知问题。自动化工具辅助编写的材料、构建用时和个人学习投入分开记录。个人工时和学习体会由本人核实后补充。
