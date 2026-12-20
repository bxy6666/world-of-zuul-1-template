package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** 核对校园通道、探索足迹与移动步数，覆盖单向出口和随机传送。 */
class JourneyTest {
    /** 检查十二个场景的标识，并确认通往普通房间的出口都有返回通道。 */
    @Test
    void allNewScenesHaveAPathAndAReverseExit() {
        CampusMap map = CampusMap.standard();
        assertEquals(Set.of("outside", "theater", "pub", "lab", "office", "portal", "library",
                "activity", "warehouse", "power", "data", "control"), map.rooms().stream()
                .map(Room::id).collect(java.util.stream.Collectors.toSet()));
        for (Room room : map.rooms()) {
            for (String dir : room.directions()) {
                Room target = room.getExit(dir);
                if (!target.isPortal()) {
                    assertTrue(target.directions().stream().anyMatch(d -> target.getExit(d) == room));
                }
            }
        }
        assertSame(map.room("power"), map.room("office").getExit("east"));
        assertSame(map.room("library"), map.room("theater").getExit("north"));
    }

    /** 单向路尽头没有出口，仍应显示整张地图，不能把已访问地点数当作总数。 */
    @Test
    void allRoomsCountEvenFromAOneWayDeadEnd() {
        CampusMap map = CampusMap.parse(new java.io.StringReader("""
                {"start":"gate","rooms":[
                  {"id":"gate","title":"入口","description":"gate","exits":{"east":"end","west":"hill"}},
                  {"id":"end","title":"尽头","description":"end","exits":{}},
                  {"id":"hill","title":"山坡","description":"hill","exits":{}}
                ]}
                """));
        GameEngine game = new GameEngine(map, new java.util.Random(21));
        game.execute("go east");
        String result = game.execute("map").message();
        assertTrue(result.contains("探索 2/3 · 1 步"), result);
        assertTrue(result.contains("未访问 山坡"));
        assertTrue(result.contains("已访问 入口"));
        assertTrue(result.contains("当前位置 尽头"));
        assertTrue(game.execute("stats").message().contains("探索 2/3（66.7%）"));
        game.execute("back");
        game.execute("go west");
        String completed = game.execute("stats").message();
        assertTrue(completed.contains("探索 3/3（100.0%）"), completed);
        assertTrue(completed.contains("校园全览"), completed);
    }

    /** 重访不重复增加探索地点，返回计一步，撞墙不计步。 */
    @Test
    void visitsAreUniqueAndReturnIsOneStep() {
        GameEngine engine = new GameEngine();
        String start = engine.execute("map").message();
        assertTrue(start.contains("当前位置 校园正门"));
        assertTrue(start.contains("未访问 图书馆"));
        assertEquals("Use: map", engine.execute("map now").message());
        for (String command : List.of("go east", "go north", "back", "go north", "go north")) {
            engine.execute(command);
        }
        assertTrue(engine.execute("map").message().contains("探索 3/12 · 4 步"));
        assertTrue(engine.execute("map").message().contains("已访问 阶梯教室"));
    }

    /**
     * 重启后仍能查到传送室和落点，两处足迹来自同一次移动。
     *
     * @param path 存放旅程记录的临时目录
     * @throws Exception 保存或恢复旅程失败
     */
    @Test
    void portalEntryAndLandingSurviveRestart(@TempDir Path path) throws Exception {
        PositionStore store = new PositionStore(path.resolve("travel.db"));
        GameEngine game = store.resume("Lin", CampusMap.standard());
        game.execute("go west");
        String end = game.execute("go north").room().id();
        Journey trail = game.state().player().journey();
        assertTrue(trail.visited().containsAll(List.of("outside", "pub", "portal", end)));
        assertEquals(2, trail.steps());
        assertEquals(trail, store.resume("Lin", CampusMap.standard()).state().player().journey());
        assertThrows(UnsupportedOperationException.class, () -> trail.visited().clear());
    }
}
