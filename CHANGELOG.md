# 更新日志

## [v1.0.0](https://github.com/bxy6666/world-of-zuul-1-template/releases/tag/v1.0.0) · 2026-12-20

### 12 月 21 日 · v1.0.0 桌面优化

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

关闭旧版本，备份原目录的 `data` 文件夹。将正式版解压到新目录，再复制备份并用原玩家名继续。已验证从第三个候选包的一号手动档恢复配电室进度并通关。

[候选版至正式版差异](https://github.com/bxy6666/world-of-zuul-1-template/compare/7be2f7f0531246e8aee230eb16765d3e6e675cad...v1.0.0) · [首发验收记录](docs/testing/DAY07.md) · [全部版本](#版本演进)

## 版本演进

[七天开发计划](docs/DEVELOPMENT_PLAN.md) · [个人过程与缺陷记录](docs/psp/README.md) · [原始合并记录](docs/MERGES.md) · [全部标签](https://github.com/bxy6666/world-of-zuul-1-template/tags)

十个主版本共收录 28 项更新。点击版本号查看验收代码，展开下方明细可查到每项更新的任务、PR 和合并快照。测试数为该阶段最后一次全套测试的通过数。

| 主版本 | 分支 | 里程碑 | 完成内容 | 更新数 | 测试数 | 代码变化 |
| --- | --- | --- | --- | ---: | ---: | --- |
| [v0.1.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.1.0) | [V01](https://github.com/bxy6666/world-of-zuul-1-template/tree/V01) | [12/14](https://github.com/bxy6666/world-of-zuul-1-template/milestone/1?closed=1) | 工程基线与源码标注 | 4 | 18 | [对比模板](https://github.com/bxy6666/world-of-zuul-1-template/compare/9c688399fe804257567817fe9840b65fcbd81d23...v0.1.0) |
| [v0.2.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.2.0) | [V02](https://github.com/bxy6666/world-of-zuul-1-template/tree/V02) | [12/15](https://github.com/bxy6666/world-of-zuul-1-template/milestone/2?closed=1) | 命令重构与客户端原型 | 5 | 68 | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.1.0...v0.2.0) |
| [v0.3.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.3.0) | [V03](https://github.com/bxy6666/world-of-zuul-1-template/tree/V03) | [12/16](https://github.com/bxy6666/world-of-zuul-1-template/milestone/3?closed=1) | 物品、返回与背包 | 3 | 109 | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.2.0...v0.3.0) |
| [v0.4.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.4.0) | [V04](https://github.com/bxy6666/world-of-zuul-1-template/tree/V04) | [12/17](https://github.com/bxy6666/world-of-zuul-1-template/milestone/4?closed=1) | 校园地图与停电调查 | 2 | 118 | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.3.0...v0.4.0) |
| [v0.5.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.5.0) | [V05](https://github.com/bxy6666/world-of-zuul-1-template/tree/V05) | [12/17](https://github.com/bxy6666/world-of-zuul-1-template/milestone/4?closed=1) | 解谜与单人通关 | 2 | 138 | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.4.0...v0.5.0) |
| [v0.6.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.6.0) | [V06](https://github.com/bxy6666/world-of-zuul-1-template/tree/V06) | [12/18](https://github.com/bxy6666/world-of-zuul-1-template/milestone/5?closed=1) | 负重预览与路线回退 | 2 | 159 | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.5.0...v0.6.0) |
| [v0.7.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.7.0) | [V07](https://github.com/bxy6666/world-of-zuul-1-template/tree/V07) | [12/18](https://github.com/bxy6666/world-of-zuul-1-template/milestone/5?closed=1) | 分槽存档与玩家设置 | 1 | 183 | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.6.0...v0.7.0) |
| [v0.8.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.8.0) | [V08](https://github.com/bxy6666/world-of-zuul-1-template/tree/V08) | [12/18](https://github.com/bxy6666/world-of-zuul-1-template/milestone/5?closed=1) | 单人桌面交互 | 1 | 194 | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.7.0...v0.8.0) |
| [v0.9.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v0.9.0) | [V09](https://github.com/bxy6666/world-of-zuul-1-template/tree/V09) | [12/19](https://github.com/bxy6666/world-of-zuul-1-template/milestone/6?closed=1) | 质量检查与候选包 | 4 | 224 | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.8.0...v0.9.0) |
| [v1.0.0](https://github.com/bxy6666/world-of-zuul-1-template/tree/v1.0.0) | [V10](https://github.com/bxy6666/world-of-zuul-1-template/tree/V10) | [12/20](https://github.com/bxy6666/world-of-zuul-1-template/milestone/7?closed=1) | 发布验收与正式交付 | 4 | 255 | [对比上版](https://github.com/bxy6666/world-of-zuul-1-template/compare/v0.9.0...v1.0.0) |

`v0.4.0`、`v0.6.0`、`v0.7.0` 是 12 月 25 日按原验收提交补建的归档标签，源码中的构建版本号保持原样。正式发行页只有 [v1.0.0](https://github.com/bxy6666/world-of-zuul-1-template/releases/tag/v1.0.0)。`V01` 至 `V09` 分支指向相应的验收快照，`V10` 还包含首发后的桌面优化与完整开发记录。桌面优化后通过 258 项测试。

### 版内更新明细

下表的“原编号”沿用开发时的 Issue、PR 和截图编号。例如，原 V07 和 V08 分别验证地图和存档，两项都归在 `v0.2.0` 下。

<details>
<summary>v0.1.0　工程基线与源码标注（4 项）</summary>

| 原编号 | 版内更新 | Issue | PR | 合并快照 |
| --- | --- | --- | --- | --- |
| V01 | 项目初始化与原版运行 | [#1](https://github.com/bxy6666/world-of-zuul-1-template/issues/1) | [#2](https://github.com/bxy6666/world-of-zuul-1-template/pull/2) | [9180a0d](https://github.com/bxy6666/world-of-zuul-1-template/commit/9180a0dd230d82a2d8806b11f2f8ed6cdfdffe8a) |
| V02 | 原始工程分析与需求追踪 | [#3](https://github.com/bxy6666/world-of-zuul-1-template/issues/3) | [#4](https://github.com/bxy6666/world-of-zuul-1-template/pull/4) | [b85943e](https://github.com/bxy6666/world-of-zuul-1-template/commit/b85943efeabe9b0c327abfebcc5dc51371c4d2dc) |
| V03 | Maven 工程与原始回归测试 | [#5](https://github.com/bxy6666/world-of-zuul-1-template/issues/5) | [#6](https://github.com/bxy6666/world-of-zuul-1-template/pull/6) | [32d6070](https://github.com/bxy6666/world-of-zuul-1-template/commit/32d6070f1ebd4f1ec27829a870ece793473b8b17) |
| V04 | Javadoc、持续集成与首日验收 | [#7](https://github.com/bxy6666/world-of-zuul-1-template/issues/7) | [#8](https://github.com/bxy6666/world-of-zuul-1-template/pull/8) | [820aa29](https://github.com/bxy6666/world-of-zuul-1-template/commit/820aa29e388ed7ee4fdbc5296c42093b0041cb56) |

</details>

<details>
<summary>v0.2.0　命令重构与客户端原型（5 项）</summary>

| 原编号 | 版内更新 | Issue | PR | 合并快照 |
| --- | --- | --- | --- | --- |
| V05 | 命令注册与分派 | [#9](https://github.com/bxy6666/world-of-zuul-1-template/issues/9) | [#10](https://github.com/bxy6666/world-of-zuul-1-template/pull/10) | [b107f86](https://github.com/bxy6666/world-of-zuul-1-template/commit/b107f860563579be17206609c90776fa8bfd46fb) |
| V06 | 游戏引擎与多参数解析 | [#11](https://github.com/bxy6666/world-of-zuul-1-template/issues/11) | [#12](https://github.com/bxy6666/world-of-zuul-1-template/pull/12) | [4198cc5](https://github.com/bxy6666/world-of-zuul-1-template/commit/4198cc5296c8d616bf5d96ff344fcda9799f0a42) |
| V07 | JSON 地图与可达性 | [#13](https://github.com/bxy6666/world-of-zuul-1-template/issues/13) | [#14](https://github.com/bxy6666/world-of-zuul-1-template/pull/14) | [36e70d3](https://github.com/bxy6666/world-of-zuul-1-template/commit/36e70d30ee65c75d2f730c96673976402553d6fd) |
| V08 | SQLite 位置恢复 | [#15](https://github.com/bxy6666/world-of-zuul-1-template/issues/15) | [#16](https://github.com/bxy6666/world-of-zuul-1-template/pull/16) | [ac8485a](https://github.com/bxy6666/world-of-zuul-1-template/commit/ac8485ac3841c17ea7f2675e3662dac48858fb97) |
| V09 | Swing 双客户端同步原型 | [#17](https://github.com/bxy6666/world-of-zuul-1-template/issues/17) | [#18](https://github.com/bxy6666/world-of-zuul-1-template/pull/18) | [00abafe](https://github.com/bxy6666/world-of-zuul-1-template/commit/00abafe9270bcbaa48c852899af77b8626baf27c) |

</details>

<details>
<summary>v0.3.0　物品、返回与背包（3 项）</summary>

| 原编号 | 版内更新 | Issue | PR | 合并快照 |
| --- | --- | --- | --- | --- |
| V10 | 房间物品与 look | [#19](https://github.com/bxy6666/world-of-zuul-1-template/issues/19) | [#20](https://github.com/bxy6666/world-of-zuul-1-template/pull/20) | [7c4afbf](https://github.com/bxy6666/world-of-zuul-1-template/commit/7c4afbf1922d8bfc91fecf8cf4f0a6979b40c0c4) |
| V11 | 独立玩家、连续返回与随机传送 | [#21](https://github.com/bxy6666/world-of-zuul-1-template/issues/21) | [#22](https://github.com/bxy6666/world-of-zuul-1-template/pull/22) | [aac3597](https://github.com/bxy6666/world-of-zuul-1-template/commit/aac3597fc026acd3b3bf9f3915bb6a47e69f082e) |
| V12 | 背包、负重、魔法饼干与桌面操作 | [#23](https://github.com/bxy6666/world-of-zuul-1-template/issues/23) | [#24](https://github.com/bxy6666/world-of-zuul-1-template/pull/24) | [8096f52](https://github.com/bxy6666/world-of-zuul-1-template/commit/8096f521a0531ecf6de84a2bfe5650a748c7a392) |

</details>

<details>
<summary>v0.4.0　校园地图与停电调查（2 项）</summary>

| 原编号 | 版内更新 | Issue | PR | 合并快照 |
| --- | --- | --- | --- | --- |
| V13 | 十二场景地图与探索记录 | [#25](https://github.com/bxy6666/world-of-zuul-1-template/issues/25) | [#26](https://github.com/bxy6666/world-of-zuul-1-template/pull/26) | [9b5dab4](https://github.com/bxy6666/world-of-zuul-1-template/commit/9b5dab462c1e16a70482d32753506acf80b16948) |
| V14 | 停电主线、NPC 对话和分级提示 | [#27](https://github.com/bxy6666/world-of-zuul-1-template/issues/27) | [#28](https://github.com/bxy6666/world-of-zuul-1-template/pull/28) | [4093b0c](https://github.com/bxy6666/world-of-zuul-1-template/commit/4093b0ceafa364eca63b3dcb47fad4855dba11d7) |

</details>

<details>
<summary>v0.5.0　解谜与单人通关（2 项）</summary>

| 原编号 | 版内更新 | Issue | PR | 合并快照 |
| --- | --- | --- | --- | --- |
| V15 | 门禁、维修、密码与物品找回 | [#29](https://github.com/bxy6666/world-of-zuul-1-template/issues/29) | [#30](https://github.com/bxy6666/world-of-zuul-1-template/pull/30) | [62391aa](https://github.com/bxy6666/world-of-zuul-1-template/commit/62391aade8960779bbc8f875fc044f63ad443b96) |
| V16 | 单人结局、成就与手动存档 | [#31](https://github.com/bxy6666/world-of-zuul-1-template/issues/31) | [#32](https://github.com/bxy6666/world-of-zuul-1-template/pull/32) | [0399cc4](https://github.com/bxy6666/world-of-zuul-1-template/commit/0399cc49e314a85e355cadd1a3923c90e475c7b5) |

</details>

<details>
<summary>v0.6.0　负重预览与路线回退（2 项）</summary>

| 原编号 | 版内更新 | Issue | PR | 合并快照 |
| --- | --- | --- | --- | --- |
| V17 | 负重预览与背包操作 | [#39](https://github.com/bxy6666/world-of-zuul-1-template/issues/39) | [#40](https://github.com/bxy6666/world-of-zuul-1-template/pull/40) | [170f3e7](https://github.com/bxy6666/world-of-zuul-1-template/commit/170f3e7382a3c8647a88c3b70a0d84957ae5dd80) |
| V18 | 历史路线与按站返回 | [#41](https://github.com/bxy6666/world-of-zuul-1-template/issues/41) | [#42](https://github.com/bxy6666/world-of-zuul-1-template/pull/42) | [5146d06](https://github.com/bxy6666/world-of-zuul-1-template/commit/5146d06398e5aeb81ed3765e21dd6b3850a46185) |

</details>

<details>
<summary>v0.7.0　分槽存档与玩家设置（1 项）</summary>

| 原编号 | 版内更新 | Issue | PR | 合并快照 |
| --- | --- | --- | --- | --- |
| V19 | 三槽存档、玩家字号与旧档保护 | [#43](https://github.com/bxy6666/world-of-zuul-1-template/issues/43) | [#45](https://github.com/bxy6666/world-of-zuul-1-template/pull/45) | [0510466](https://github.com/bxy6666/world-of-zuul-1-template/commit/0510466904a2636c1254a6244bc502e3f785ede8) |

</details>

<details>
<summary>v0.8.0　单人桌面交互（1 项）</summary>

| 原编号 | 版内更新 | Issue | PR | 合并快照 |
| --- | --- | --- | --- | --- |
| V20 | 单人菜单、场景按钮与桌面通关 | [#47](https://github.com/bxy6666/world-of-zuul-1-template/issues/47) | [#48](https://github.com/bxy6666/world-of-zuul-1-template/pull/48) | [e6c3762](https://github.com/bxy6666/world-of-zuul-1-template/commit/e6c3762cd459b21ab167f8a1539e7ad744005ef5) |

</details>

<details>
<summary>v0.9.0　质量检查与候选包（4 项）</summary>

| 原编号 | 版内更新 | Issue | PR | 合并快照 |
| --- | --- | --- | --- | --- |
| V21 | 传送可达性、单向路与背包边界 | [#51](https://github.com/bxy6666/world-of-zuul-1-template/issues/51) | [#53](https://github.com/bxy6666/world-of-zuul-1-template/pull/53) | [408dbcc](https://github.com/bxy6666/world-of-zuul-1-template/commit/408dbcc340d660f2bc627623b86443cd5da032ff) |
| V22 | 跨进程重启、损坏槽位保护与双连接回归 | [#54](https://github.com/bxy6666/world-of-zuul-1-template/issues/54) | [#56](https://github.com/bxy6666/world-of-zuul-1-template/pull/56) | [64d7d1c](https://github.com/bxy6666/world-of-zuul-1-template/commit/64d7d1c0c73e3da750ea5d54d793fa7dd80049ce) |
| V23 | 覆盖率门槛、静态分析与夜景重绘 | [#57](https://github.com/bxy6666/world-of-zuul-1-template/issues/57) | [#59](https://github.com/bxy6666/world-of-zuul-1-template/pull/59) | [095effe](https://github.com/bxy6666/world-of-zuul-1-template/commit/095effef1756e295169119483ddb645a66db1cf9) |
| V24 | 桌面操作确认、解压验收与候选包 | [#60](https://github.com/bxy6666/world-of-zuul-1-template/issues/60) | [#63](https://github.com/bxy6666/world-of-zuul-1-template/pull/63) | [72fab92](https://github.com/bxy6666/world-of-zuul-1-template/commit/72fab924a6569733f61013a90ea8d2ed00d3f404) |

</details>

<details>
<summary>v1.0.0　发布验收与正式交付（4 项）</summary>

| 原编号 | 版内更新 | Issue | PR | 合并快照 |
| --- | --- | --- | --- | --- |
| V25 | 主题帮助与设计对照 | [#64](https://github.com/bxy6666/world-of-zuul-1-template/issues/64) | [#65](https://github.com/bxy6666/world-of-zuul-1-template/pull/65) | [a6856f2](https://github.com/bxy6666/world-of-zuul-1-template/commit/a6856f21fc57046ec600c274959e3ffe9dccec1b) |
| V26 | 只读槽位清单与过程统计 | [#66](https://github.com/bxy6666/world-of-zuul-1-template/issues/66) | [#67](https://github.com/bxy6666/world-of-zuul-1-template/pull/67) | [3e2aaee](https://github.com/bxy6666/world-of-zuul-1-template/commit/3e2aaeeaebef11602149dba947ab16beec7bbc89) |
| V27 | 启动校验、标准 UML 图集与候选包复验 | [#68](https://github.com/bxy6666/world-of-zuul-1-template/issues/68) | [#69](https://github.com/bxy6666/world-of-zuul-1-template/pull/69) | [7be2f7f](https://github.com/bxy6666/world-of-zuul-1-template/commit/7be2f7f0531246e8aee230eb16765d3e6e675cad) |
| V28 | 正式发布与[桌面优化](docs/testing/V28-DESKTOP.md) | [#72](https://github.com/bxy6666/world-of-zuul-1-template/issues/72) · [#74](https://github.com/bxy6666/world-of-zuul-1-template/issues/74) | [#73](https://github.com/bxy6666/world-of-zuul-1-template/pull/73) · [#75](https://github.com/bxy6666/world-of-zuul-1-template/pull/75) | [3459784](https://github.com/bxy6666/world-of-zuul-1-template/commit/3459784ad88606610df9356ccc216d837786a4a8) · [7cda0fb](https://github.com/bxy6666/world-of-zuul-1-template/commit/7cda0fba4433d133f16163fbc17452267d3a3bb4) |

</details>
