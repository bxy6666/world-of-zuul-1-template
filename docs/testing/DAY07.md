# 第七日候选版验收

2026 年 12 月 20 日在 Windows 使用完整 Temurin JDK 17.0.2。先在个人仓库全新克隆的 V27 分支上验证，构建快照为 [a8dfc30](https://github.com/bxy6666/world-of-zuul-1-template/commit/a8dfc30)。后续图纸及记录随 [PR #69](https://github.com/bxy6666/world-of-zuul-1-template/pull/69) 一同检查。正式发布另行安排。

## 复验入口

已安装 Git、完整 JDK 17 与 Python 3，并把 JDK 的 bin 目录放在 PATH 前面。Windows 上在新的可写目录执行。标签指向通过主线检查的候选快照。

```powershell
git clone --branch v1.0.0-rc.3 https://github.com/bxy6666/world-of-zuul-1-template.git zuul-rc3
Set-Location zuul-rc3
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

核对同一次打包输出的两份摘要。生成时间和构建环境会影响归档字节，本机和 GitHub 各自验证。解压到带中文和空格的路径，再按[操作说明](CANDIDATE.md)试用三个入口。图纸单独按[制图说明](../design/uml/README.md)重建。

## 实际结果

| 检查项 | 结果 | 复核入口 |
| --- | --- | --- |
| V25 主题帮助 | 227 项全套通过。按命令名查看用法，查询不会触发对应动作 | [HelpTopicTest](../../src/test/java/cn/edu/whut/sept/zuul/HelpTopicTest.java) |
| V26 槽位清单 | 233 项全套通过。跨进程列出自动档与三个手动档，损坏槽位不被覆盖 | [SaveListTest](../../src/test/java/cn/edu/whut/sept/zuul/SaveListTest.java) |
| V27 启动 | 全套 253 项，失败、错误、跳过均为 0。启动参数、引擎与本机服务器专项共 36 项，已计入全套 | [LaunchArgumentsTest](../../src/test/java/cn/edu/whut/sept/zuul/LaunchArgumentsTest.java) |
| 静态检查 | Checkstyle 0 违规，SpotBugs 0 项，严格 Javadoc 通过 | [构建脚本](../../scripts/verify.ps1) |
| 桌面 | 丢弃取消、最小窗口 750×620、18 号字、读库异常重试、门禁和错码反馈、保存与重启、首次结算及重置均通过 | [Swing 探针](../../scripts/desktop/SoloProbe.java) |
| 解压启动 | 控制台正常退出。单人脚本启动一窗，演示脚本启动两窗，均正常关闭。ZIP 只含 JAR、三个脚本与说明 | [打包脚本](../../scripts/candidate.py) |
| 本机通信 | 两个连接广播位置，各自保存个人进度。联机验证仅覆盖回环地址上的原型 | [GameServerTest](../../src/test/java/cn/edu/whut/sept/zuul/GameServerTest.java) |

### 一条能够区分自动档和手动档的路线

按[第一段输入](desktop-before.txt)先尝试缺件维修，补齐物资后恢复供电，在配电室执行 `save 1` 并退出。另开 JVM，先用 `help save` 和 `save list` 检查一号档在配电室，二、三号档为空。按[第二段输入](desktop-after.txt)向西走到办公室，再用 `load 1` 回到配电室。密码错误后可重新输入。两种界面均以 28 步探索 11/12，取得点亮校园、档案解谜者、守夜人三项成就。

### JaCoCo 覆盖率

| 范围 | 行 | 分支 |
| --- | --- | --- |
| 核心逻辑 | 730/757，96.43% | 443/488，90.78% |
| 业务代码 | 985/1025，96.10% | 541/603，89.72% |
| 全项目 | 1742/2703，64.45% | 893/1278，69.87% |

[覆盖率脚本](../../scripts/coverage.py)对核心行、核心分支和业务行分别要求 90%、80% 和 80%。全项目含图形界面和启动代码。独立 JVM 与桌面探针的操作未合并到这次 Surefire 采样，另保留日志和原图。可在 `target/site/jacoco/index.html` 下钻到类和方法。

[三阶段图集](../design/uml/README.md) · [版本合并](../MERGES.md) · [过程记录](../psp/README.md)
