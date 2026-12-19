# JSON 校园地图

[地图资源](../../src/main/resources/campus.json) 与程序一同打包。修改后用 `./mvnw clean verify` 重建。示例中第二个房间只能进入，没有返程出口。

```json
{
  "start": "a",
  "rooms": [
    {"id": "a", "title": "入口", "description": "at the entrance", "exits": {"east": "b"}},
    {"id": "b", "title": "终点", "description": "at the end", "exits": {}}
  ]
}
```

- `id` 是持久化和同步使用的唯一标识。调整标题或说明时应保留 ID。标题给桌面端，描述给原版英文控制台。
- 第一遍创建房间索引，第二遍解析有向出口，因此允许前向引用。每个出口对应 north、east、south 或 west 之一，目标必须已定义。反向出口需显式配置。
- 从起点按普通出口和所有传送落点广度优先遍历。每个房间只入队一次，时间复杂度为 O(房间数 + 出口数 + 传送落点数)。校验不会抽取随机数。发现不可达房间时报告其 ID，成功后锁定连接。
- 进入传送室时才随机选择一个落点并检查门禁。拒绝进入时，入口、落点和步数均不计入探索。
- 房间共用建图时的只读目录。三间房的地图从入口走进单向路尽头后，`map` 仍显示探索 2/3，未去过的分支也会列出。
- [CampusMapTest](../../src/test/java/cn/edu/whut/sept/zuul/CampusMapTest.java) 逐条核对五个房间和八个出口，覆盖坏 JSON、空地图、字段缺失、类型错误、重复标识、未知起点和目标、非法方向、不可达房间及单向通道。
