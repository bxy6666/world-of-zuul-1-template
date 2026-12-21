# 第六日验收 · v0.9.0 候选版

> 本页记录 V21–V24（[v0.9.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0)）的实测结果。复现下文时请使用该标签下的源码。当前界面和下载包见[桌面优化验收](V28-DESKTOP.md)与[操作手册](CANDIDATE.md)。

2026 年 12 月 19 日的四轮回归从地图边界延伸到解压后的完整游戏。V24 的 31 个测试类共运行 **224 项**，失败、错误和跳过均为 0。下表列的是各版本的全套测试数，后一个版本会再次执行前一版的用例。

| 版本 | 通过 | 在哪里复查 | 复现与判定 |
| --- | ---: | --- | --- |
| [V21](https://github.com/bxy6666/world-of-zuul-1-template/pull/53) | 205 | `PortalReachabilityTest`、`JourneyTest`、`InventoryBoundaryTest` | 只靠传送才能到达的落点应计入可达范围，反向孤岛仍被拒绝。三房间单向图走到尽头显示 2/3。满载、同名物品、食用饼干写入失败后重试分别验证。 |
| [V22](https://github.com/bxy6666/world-of-zuul-1-template/pull/56) | 208 | `ConsoleRestartTest`、`GameServerTest` | 两个 JVM 先后读写带中文和空格的 SQLite 文件。在测试库中破坏二号档后，覆盖操作被拒绝，原位置、进度文本与时间戳不变，三号档可用。两条本机连接各有自己的物品，断线后以同名重连可恢复。 |
| [V23](https://github.com/bxy6666/world-of-zuul-1-template/pull/59) | 211 | `CampusPanelTest`、`EndingTest` 和质量检查 | 画布改变尺寸再还原，比较像素与地标点击位置。结算使用地图总数，旧成绩仍可读。加入数据库路径保护。 |
| [V24](https://github.com/bxy6666/world-of-zuul-1-template/pull/63) | 224 | `DesktopInputTest`、[桌面操作脚本](https://github.com/bxy6666/world-of-zuul-1-template/blob/v0.9.0/scripts/desktop/SoloProbe.java)、[打包脚本](https://github.com/bxy6666/world-of-zuul-1-template/blob/v0.9.0/scripts/candidate.py) | 清除物品选择后禁止继续操作旧物品。输入含全角空格的 `drop　ALL` 仍弹出确认，取消后物品未变。解压后分两个进程完成读档和通关。 |

## 复验方法

在 Windows 仓库根目录打开 PowerShell。构建需要完整 JDK 17 或更高版本、Python 3 和首次下载依赖所需的网络。确保 `java` 和 `javac` 在 PATH 上。桌面验证需要图形会话。每一条命令成功后再执行下一条。

```powershell
.\scripts\verify.ps1
.\scripts\verify-desktop.ps1
python scripts/candidate.py
Get-FileHash target/zuul-0.9.0-candidate.zip -Algorithm SHA256
Get-Content target/zuul-0.9.0-candidate.zip.sha256
```

第一步执行 Maven、覆盖率门槛和严格 Javadoc 检查。第二步使用临时目录运行桌面探针并给出截图路径。第三步仅打包 JAR、三个 Windows 入口及使用说明，检查 ZIP 后将它解压到带中文和空格的目录。它用独立测试库运行[第一次启动](desktop-before.txt)和[第二次启动](desktop-after.txt)，输出到 `target/candidate-before.log` 与 `target/candidate-after.log`。最后两步的摘要应相同，比较时忽略大小写。重新构建的 ZIP 需使用同次构建附带的摘要。

## 通过条件与实测值

| JaCoCo 范围 | 行 | 分支 |
| --- | ---: | ---: |
| 核心逻辑，23 个源文件 | 713 / 741（96.22%） | 424 / 470（90.21%） |
| 业务代码，含持久化等共 29 个源文件 | 952 / 993（95.87%） | 509 / 573（88.83%） |
| 全部生产代码，含入口、控制台、网络与桌面 | 1,673 / 2,634（63.52%） | 841 / 1,251（67.23%） |

三个范围互相包含。[覆盖率脚本](https://github.com/bxy6666/world-of-zuul-1-template/blob/v0.9.0/scripts/coverage.py)按源文件统计，仅采集 Surefire 测试虚拟机。独立 JVM 的 Swing 操作和解压验收单列。JaCoCo 网页首列百分比是指令覆盖率，行覆盖率用 Lines 的总数和未覆盖行数计算。核心行 ≥ 90%、核心分支 ≥ 80%、业务行 ≥ 80% 三项门槛均通过。

Checkstyle 违规 0 项，SpotBugs 在 Max 分析强度下报告的 High 优先级问题 0 项，Javadoc 包含私有成员并启用 `-Xdoclint:all -Werror`。中低优先级提示不在本次阻断范围。详见[检查范围和原始输出路径](../CONVENTIONS.md)。

## 桌面与交付包

桌面和控制台分别从空进度出发，先尝试缺件维修，再补齐工具、恢复供电并保存。重启后读回配电室的一号档，在数据中心试错一次再解谜。两端结算均为 **28 步、探索 11/12、点亮校园 / 档案解谜者 / 守夜人**。这条路线没有进入可选的异常传送室。另验 750 × 620 窗口、18 号字输入和中文反馈。[查看实机对照图](../screenshots/README.md#12-月-19-日--第六日插图)

本地用 JDK 25 按 Java 17 目标编译，在 Windows 上用 Java 17 运行游戏，并在解压目录逐一启动和关闭 `play.cmd`、`console.cmd`、`demo.cmd`。双窗口仅演示本机位置同步，玩家的背包和任务独立。

[V24 主线构建](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50453231187) 使用 Ubuntu 和 JDK 17 构建，验证解压后的 JAR、虚拟显示器上的 Swing 操作和控制台结果。选择对应合并提交的成功运行，从 Artifacts 获取 `zuul-candidate` 中的 ZIP 和摘要，或从 `java-verification` 检查日志、原图和质量数据。两个构件的保留期均配置为 30 天。运行现成游戏只需 Java 17 或更新版本，详见[该版解压使用说明](https://github.com/bxy6666/world-of-zuul-1-template/blob/v0.9.0/docs/testing/CANDIDATE.md)。
