package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 独立重建引擎和地图，按玩家实际输入验证自动续玩及手动回档。 */
class EndingTest {
    /**
     * 从配电室续玩后保留首次结算，读取通关前的手动档则恢复未结算状态。
     *
     * @param directory 多次启动共用的临时存档目录
     * @throws Exception 写入或恢复游戏进度失败
     */
    @Test
    void survivesShutdownAtPowerRoomAndFreezesFirstCompletion(@TempDir Path directory) throws Exception {
        Path db = directory.resolve("night.db");
        GameEngine game = new PositionStore(db).resume("小林", CampusMap.standard());
        PuzzleTest.play(game, PuzzleTest.KIT + ";repair;save");
        assertEquals("power", game.state().room().id());
        assertTrue(game.state().player().story().done().contains(Story.Flag.POWERED));
        GameEngine restarted = new PositionStore(db).resume("小林", CampusMap.standard());
        assertEquals(game.state().player().inventory(), restarted.state().player().inventory());
        assertEquals(game.state().player().story(), restarted.state().player().story());
        assertEquals(game.state().player().journey(), restarted.state().player().journey());
        PuzzleTest.play(restarted, PuzzleTest.DATA + ";unlock 3142;go south");
        String ending = restarted.execute("use console").message();
        assertTrue(ending.contains("通关"));
        assertTrue(ending.contains("11/12（91.7%）"));
        Score score = restarted.state().player().journey().ending();
        assertEquals(List.of("点亮校园", "档案解谜者", "守夜人"), score.awards());
        assertThrows(UnsupportedOperationException.class, () -> score.awards().clear());
        String summary = restarted.execute("stats").message();
        assertEquals(summary, restarted.execute("stats").message());
        assertTrue(restarted.execute("use console").message().contains("已恢复"));
        restarted.execute("back");
        assertEquals(summary, restarted.execute("stats").message());
        GameEngine later = new PositionStore(db).resume("小林", CampusMap.standard());
        assertEquals(summary, later.execute("stats").message());
        assertEquals("power", later.execute("load").room().id());
        assertNull(later.state().player().journey().ending());
        assertEquals("power", new PositionStore(db).resume("小林", CampusMap.standard()).state().room().id());
    }

    /** 旧存档没有地图总数字段，首次成绩仍按当时的十二个校园场景显示。 */
    @Test
    void readsTheOriginalTwelveRoomEndingWithoutTotal() {
        Score legacy = new com.google.gson.Gson().fromJson("""
                {"explored":11,"steps":28,"millis":7000,"awards":["守夜人"]}
                """, Score.class);
        assertEquals(12, legacy.total());
        assertEquals("探索 11/12（91.7%） · 28 步\n耗时 0 分 07 秒\n成就 · 守夜人", legacy.summary());
    }

    /** 将传送室加入通关路线后，应达到十二处全探索并获得校园全览成就。 */
    @Test
    void optionalPortalCanCompleteTheMap() {
        GameEngine game = new GameEngine();
        PuzzleTest.play(game, "go west;go north;back;back;" + PuzzleTest.KIT + ";repair;"
                + PuzzleTest.DATA + ";unlock 3142;go south;use console");
        Score score = game.state().player().journey().ending();
        assertEquals(12, score.explored());
        assertTrue(score.awards().contains("校园全览"));
        assertTrue(game.execute("stats").message().contains("100.0%"));
    }

    /** 用可控时钟隔开两段游玩时间，检查离线的两小时不计入总耗时。 */
    @Test
    void elapsedTimeCountsPlayAndExcludesOfflineTime() {
        AtomicLong clock = new AtomicLong();
        Player start = new Player(CampusMap.standard().start());
        GameEngine first = new GameEngine(start, CommandRegistry.standard(), next -> { },
                new ManualSlot.Temporary(), clock::get);
        clock.addAndGet(61_000);
        Player stored = first.execute("go east").player();
        assertEquals(61000, stored.journey().millis());
        clock.addAndGet(7_200_000);
        GameEngine second = new GameEngine(stored, CommandRegistry.standard(), next -> { },
                new ManualSlot.Temporary(), clock::get);
        clock.addAndGet(2_000);
        assertTrue(second.execute("stats").message().contains("1 分 03 秒"));
        assertEquals(63000, second.execute("back").player().journey().millis());
    }

    /** 读空槽或读档后自动保存失败，均保留原来的玩家状态。 */
    @Test
    void anEmptySlotAndFailedLoadAreHarmless() {
        Player start = new Player(CampusMap.standard().start());
        ManualSlot slot = new ManualSlot.Temporary();
        GameEngine game = new GameEngine(start, CommandRegistry.standard(),
                next -> { throw new IOException("write error"); }, slot, GameEngine::now);
        assertTrue(game.execute("load").message().contains("还没有"));
        assertTrue(game.execute("save").message().contains("仅本局有效"));
        assertTrue(game.execute("load").message().contains("Save failed"));
        assertSame(start, game.state().player());
    }

    /**
     * 按玩家隔离手动档，后续自动保存不改变检查点处的房间、背包和历史路线。
     *
     * @param dir 两名玩家共用的临时数据库目录
     * @throws Exception 创建或恢复玩家存档失败
     */
    @Test
    void manualCheckpointsArePrivateAndDoNotFollowAutosaves(@TempDir Path dir) throws Exception {
        PositionStore store = new PositionStore(dir.resolve("slots.db"));
        GameEngine lin = store.resume("Lin", CampusMap.standard());
        PuzzleTest.play(lin, "take lamp;go east;save;drop lamp;back;go south");
        GameEngine zhou = store.resume("Zhou", CampusMap.standard());
        assertTrue(zhou.execute("load").message().contains("还没有"));
        GameEngine later = store.resume("Lin", CampusMap.standard());
        assertEquals("lab", later.state().room().id());
        assertEquals("theater", later.execute("load").room().id());
        assertEquals("lamp", later.state().player().inventory().bag().get(0).name());
        assertFalse(later.execute("look").message().contains("lamp"));
        assertEquals("outside", later.execute("back").room().id());
        assertFalse(later.execute("look").message().contains("lamp"));
    }

    /**
     * 损坏的手动档不能覆盖当前玩家状态和数据库中的自动档。
     *
     * @param dir 存放测试数据库的临时目录
     * @throws Exception 构造损坏数据或读取自动档失败
     */
    @Test
    void corruptManualCheckpointDoesNotOverwriteAutosave(@TempDir Path dir) throws Exception {
        Path db = dir.resolve("slots.db");
        PositionStore store = new PositionStore(db);
        GameEngine game = store.resume("Lin", CampusMap.standard());
        PuzzleTest.play(game, "save;go south");
        try (var conn = DriverManager.getConnection("jdbc:sqlite:" + db);
                var sql = conn.createStatement()) {
            sql.executeUpdate("UPDATE manual_saves SET progress='{' WHERE player='Lin'");
        }
        Player before = game.state().player();
        assertTrue(game.execute("load").message().contains("Save failed"));
        assertSame(before, game.state().player());
        assertEquals("lab", store.load("Lin").orElseThrow());
    }

    /**
     * 无效的统计、存取档和终端操作均不改变初始状态或触发结算。
     *
     * @param line 参数错误或未满足前置条件的命令
     */
    @ParameterizedTest
    @ValueSource(strings = {"stats now", "save 0", "load bad", "use console"})
    void invalidRequestsCannotEndGameOrChangeState(String line) {
        GameEngine game = new GameEngine();
        Player start = game.state().player();
        assertSame(start, game.execute(line).player());
        assertNull(start.journey().ending());
    }
}
