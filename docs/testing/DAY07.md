# 第七日验收 · 校园迷踪 v1.0.0

> 本页记录 v1.0.0 首发前四项更新的实测结果，沿用原编号 V25–V28。当前界面和下载包见[桌面优化验收](V28-DESKTOP.md)与[操作手册](CANDIDATE.md)。

## 正式版（原 V28）

[首发包](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0.zip) · [校验文件](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0.zip.sha256) · [首发操作手册](https://github.com/bxy6666/world-of-zuul-1-template/blob/v1.0.0/docs/testing/CANDIDATE.md) · [PR #73](https://github.com/bxy6666/world-of-zuul-1-template/pull/73) · [首发更新日志](https://github.com/bxy6666/world-of-zuul-1-template/blob/v1.0.0/CHANGELOG.md)

2026 年 12 月 20 日在 Windows、JDK 17 下复验。下表是正式版本地构建的数据。前一轮候选版的结果单独列在后面。

| 检查 | 结果 |
| --- | --- |
| JUnit | 255 项通过，失败、错误和跳过均为 0。其中 22 项检查启动参数及文件副作用 |
| 静态检查 | Checkstyle 0 违规，SpotBugs 高优先级 0 项。游戏、测试与 Swing 验收程序均通过严格 Javadoc 检查 |
| JaCoCo | 核心行 730/757（96.43%），核心分支 443/488（90.78%），业务行 985/1025（96.10%）。含桌面绘制和入口的全项目行覆盖率为 1736/2706（64.15%） |
| 解压验证 | ZIP 的 8 项文件通过 CRC 检查。核对 SHA-256，使用中文及空格路径启动，版本查询输出 `World of Zuul 1.0.0`，未生成存档 |
| Windows 启动 | `play.cmd` 打开单人菜单，`console.cmd` 可查看帮助并退出，`demo.cmd` 打开两窗。单独运行 `server.cmd` 在本机监听 4242，`client.cmd` 和 `client-2.cmd` 分别打开 Lin、Zhou 的窗口 |
| 桌面与续玩 | 750×620 窗口下验证 18 号字、取消丢弃、缺件维修和读库失败重试。重启读档后通过密码门禁，28 步探索 11/12，获得三项成就 |
| 旧档兼容 | 使用 rc.3 运行[前半程](desktop-before.txt)，在配电室存入一号档。以同一玩家和数据库运行 1.0.0 的[后半程](desktop-after.txt)，成功读档并首次通关 |

### 从正式标签复验

在 Windows 的可写目录执行以下命令。桌面测试需要图形会话。压缩包的时间戳和编译环境会影响摘要，自行构建的 ZIP 与本次构建产生的校验文件配对核对。

```powershell
git clone --branch v1.0.0 https://github.com/bxy6666/world-of-zuul-1-template.git zuul-1.0.0
Set-Location zuul-1.0.0
.\scripts\verify.ps1
.\scripts\verify-desktop.ps1
java -jar target/zuul-1.0.0.jar --version
python scripts/candidate.py
$expected = (Get-Content target/zuul-1.0.0.zip.sha256).Split(' ')[0]
if ((Get-FileHash target/zuul-1.0.0.zip -Algorithm SHA256).Hash -ne $expected) { throw 'ZIP 校验失败' }
```

## 候选包记录（原 V25–V27）

2026 年 12 月 20 日在 Windows 使用完整 Temurin JDK 17.0.2。先在个人仓库全新克隆的候选分支上验证，构建快照为 [a8dfc30](https://github.com/bxy6666/world-of-zuul-1-template/commit/a8dfc30)。后续图纸及记录随 [PR #69](https://github.com/bxy6666/world-of-zuul-1-template/pull/69) 一同检查。[复查 #71](https://github.com/bxy6666/world-of-zuul-1-template/pull/71) 扩大了源码标注和 Javadoc 的校验范围。

## 复验入口

已安装 Git、完整 JDK 17 与 Python 3，并把 JDK 的 bin 目录放在 PATH 前面。Windows 上在新的可写目录执行。完整克隆后按合并提交切换到第三个候选包的源码。

```powershell
git clone https://github.com/bxy6666/world-of-zuul-1-template.git zuul-rc3
Set-Location zuul-rc3
git switch --detach 7be2f7f0531246e8aee230eb16765d3e6e675cad
git fsck --no-dangling
java -version
javac -version
.\scripts\verify.ps1
.\scripts\verify-desktop.ps1
python scripts/candidate.py
Get-FileHash target/zuul-1.0.0-rc.3-candidate.zip -Algorithm SHA256
Get-Content target/zuul-1.0.0-rc.3-candidate.zip.sha256
git status --short
```

核对同一次打包输出的两份摘要。生成时间和构建环境会影响归档字节，本机和 GitHub 各自验证。解压到带中文和空格的路径，再按[候选版操作说明](https://github.com/bxy6666/world-of-zuul-1-template/blob/7be2f7f0531246e8aee230eb16765d3e6e675cad/docs/testing/CANDIDATE.md)试用三个入口。图纸单独按[当时的制图说明](https://github.com/bxy6666/world-of-zuul-1-template/blob/7be2f7f0531246e8aee230eb16765d3e6e675cad/docs/design/uml/README.md)重建。

## 实际结果

| 检查项 | 结果 | 复核入口 |
| --- | --- | --- |
| V25 主题帮助 | 227 项全套通过。按命令名查看用法，查询不会触发对应动作 | [HelpTopicTest](https://github.com/bxy6666/world-of-zuul-1-template/blob/7be2f7f0531246e8aee230eb16765d3e6e675cad/src/test/java/cn/edu/whut/sept/zuul/HelpTopicTest.java) |
| V26 槽位清单 | 233 项全套通过。跨进程列出自动档与三个手动档，损坏槽位不被覆盖 | [SaveListTest](https://github.com/bxy6666/world-of-zuul-1-template/blob/7be2f7f0531246e8aee230eb16765d3e6e675cad/src/test/java/cn/edu/whut/sept/zuul/SaveListTest.java) |
| V27 启动 | 全套 253 项，失败、错误、跳过均为 0。启动参数、引擎与本机服务器专项共 36 项，已计入全套 | [LaunchArgumentsTest](https://github.com/bxy6666/world-of-zuul-1-template/blob/7be2f7f0531246e8aee230eb16765d3e6e675cad/src/test/java/cn/edu/whut/sept/zuul/LaunchArgumentsTest.java) |
| 静态检查 | Checkstyle 0 违规，SpotBugs 0 项，严格 Javadoc 通过 | [构建脚本](https://github.com/bxy6666/world-of-zuul-1-template/blob/7be2f7f0531246e8aee230eb16765d3e6e675cad/scripts/verify.ps1) |
| 桌面 | 丢弃取消、最小窗口 750×620、18 号字、读库异常重试、门禁和错码反馈、保存与重启、首次结算及重置均通过 | [Swing 探针](https://github.com/bxy6666/world-of-zuul-1-template/blob/7be2f7f0531246e8aee230eb16765d3e6e675cad/scripts/desktop/SoloProbe.java) |
| 解压启动 | 控制台正常退出。单人脚本启动一窗，演示脚本启动两窗，均正常关闭。ZIP 只含 JAR、三个脚本与说明 | [打包脚本](https://github.com/bxy6666/world-of-zuul-1-template/blob/7be2f7f0531246e8aee230eb16765d3e6e675cad/scripts/candidate.py) |
| 本机通信 | 两个连接广播位置，各自保存个人进度。联机验证仅覆盖回环地址上的原型 | [GameServerTest](https://github.com/bxy6666/world-of-zuul-1-template/blob/7be2f7f0531246e8aee230eb16765d3e6e675cad/src/test/java/cn/edu/whut/sept/zuul/GameServerTest.java) |

### 一条能够区分自动档和手动档的路线

按[第一段输入](desktop-before.txt)先尝试缺件维修，补齐物资后恢复供电，在配电室执行 `save 1` 并退出。另开 JVM，先用 `help save` 和 `save list` 检查一号档在配电室，二、三号档为空。按[第二段输入](desktop-after.txt)向西走到办公室，再用 `load 1` 回到配电室。密码错误后可重新输入。两种界面均以 28 步探索 11/12，取得点亮校园、档案解谜者、守夜人三项成就。

### JaCoCo 覆盖率

| 范围 | 行 | 分支 |
| --- | --- | --- |
| 核心逻辑 | 730/757，96.43% | 443/488，90.78% |
| 业务代码 | 985/1025，96.10% | 541/603，89.72% |
| 全项目 | 1742/2703，64.45% | 893/1278，69.87% |

[覆盖率脚本](https://github.com/bxy6666/world-of-zuul-1-template/blob/7be2f7f0531246e8aee230eb16765d3e6e675cad/scripts/coverage.py)对核心行、核心分支和业务行分别要求 90%、80% 和 80%。全项目含图形界面和启动代码。独立 JVM 与桌面探针的操作未合并到这次 Surefire 采样，另保留日志和原图。可在 `target/site/jacoco/index.html` 下钻到类和方法。

[三阶段图集](../design/uml/README.md) · [版本合并](../MERGES.md) · [过程记录](../psp/README.md)
