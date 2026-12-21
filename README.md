# 校园迷踪

《校园迷踪》是一款基于 World of Zuul 的单人校园解谜游戏。你可以点击地图上的建筑，也可以用文字命令完成整场冒险。

**[下载游戏](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0-desktop.zip)** · [操作指南](docs/testing/CANDIDATE.md) · [实训报告](REPORT.md) · [更新日志](CHANGELOG.md)

[![校园正门的夜景地图，右侧显示当前场景和可走方向，底部为操作栏](docs/screenshots/V28-campus.jpg)](docs/screenshots/V28-campus.jpg)

## 停电之夜

深夜，校园突然停电。备用保险丝锁在地下仓库，数据中心的密码藏在实验笔记和馆藏记录里。你要找齐维修工具，恢复供电，再到中央控制室重启系统。

- **探索校园**　在 12 个场景间穿行，切换地图和房间近景。被随机传送后，也能一步回到出发地。
- **管理背包**　背包起初只能装 10 kg，暂时用不上的物品可以留在房间里。找到并吃掉魔法饼干后，就能多带 5 kg。
- **保存进度**　桌面版会自动保存，还提供三个独立的手动存档位，方便回到解谜前尝试不同路线。

## 开始游戏

安装 **Java 17 或更高版本**，下载并解压游戏包，打开解压后的文件夹。

- **Windows**　双击 `play.cmd` 启动桌面版，或双击 `console.cmd` 进入文字版。
- **macOS / Linux**　在终端运行 `java -jar zuul-1.0.0.jar --solo` 启动桌面版。省略 `--solo` 即可进入文字版。

第一条线索在正门南侧的计算机实验室。点击实验室，选择“询问值班员”，或依次输入 `go south` 和 `talk`。文字版默认只保留本局进度，[可开启存档续玩](docs/testing/CANDIDATE.md#启动与续玩)。

## 项目资料

项目使用 Java 17 开发，桌面界面采用 Swing，地图由 JSON 配置，存档保存在本机 SQLite 数据库中。

[源码构建](docs/testing/V28-DESKTOP.md#复现) · [架构设计](docs/design/FINAL.md) · [版本演进](CHANGELOG.md#版本演进) · [课程原文](https://github.com/bxy6666/world-of-zuul-1-template/blob/9c688399fe804257567817fe9840b65fcbd81d23/README.md)
