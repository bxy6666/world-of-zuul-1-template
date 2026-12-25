# v1.0.0 桌面优化验收

2026 年 12 月 21 日在 Windows 上使用 JDK 17 验证。开发基线为原版 [3459784](https://github.com/bxy6666/world-of-zuul-1-template/commit/3459784)，桌面改动见 [任务 #74](https://github.com/bxy6666/world-of-zuul-1-template/issues/74) 与 [PR #75](https://github.com/bxy6666/world-of-zuul-1-template/pull/75)。[首发验收](DAY07.md) 保留 12 月 20 日标签快照的结果。

## 运行哪个包

| 内容 | 入口 |
| --- | --- |
| v1.0.0 桌面优化 | [zuul-1.0.0-desktop.zip](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0-desktop.zip) · [SHA-256](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0-desktop.zip.sha256) |
| 对应源码 | [PR #75 的提交](https://github.com/bxy6666/world-of-zuul-1-template/pull/75/commits) · [桌面设计](../design/FINAL.md#从地图操作到命令回显) · [操作手册](CANDIDATE.md) |
| 12 月 20 日首发 | [v1.0.0 标签](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0) · [原包](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0.zip) · [当时的主线构建](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/50616121304) |

优化包有独立目录，含一个 JAR、六个 Windows 入口和一份操作手册。ZIP 大小为 23,601,474 字节，SHA-256 为 `3f07b58e58c8a6601a4f5a907806a78353f8db37cb64cce1127fde1b4832cab6`。两包运行 `--version` 均返回 `World of Zuul 1.0.0`。GitHub 按标签生成的 Source code 压缩包仍对应首发源码。

## 本地构建与质量

| 检查 | 实测结果 |
| --- | --- |
| JUnit | 258 项通过，失败、错误、跳过均为 0 |
| JaCoCo 核心逻辑 | 行 730/757（96.43%），分支 443/488（90.78%） |
| JaCoCo 业务代码 | 行 991/1031（96.12%），分支 544/607（89.62%） |
| JaCoCo 全项目 | 行 1576/2946（53.50%），分支 879/1507（58.33%） |
| 源码检查 | Checkstyle 0 违规，SpotBugs 高优先级 0 项。游戏、测试和桌面验收程序通过严格 Javadoc 检查 |
| 图纸与资源 | 10 张 UML 和 1 张 ER 图用 PlantUML 重建后与 SVG 逐字节相同。JAR 内 15 张插画全部可解码 |
| 成品 | ZIP 文件清单与 CRC 校验通过。带中文和空格的解压路径下，两个独立 JVM 能保存、重启、读取和通关 |
| Windows 入口 | 从优化包独立解压，逐个启动 `play.cmd`、`console.cmd`、`demo.cmd`。分别核对菜单、帮助与正常退出、双窗口。再由 `server.cmd` 监听本机 4242，`client.cmd` 和 `client-2.cmd` 同时打开 Lin 与 Zhou 的窗口 |

[覆盖率脚本](../../scripts/coverage.py) 将玩法和存储与 Swing 绘制分开统计。新增的图标、近景、窗口和动画扩大了全项目分母。桌面验收在另一个 JVM 中启动成品 JAR，未计入 JUnit 的 JaCoCo 数据。全项目行覆盖率从首发的 64.15% 变为 53.50%，核心和业务行覆盖率均达到原定目标。

**线上状态**　此次分支和 PR 没有产生 GitHub Actions 运行记录。仓库设置显示已开启，工作流状态为 active，手动触发仍返回 HTTP 422，提示仓库 Actions 被停用。以上数字取自本地构建。[线上运行列表](https://github.com/bxy6666/world-of-zuul-1-template/actions/workflows/java.yml)

## 按实验要求复验

| 检查点 | 操作与结果 |
| --- | --- |
| 房间与物品 | 正门执行 `look`，记录保留英文房间描述、出口、手电与导览图的名称、说明和克数。打开背包触发 `items`，列出地面合计和背包 0 / 10000 g。双击手电实际执行 `take lamp`。[完整命令](../screenshots/V28-commands.png) |
| 单步和多步返回 | 地图点实验室，按 D 向东。路线选两步后回到正门，历史为空。尝试进入未解锁仓库时位置、背包和历史不变。[两步路线](../screenshots/V28-route.png) · [门禁](../screenshots/V28-locked.jpg) |
| 随机传送 | 在酒吧向北走，确认落点属于配置中的四个公共房间。执行 `back` 回到酒吧，传送室没有成为历史停靠点。[传送画面](../screenshots/V28-portal.jpg) |
| 负重与丢弃 | 跨进程复查手电和电池正好 10000 g，再拿跳线超出 1 g。取消含全角空格的 `drop　ALL` 后背包不变。魔法饼干的消耗、扩容与持久性由背包、存档回归用例覆盖。[物品详情](../screenshots/V28-inventory.png) |
| 桌面操作 | 750 × 620 窗口下验证 18 号字、发送按钮和记录区。切换地图与近景、动效开关、背包双击、Esc、数字键与小键盘均完成验证。快捷键测试直接调用 Swing 的绑定动作。[小窗口](../screenshots/V28-compact.jpg) |
| 存档与结算 | 使用首发 ZIP 中的 JAR 跑[前半程](desktop-before.txt)，在配电室保存一号档。用桌面优化版 JAR 读同一玩家和数据库，执行[后半程](desktop-after.txt)，先试错码再通关。桌面和控制台均为 28 步、探索 11/12、三项成就。传送属于可选路线，另开新局验证 |

## 复现

在包含 PR #75 改动的源码根目录打开 PowerShell。需要完整 JDK 17、Python 3 与可用的图形桌面。脚本用独立的测试库，不读取玩家日常进度。

```powershell
.\scripts\verify.ps1
.\scripts\verify-desktop.ps1
python scripts/candidate.py
$zip = 'target/zuul-1.0.0-desktop.zip'
$expected = (Get-Content "$zip.sha256").Split(' ')[0]
if ((Get-FileHash $zip -Algorithm SHA256).Hash -ne $expected) { throw 'ZIP 校验失败' }
```

[桌面验收程序](../../scripts/desktop/SoloProbe.java) 在 `target/desktop/<本次运行目录>/images` 写出 24 张双倍尺寸原图。再次执行 clean 之前先保留需要的文件。构建时间会影响 ZIP 字节，复建时将新文件与同次生成的摘要配对。
