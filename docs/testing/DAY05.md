# 单人桌面与进度恢复验收

> 本页记录 v0.6.0 至 v0.8.0 的四项更新（原编号 V17–V20）。复验请使用最后一次验收的 [v0.8.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0) 源码。当前界面和下载包见[桌面优化验收](V28-DESKTOP.md)与[操作手册](CANDIDATE.md)。

在项目根目录用 JDK 17 或更新版本构建。桌面验收需要可显示窗口的环境。脚本在 target 下创建独立数据库，失败时保留当次目录。再次运行 clean 前请先复制需要的截图。

```powershell
.\scripts\verify.ps1
.\scripts\verify-desktop.ps1
```

脚本用 Swing 按钮模型触发操作，读取窗口收到的游戏快照。截图只绘制应用内容区。脚本还会验证数据库路径不可用时能否重试、取消新游戏是否保留原进度、密码框能否退格和清空、重开后是否从正门出发。

## 逐项复验

| 更新原编号 | 操作 | 判定依据 |
| --- | --- | --- |
| V17 | 正门用 `look campus map` 查多词物品。打开背包拾取手电，向南拾取应急电池，再点跳线，尝试拾取并取消“全部放下”。 | 手电 600 克，电池 9400 克，跳线超出 1 克。拒绝和取消后地面、背包不变。 |
| V18 | 新游戏依次向东、西、南、东走，拿门禁卡。点地图上的正门，选择 2 步。回正门后向南、东走，再点正门并改选 4 步。 | 第一次返回后还有两条记录，第二次回到起点后历史为空。共 12 步，探索 4 处，仍持门禁卡。 |
| V19 | 在配电室维修前保存到槽 1，维修后存槽 2，调至 18 号字，向西走并取消对槽 1 的覆盖。关窗后以同名和同库继续。 | 自动档在办公室。槽 1 带保险丝，槽 2 已恢复供电且保留工具箱，读取后字号仍是 18。另一个新玩家默认为 14。 |
| V20 | 无卡试开仓，找值班员、取卡，先缺件试修。取回保险丝和工具箱并核对两条线索，修复后存入槽 1。重启并移至办公室再读档，前往数据中心，先输入错误密码再更正。 | 正确读回配电室和任务。错误密码不能取得授权。在控制室恢复系统后可以继续探索并回看首次结算。 |

## 两次进程运行同一条路线

以下文件含完整解谜过程。复验必须从新库开始，两段输入使用同一路径。

```powershell
$db = Join-Path $env:TEMP ("zuul-" + [guid]::NewGuid() + ".db")
Get-Content docs/testing/desktop-before.txt | java -jar target/zuul-0.8.0.jar --save Lin $db
Get-Content docs/testing/desktop-after.txt  | java -jar target/zuul-0.8.0.jar --save Lin $db
```

[前半段输入](desktop-before.txt) · [重启后输入](desktop-after.txt) · [桌面操作源码](https://github.com/bxy6666/world-of-zuul-1-template/blob/v0.8.0/scripts/desktop/SoloProbe.java) · [截图](../screenshots/README.md)

两端沿此路线均为 **28 步、11/12 个场景**，获得“点亮校园”“档案解谜者”“守夜人”。本路线绕开随机传送室。计时依实际执行速度变化。Day 4 的 night-before 和 night-after 走的是另一条路线，仍由 CI 独立回归。
