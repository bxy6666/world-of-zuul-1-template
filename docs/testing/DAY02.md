# v0.2.0 验证方法与结果

> 以下命令使用 [v0.2.0 的源码](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0)和当时的 JAR 名称。运行当前版本请参考[游戏指南](CANDIDATE.md)。

## 复现环境

Windows 使用 `./scripts/verify.ps1` 选择本机 JDK，执行 Maven Wrapper 的 clean verify 和包含私有成员的严格 Javadoc 检查。本机使用 JDK 25、编译目标 17，另用 Java 17 运行最终产物。GitHub Actions 使用 Temurin 17。所有示例从仓库根目录运行。

[地图版本测试摘录](V07-results.txt) · [第二日 68 项测试摘录](V09-results.txt) · [测试源码](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0/src/test/java/cn/edu/whut/sept/zuul)

| 测试组 | 数量 | 核心检查 |
| --- | ---: | --- |
| CommandTest、CommandRegistryTest | 18 | 原版命令、单次注册、重复注册和未知命令 |
| GameEngineTest、ConsoleTest | 16 | 多参数、空白、EOF、会话隔离、退出与原版往返 |
| RoomTest、CampusMapTest | 18 | 出口替换、单向连接、JSON 字段、图可达性、拓扑锁定 |
| PositionStoreTest | 12 | 按名隔离、覆盖、无效数据、重开、失败保持原位 |
| GameServerTest | 4 | 使用实际 TCP 回环连接，核对两端视图、私有反馈、重名拒绝、离线和重启 |

最终本机结果为 68 项通过，失败、错误和跳过均为 0。界面操作与下列独立 JVM 运行单独记录，不计入 JUnit 数量。

## 控制台与数据库

使用空的演示目录执行。第一条输入脚本对照[原版输出](original-output.txt)，后面三个进程检查存档。PowerShell 的 here-string 也可替换为逐行键盘操作。

```powershell
$jar = 'target/zuul-0.2.0.jar'
Get-Content docs/testing/original-input.txt | java -jar $jar
$demo = Join-Path ([System.IO.Path]::GetTempPath()) ([guid]::NewGuid().ToString() + '.db')
'go south','go east','quit' | java -jar $jar --save Lin $demo
'quit' | java -jar $jar --save Lin $demo
'quit' | java -jar $jar --save Zhou $demo
```

实测使用中文、空格与井号组成的文件路径。Lin 重启后位于管理办公室，Zhou 从校门开始。只查询位置表，得到 Lin 和 office 一行。[摘录及查询结果](V08-resume.txt)

## 桌面和网络

一键打开双窗口可执行 `java -jar target/zuul-0.2.0.jar --demo`，自动选择本机端口并保存在 data/demo.db。关闭两个窗口会关停服务器。需要独立启动时，在同一台机器的三个终端分别执行以下命令。请为新一轮从起点开始的演示选择未用过的存档路径。

```powershell
java -jar target/zuul-0.2.0.jar --server 48150 data/session.db
java -jar target/zuul-0.2.0.jar --desktop Lin 48150
java -jar target/zuul-0.2.0.jar --desktop Zhou 48150
```

| 步骤 | 实测结果 |
| --- | --- |
| 以小林和小周打开两个窗口 | 两个地图都显示两人在校园正门 |
| 点击小林窗口的“南” | 双方都收到小林在实验室、小周在正门的位置表 |
| 点击小周窗口的“东” | 两端一致，小林留在实验室，小周到达阶梯教室 |
| 关闭两个窗口和服务，检查 SQLite | 小林为 lab，小周为 theater |
| 使用同一数据库在另一端口启动服务并重新打开窗口 | 两人恢复到各自地点，两端位置表一致 |

桌面实测通过本机辅助程序调用正式窗口按钮、读取窗口已收到的视图，再用 Swing 的 printAll 抓取真实内容区。另用打包入口启动 --demo，确认可见窗口数为 2，关闭两个窗口后进程以 0 退出。[插图索引](../screenshots/README.md) · [重构与时序](../design/REFACTOR.md)

当前服务只绑定 127.0.0.1，名称用于选择位置记录，尚未接入账号认证。传输使用 UTF-8 文本，首行为名称，此后每行一条命令。服务端每行返回一份 JSON 快照。加入、移动和离场更新其他在线玩家，帮助和错误只返回本人。
