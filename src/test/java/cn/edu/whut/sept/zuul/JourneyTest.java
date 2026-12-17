package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JourneyTest {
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
