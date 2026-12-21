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

[候选版至正式版差异](https://github.com/bxy6666/world-of-zuul-1-template/compare/v1.0.0-rc.3...v1.0.0) · [首发验收记录](docs/testing/DAY07.md) · [全部版本](README.md#版本演进)
