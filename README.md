# 校园迷踪

《校园迷踪》是一款基于 World of Zuul 的单人解谜游戏。你可以在地图上点击建筑探索校园，也可以用文字命令完成整场冒险。

**[下载游戏](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0-desktop.zip)** · [操作指南](docs/testing/CANDIDATE.md) · [实训报告](REPORT.md) · [更新日志](CHANGELOG.md)

[![校园正门的夜景地图，右侧显示当前场景和可走方向，底部为操作栏](docs/screenshots/V28-campus.jpg)](docs/screenshots/V28-campus.jpg)

## 停电之夜

校园突然停电。值班员说，保险丝烧断了，备用的那根锁在地下仓库。你得先找到门禁卡和维修工具，才能恢复供电。通往数据中心的密码，则藏在实验笔记和图书馆的馆藏记录里。

- **探索校园**　在 12 个场景间穿行，随时切换地图和房间近景。即使被传送到陌生地点，也可以沿来路返回。
- **管理背包**　带上手电和应急电池，背包就达到了 10 kg 的上限。你可以把重物留在沿途的房间，或吃掉魔法饼干，把上限提高到 15 kg。
- **保存进度**　桌面版会自动保存。你也可以在解谜前手动存档，三个档位互相独立。

## 开始游戏

安装 **Java 17 或更高版本**，下载并完整解压 `zuul-1.0.0-desktop.zip`。在解压后的文件夹中选择一种方式启动。

| 玩法 | Windows | macOS / Linux |
| --- | --- | --- |
| 桌面版 | 双击 `play.cmd` | `java -jar zuul-1.0.0.jar --solo` |
| 文字版 | 双击 `console.cmd` | `java -jar zuul-1.0.0.jar` |

从正门往南进入计算机实验室，和值班员交谈。文字版依次输入 `go south` 和 `talk` 即可，输入 `help` 查看全部命令。文字版默认退出后清空进度，想保留存档可按[续玩说明](docs/testing/CANDIDATE.md#启动与续玩)启动。

## 项目资料

项目使用 Java 17 开发，桌面界面采用 Swing，地图由 JSON 配置，存档保存在本机 SQLite 数据库中。

[源码构建与测试](docs/testing/V28-DESKTOP.md#复现) · [架构与 UML](docs/design/FINAL.md) · [版本演进](CHANGELOG.md#版本演进) · [课程原文](https://github.com/bxy6666/world-of-zuul-1-template/blob/9c688399fe804257567817fe9840b65fcbd81d23/README.md)
