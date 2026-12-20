# 校园迷踪 · v1.0.0 游戏指南

从 GitHub Release 下载 `zuul-1.0.0.zip`，完整解压到可写目录，进入 `zuul-1.0.0` 文件夹。在终端运行 `java -version`，确认使用 Java 17 或更新版本。运行游戏无需 Maven 和 Python。

下载页同时提供 `zuul-1.0.0.zip.sha256`。在下载目录用 PowerShell 执行 `Get-FileHash .\zuul-1.0.0.zip -Algorithm SHA256`，将结果与校验文件中的摘要逐位比对，字母大小写可忽略。Linux 下将两个文件放在同一目录，执行 `sha256sum -c zuul-1.0.0.zip.sha256`。解压后执行 `java -jar zuul-1.0.0.jar --version` 应显示 `World of Zuul 1.0.0`。

## 开始游戏

| 玩法 | Windows | 其他系统在解压目录内运行 |
| --- | --- | --- |
| 单人冒险 | 双击 `play.cmd` | `java -jar zuul-1.0.0.jar --solo` |
| 临时文字游戏 | 双击 `console.cmd` | `java -jar zuul-1.0.0.jar` |
| 本机双窗口位置演示 | 双击 `demo.cmd` | `java -jar zuul-1.0.0.jar --demo` |

首次进入选择“新游戏”。向南到计算机实验室询问值班员，随后按金色按钮或“提示”继续调查。点击地图上走过的地点可选择原路返回的站数。背包显示携带总重和拾取预览。全角空格也会触发“全部放下”的确认，取消后物品不变。

主菜单的“继续游戏”读取最近进度。三个手动档可留作不同阶段的备份。新游戏会重置当前玩家的自动档，保留手动档和字号。若某一档损坏，先备份整个 data 目录，换用正常槽位。请勿在运行期间移动数据库。

默认玩家“小林”的进度写入 `data/campus.db`，单独演示使用 `data/demo.db`。关闭游戏后可备份 data 文件夹。升级时请先解压到新目录，再复制备份。双窗口只在本机同步位置，两个玩家各有自己的背包和进度。

## 启动与续玩

在解压后的游戏目录打开终端。下列示例使用同一位玩家和同一份存档。请先退出一个窗口，再从另一种入口启动。

```powershell
java -jar zuul-1.0.0.jar --help
java -jar zuul-1.0.0.jar --solo Lin "data/校园 夜间.db"
java -jar zuul-1.0.0.jar --save Lin "data/校园 夜间.db"
```

控制台输入 `help save` 查看用法，`save 1` 保存，`save list` 只查看槽位，`load 1` 读回进度并更新自动档。退出用 `quit`。若未指定 `--save`，控制台的手动档也会在退出时消失。

## 分开启动本机演示

如果已启动 `demo.cmd`，请先关闭两个演示窗口。分开启动时，三个进程仍需在同一台电脑上运行。

| 启动顺序 | Windows | 其他系统分别在三个终端运行 |
| --- | --- | --- |
| 1. 启动本机服务 | 双击 `server.cmd` | `java -jar zuul-1.0.0.jar --server 4242 data/demo.db` |
| 2. 连接玩家 Lin | 双击 `client.cmd` | `java -jar zuul-1.0.0.jar --desktop Lin 4242` |
| 3. 连接玩家 Zhou | 双击 `client-2.cmd` | `java -jar zuul-1.0.0.jar --desktop Zhou 4242` |

等服务端显示 `Listening on 127.0.0.1:4242` 后再启动两个客户端。在其中一个窗口移动，另一个窗口的地图应同步更新同伴位置。退出时先关闭客户端，再在服务端按 Ctrl+C。

若 4242 已占用，在终端运行 `java -jar zuul-1.0.0.jar --server 0 data/demo.db`，从监听提示读取系统分配的端口。另开两个终端，执行表中的两条客户端命令，把 4242 替换为实际端口。

## 常见启动问题

`--help` 正常退出，状态码为 0。模式、参数个数、名称或端口格式有误时，程序向标准错误打印用法并返回 2。路径含空格要加双引号。数据库打不开时检查目录写入权限，连接失败时检查端口和服务端进程。联机玩家名限 1 至 16 个字母、汉字、数字、下划线或短横线。
