package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.DriverManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 文字版列表复用桌面摘要，查询不得推进剧情、覆盖档位或切换存档。 */
class SaveListTest {
    /** 无数据库时仅列出本局手动档，查询既不触发覆盖确认，也不切换当前进度。 */
    @Test
    void temporarySlotsHaveNoAutomaticProgress() {
        GameEngine game = new GameEngine();
        game.execute("save 2");
        game.execute("go south");
        GameState before = game.state();
        String text = game.execute("save　list").message();
        assertTrue(text.contains("仅本局有效"));
        assertFalse(text.contains("自动档"));
        assertTrue(text.contains("手动档 1 · 空"));
        assertTrue(text.contains("手动档 2 · 校园正门"));
        assertTrue(text.contains("手动档 3 · 空"));
        assertSame(before, game.state());
        assertEquals(0, CampusWindow.saveTarget("save　list"));
        assertTrue(game.execute("help save").message().contains("save list"));
    }

    /**
     * 重启后仅列出当前玩家的档位。损坏档保留原文和时间戳，数据库故障另行提示。
     *
     * @param folder 临时目录，库文件名包含中文和空格
     * @throws Exception 准备损坏档或检查数据库内容失败
     */
    @Test
    void restartListsOwnProgressAndLeavesBadRecordsUntouched(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("续玩 存档.db");
        PositionStore store = new PositionStore(file);
        CampusMap map = CampusMap.standard();
        GameEngine initial = store.resume("甲", map);
        PuzzleTest.play(initial, "font 18;save 1;go south;save 2;go east");
        store.resume("乙", map).execute("save 3");
        GameEngine game = store.resume("甲", map);
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + file.toUri().toASCIIString());
                var sql = db.createStatement()) {
            sql.executeUpdate("UPDATE manual_saves SET progress = '{', saved_at = 17 WHERE slot = 2");
            sql.executeUpdate("UPDATE player_positions SET saved_at = 13 WHERE player = '甲'");
            SaveView before = game.saves();
            String text = game.execute("save list").message();
            assertTrue(text.contains("字号 18"));
            assertTrue(text.contains("自动档 · 管理办公室"));
            assertTrue(text.contains("手动档 1 · 校园正门"));
            assertTrue(text.contains("手动档 2 · 无法读取"));
            assertTrue(text.contains("手动档 3 · 空"));
            assertEquals(before, game.saves());
            try (var row = sql.executeQuery("SELECT saved_at, progress FROM manual_saves WHERE slot = 2")) {
                assertTrue(row.next());
                assertEquals(17, row.getLong(1));
                assertEquals("{", row.getString(2));
            }
            try (var row = sql.executeQuery("SELECT saved_at FROM player_positions WHERE player = '甲'")) {
                assertTrue(row.next());
                assertEquals(13, row.getLong(1));
            }
            sql.executeUpdate("DROP TABLE player_settings");
            String failed = game.execute("save list").message();
            assertTrue(failed.contains("暂时无法读取"));
            assertFalse(failed.contains("手动档 1 · 空"));
        }
    }

    /**
     * 列表参数无效时提示用法，原有档位摘要保持不变。
     *
     * @param input 参数多余、大小写错误或不支持列表的命令
     */
    @ParameterizedTest
    @ValueSource(strings = {"save list 1", "load list", "save LIST", "save -1"})
    void invalidListSyntaxDoesNotAccessSlots(String input) {
        GameEngine game = new GameEngine();
        SaveView before = game.saves();
        assertTrue(game.execute(input).message().startsWith("Use:"));
        assertEquals(before, game.saves());
    }
}
