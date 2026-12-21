# 更新日志

## [v1.0.0](https://github.com/bxy6666/world-of-zuul-1-template/releases/tag/v1.0.0) · 2026-12-20

### 12 月 21 日 · V28 桌面优化

- 在校园地图上左击相邻建筑可沿路前进，右击历史地点可预览回程。侧边罗盘标出方向与出口，门禁判断沿用游戏引擎的规则。
- 按 M 切换地图与十二处房间近景。地面物品、灯光和设备根据实际进度变化。可以单独关闭动效。
- 底部保留中文操作和英文命令。按 F2 输入、F3 展开记录，核对 `look` 的物品描述和 `items` 的两列总重。背包支持双击或回车操作，放下全部物品仍需确认。
- [桌面优化包](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0-desktop.zip)解压到独立目录。先备份原目录的 `data`，再按[游戏指南](docs/testing/CANDIDATE.md#存档与升级)迁移。已用首发版存档在优化版中继续通关。

[任务 #74](https://github.com/bxy6666/world-of-zuul-1-template/issues/74) · [改动与提交 #75](https://github.com/bxy6666/world-of-zuul-1-template/pull/75) · [实机插图](docs/screenshots/README.md) · [258 项测试和成品验收](docs/testing/V28-DESKTOP.md)

### 12 月 20 日 · 首次发布

[首发包](https://github.com/bxy6666/world-of-zuul-1-template/releases/download/v1.0.0/zuul-1.0.0.zip)和 [v1.0.0 标签](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0)保留当天的交付内容。玩家从校园正门出发，调查停电原因，寻找维修物资，恢复供电，最终解开数据中心门禁。十二个场景可以自由探索，主线无需依赖随机事件。

#### 玩法

- 用 `look` 查看房间与物品，选择地面物品后可预览拾取重量。放下全部物品时，桌面版会先请求确认。
- `back list` 展示来路，`back N` 支持多步返回。移动失败和步数超限都会保留原路线。经过传送室后也可返回进入前的位置。
- 使用 `take`、`drop` 和 `items` 管理背包。找到魔法饼干后可用 `eat cookie` 增加负重上限。
- 从 Swing 菜单或控制台开始游戏。同一玩家和数据库可跨入口续玩，保留自动进度、三个手动档和字号。请先关闭正在使用该存档的窗口。
- 本机双窗口演示可观察另一位玩家的位置。双方独立保存背包和剧情进度。

#### 自第三个候选版以来

- 新增 `--version`。版本号取自当前 JAR 的清单，查询不会初始化存档。
- Windows 压缩包增加本机服务及两位玩家的独立启动脚本，保留单人、控制台和双窗口入口。随包提供[首发指南](https://github.com/bxy6666/world-of-zuul-1-template/blob/v1.0.0/docs/testing/CANDIDATE.md)。
- 将 JUnit 测试与 Swing 验收程序纳入严格 Javadoc 校验。打包时核对文件清单、版本、压缩包完整性和跨进程存档。

#### 从候选版升级

关闭旧版本，备份原目录的 `data` 文件夹。将正式版解压到新目录，再复制备份并用原玩家名继续。已验证从 `v1.0.0-rc.3` 的一号手动档恢复配电室进度并通关。

[候选版至正式版差异](https://github.com/bxy6666/world-of-zuul-1-template/compare/v1.0.0-rc.3...v1.0.0) · [首发验收记录](docs/testing/DAY07.md) · [全部版本](#版本演进)

## 版本演进

[七天开发计划](docs/DEVELOPMENT_PLAN.md) · [个人过程与缺陷记录](docs/psp/README.md) · [分支与合并提交](docs/MERGES.md) · [全部标签](https://github.com/bxy6666/world-of-zuul-1-template/tags)

| 里程碑 | 迭代 | 完成内容 | 阶段标签 | 代码变化 |
| --- | --- | --- | --- | --- |
| [12 月 14 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/1?closed=1) | V01–V04 | 原版运行、结构分析与 Javadoc | [v0.1.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0) | [对比模板](https://github.com/bxy6666/world-of-zuul-1-template/compare/9c688399fe804257567817fe9840b65fcbd81d23...v0.1.0) |
| [12 月 15 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/2?closed=1) | V05–V09 | 命令重构、地图加载与双窗口原型 | [v0.2.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.1.0...v0.2.0) |
| [12 月 16 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/3?closed=1) | V10–V12 | 物品、背包、返回与传送 | [v0.3.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.3.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.2.0...v0.3.0) |
| [12 月 17 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/4?closed=1) | V13–V16 | 十二场景、解谜、存读档与单人通关 | [v0.5.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.3.0...v0.5.0) |
| [12 月 18 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/5?closed=1) | V17–V20 | 物品预览、路线回退、多存档与全鼠标通关 | [v0.8.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.5.0...v0.8.0) |
| [12 月 19 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/6?closed=1) | V21–V24 | 边界回归、跨进程读档、质量检查与候选包 | [v0.9.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.8.0...v0.9.0) |
| [12 月 20 日](https://github.com/bxy6666/world-of-zuul-1-template/milestone/7) | V25–V28 | 帮助查询、只读列档、UML 图集、验收与正式发布 | [v1.0.0](https://github.com/bxy6666/world-of-zuul-1-template/releases/tag/v1.0.0) | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.9.0...v1.0.0) |

2026 年 12 月 21 日的[桌面优化](https://github.com/bxy6666/world-of-zuul-1-template/pull/75)、[报告初稿](https://github.com/bxy6666/world-of-zuul-1-template/pull/77)及[报告修订](https://github.com/bxy6666/world-of-zuul-1-template/pull/79)沿用 V28 分支。`v1.0.0` 标签固定在 12 月 20 日的[首发提交](https://github.com/bxy6666/world-of-zuul-1-template/commit/3459784)，[当前桌面版源码](https://github.com/bxy6666/world-of-zuul-1-template/tree/7cda0fba4433d133f16163fbc17452267d3a3bb4)包含新的地图、近景和命令栏。

### 逐版任务、合并请求与源码

| 阶段 | 内容 | Issue | 合并请求 | 版本 |
| --- | --- | --- | --- | --- |
| V01 | 项目初始化与原版运行 | [#1](https://github.com/bxy6666/world-of-zuul-1-template/issues/1) | [#2](https://github.com/bxy6666/world-of-zuul-1-template/pull/2) | [v0.1.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0-dev.1) |
| V02 | 原始工程分析与需求追踪 | [#3](https://github.com/bxy6666/world-of-zuul-1-template/issues/3) | [#4](https://github.com/bxy6666/world-of-zuul-1-template/pull/4) | [v0.1.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0-dev.2) |
| V03 | Maven 工程与原始回归测试 | [#5](https://github.com/bxy6666/world-of-zuul-1-template/issues/5) | [#6](https://github.com/bxy6666/world-of-zuul-1-template/pull/6) | [v0.1.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0-dev.3) |
| V04 | Javadoc、持续集成与首日验收 | [#7](https://github.com/bxy6666/world-of-zuul-1-template/issues/7) | [#8](https://github.com/bxy6666/world-of-zuul-1-template/pull/8) | [v0.1.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0) |
| V05 | 命令注册与分派 | [#9](https://github.com/bxy6666/world-of-zuul-1-template/issues/9) | [#10](https://github.com/bxy6666/world-of-zuul-1-template/pull/10) | [v0.2.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0-dev.1) |
| V06 | 游戏引擎与多参数解析 | [#11](https://github.com/bxy6666/world-of-zuul-1-template/issues/11) | [#12](https://github.com/bxy6666/world-of-zuul-1-template/pull/12) | [v0.2.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0-dev.2) |
| V07 | JSON 地图与可达性 | [#13](https://github.com/bxy6666/world-of-zuul-1-template/issues/13) | [#14](https://github.com/bxy6666/world-of-zuul-1-template/pull/14) | [v0.2.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0-dev.3) |
| V08 | SQLite 位置恢复 | [#15](https://github.com/bxy6666/world-of-zuul-1-template/issues/15) | [#16](https://github.com/bxy6666/world-of-zuul-1-template/pull/16) | [v0.2.0-dev.4](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0-dev.4) |
| V09 | Swing 双客户端同步原型 | [#17](https://github.com/bxy6666/world-of-zuul-1-template/issues/17) | [#18](https://github.com/bxy6666/world-of-zuul-1-template/pull/18) | [v0.2.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0) |
| V10 | 房间物品与 look | [#19](https://github.com/bxy6666/world-of-zuul-1-template/issues/19) | [#20](https://github.com/bxy6666/world-of-zuul-1-template/pull/20) | [v0.3.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.3.0-dev.1) |
| V11 | 独立玩家、连续返回与随机传送 | [#21](https://github.com/bxy6666/world-of-zuul-1-template/issues/21) | [#22](https://github.com/bxy6666/world-of-zuul-1-template/pull/22) | [v0.3.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.3.0-dev.2) |
| V12 | 背包、负重、魔法饼干与桌面操作 | [#23](https://github.com/bxy6666/world-of-zuul-1-template/issues/23) | [#24](https://github.com/bxy6666/world-of-zuul-1-template/pull/24) | [v0.3.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.3.0) |
| V13 | 十二场景地图与探索记录 | [#25](https://github.com/bxy6666/world-of-zuul-1-template/issues/25) | [#26](https://github.com/bxy6666/world-of-zuul-1-template/pull/26) | [v0.5.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0-dev.1) |
| V14 | 停电主线、NPC 对话和分级提示 | [#27](https://github.com/bxy6666/world-of-zuul-1-template/issues/27) | [#28](https://github.com/bxy6666/world-of-zuul-1-template/pull/28) | [v0.5.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0-dev.2) |
| V15 | 门禁、维修、密码与物品找回 | [#29](https://github.com/bxy6666/world-of-zuul-1-template/issues/29) | [#30](https://github.com/bxy6666/world-of-zuul-1-template/pull/30) | [v0.5.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0-dev.3) |
| V16 | 单人结局、成就与手动存档 | [#31](https://github.com/bxy6666/world-of-zuul-1-template/issues/31) | [#32](https://github.com/bxy6666/world-of-zuul-1-template/pull/32) | [v0.5.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0) |
| V17 | 负重预览与背包操作 | [#39](https://github.com/bxy6666/world-of-zuul-1-template/issues/39) | [#40](https://github.com/bxy6666/world-of-zuul-1-template/pull/40) | [v0.8.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0-dev.1) |
| V18 | 历史路线与按站返回 | [#41](https://github.com/bxy6666/world-of-zuul-1-template/issues/41) | [#42](https://github.com/bxy6666/world-of-zuul-1-template/pull/42) | [v0.8.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0-dev.2) |
| V19 | 三槽存档、玩家字号与旧档保护 | [#43](https://github.com/bxy6666/world-of-zuul-1-template/issues/43) | [#45](https://github.com/bxy6666/world-of-zuul-1-template/pull/45) | [v0.8.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0-dev.3) |
| V20 | 单人菜单、场景按钮与桌面通关 | [#47](https://github.com/bxy6666/world-of-zuul-1-template/issues/47) | [#48](https://github.com/bxy6666/world-of-zuul-1-template/pull/48) | [v0.8.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0) |
| V21 | 传送可达性、单向路与背包边界 | [#51](https://github.com/bxy6666/world-of-zuul-1-template/issues/51) | [#53](https://github.com/bxy6666/world-of-zuul-1-template/pull/53) | [v0.9.0-dev.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0-dev.1) |
| V22 | 跨进程重启、损坏槽位保护与双连接回归 | [#54](https://github.com/bxy6666/world-of-zuul-1-template/issues/54) | [#56](https://github.com/bxy6666/world-of-zuul-1-template/pull/56) | [v0.9.0-dev.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0-dev.2) |
| V23 | 覆盖率门槛、静态分析与夜景重绘 | [#57](https://github.com/bxy6666/world-of-zuul-1-template/issues/57) | [#59](https://github.com/bxy6666/world-of-zuul-1-template/pull/59) | [v0.9.0-dev.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0-dev.3) |
| V24 | 桌面操作确认、解压验收与候选包 | [#60](https://github.com/bxy6666/world-of-zuul-1-template/issues/60) | [#63](https://github.com/bxy6666/world-of-zuul-1-template/pull/63) | [v0.9.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0) |
| V25 | 主题帮助与设计对照 | [#64](https://github.com/bxy6666/world-of-zuul-1-template/issues/64) | [#65](https://github.com/bxy6666/world-of-zuul-1-template/pull/65) | [v1.0.0-rc.1](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0-rc.1) |
| V26 | 只读槽位清单与过程统计 | [#66](https://github.com/bxy6666/world-of-zuul-1-template/issues/66) | [#67](https://github.com/bxy6666/world-of-zuul-1-template/pull/67) | [v1.0.0-rc.2](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0-rc.2) |
| V27 | 启动校验、标准 UML 图集与候选包复验 | [#68](https://github.com/bxy6666/world-of-zuul-1-template/issues/68) | [#69](https://github.com/bxy6666/world-of-zuul-1-template/pull/69) | [v1.0.0-rc.3](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0-rc.3) |
| V28 | 正式发布与[桌面优化](docs/testing/V28-DESKTOP.md) | [#72](https://github.com/bxy6666/world-of-zuul-1-template/issues/72) · [#74](https://github.com/bxy6666/world-of-zuul-1-template/issues/74) | [#73](https://github.com/bxy6666/world-of-zuul-1-template/pull/73) · [#75](https://github.com/bxy6666/world-of-zuul-1-template/pull/75) | [v1.0.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0) |
