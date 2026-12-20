package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 验证连续撤回、传送落点和跨版本存档。 */
class TravelTest {
    /** 失败移动和查询不会入栈，连续返回也不能改变先前取得的历史快照。 */
    @Test
    void onlyRealMovesEnterTheStack() {
        GameEngine game = new GameEngine();
        assertTrue(game.execute("back").message().contains("没有可返回"));
        game.execute("go east");
        assertEquals("outside", game.execute("back").room().id());
        game.execute("go south");
        game.execute("go east");
        Player saved = game.state().player();
        for (String input : List.of("go south", "go", "back east", "look", "help", "unknown")) {
            assertSame(saved, game.execute(input).player());
        }
        assertThrows(UnsupportedOperationException.class, () -> saved.history().clear());
        assertEquals("lab", game.execute("back").room().id());
        assertEquals("outside", game.execute("back").room().id());
        assertTrue(game.execute("back").player().history().isEmpty());
        assertEquals(2, saved.history().size());
    }

    /** 回退写档失败时，当前位置和整条历史路线都必须保留。 */
    @Test
    void failedUndoPreservesTheWholeStack() {
        CampusMap map = CampusMap.standard();
        Player player = new Player("Lin", map.room("lab"), List.of(map.start()));
        GameEngine game = new GameEngine(player, CommandRegistry.standard(),
                next -> { throw new IOException("write error"); });
        assertTrue(game.execute("back").message().contains("Save failed"));
        assertSame(player, game.state().player());
    }

    /** 相同种子应重现同一组传送结果，四个普通落点均可到达，回退时跳过传送室。 */
    @Test
    void seededPortalOnlyChoosesOrdinaryDestinationsAndBackSkipsIt() {
        CampusMap map = CampusMap.standard();
        GameEngine a = new GameEngine(map.start(), CommandRegistry.standard(new Random(42)));
        GameEngine b = new GameEngine(map.start(), CommandRegistry.standard(new Random(42)));
        a.execute("go west");
        b.execute("go west");
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 48; i++) {
            CommandResult result = a.execute("go north");
            CommandResult replay = b.execute("go north");
            assertSame(result.room(), replay.room());
            assertEquals(result.message(), replay.message());
            assertEquals(result.player().history(), replay.player().history());
            assertTrue(result.message().contains("异常传送室"));
            seen.add(result.room().id());
            assertSame(map.room("pub"), a.execute("back").room());
            b.execute("back");
        }
        assertEquals(Set.of("outside", "theater", "lab", "office"), seen);
        assertSame(map.start(), a.execute("back").room());
    }

    /**
     * 加载地图时拒绝无效传送配置，包括空列表、循环、未知房间和重复落点。
     *
     * @param targets 嵌入地图的候选落点 JSON 片段
     */
    @ParameterizedTest
    @ValueSource(strings = {"[]", "null", "1", "[\"p\"]", "[\"a\"]", "[\"lost\"]", "[\"b\",\"b\"]"})
    void rejectsPortalLoopsMissingOrAmbiguousTargets(String targets) {
        String data = """
                {"start":"a","rooms":[
                  {"id":"a","title":"A","description":"a","exits":{"east":"b","north":"p"}},
                  {"id":"b","title":"B","description":"b","exits":{}},
                  {"id":"p","title":"P","description":"p","exits":{},"destinations":%s}]}
                """.formatted(targets);
        assertThrows(IllegalArgumentException.class, () -> CampusMap.parse(new StringReader(data)));
    }

    /**
     * 旧版位置记录从空历史开始，传送落点和回退出栈结果都应在重启后保留。
     *
     * @param dir 旧版位置数据库的临时目录
     * @throws Exception 创建旧表或重开迁移后的数据库失败
     */
    @Test
    void migratesOldPositionThenRestoresAndPopsPersistedHistory(@TempDir Path dir) throws Exception {
        Path db = dir.resolve("campus.db");
        try (var conn = DriverManager.getConnection("jdbc:sqlite:" + db);
                var sql = conn.createStatement()) {
            sql.execute("CREATE TABLE player_positions(player TEXT PRIMARY KEY, room_id TEXT NOT NULL)");
            sql.execute("INSERT INTO player_positions VALUES('Lin','pub')");
        }
        PositionStore store = new PositionStore(db);
        CampusMap map = CampusMap.standard();
        GameEngine game = store.resume("Lin", map);
        assertTrue(game.state().player().history().isEmpty());
        assertEquals("Lin", game.state().player().name());
        String end = game.execute("go north").room().id();
        GameEngine restored = new PositionStore(db).resume("Lin", CampusMap.standard());
        assertEquals(end, restored.state().room().id());
        assertEquals("pub", restored.execute("back").room().id());
        assertTrue(store.resume("Lin", map).state().player().history().isEmpty());
        assertSame(map.start(), store.resume("Zhou", map).state().room());
    }
}
