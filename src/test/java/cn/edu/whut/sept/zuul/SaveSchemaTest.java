package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** 用旧表结构构造实际的迁移和回滚场景。 */
class SaveSchemaTest {
    /**
     * 旧版单槽存档迁入一号档，保留背包和任务，重开数据库不会重复迁移。
     *
     * @param dir 旧版存档所在的临时目录
     * @throws Exception 建立旧表或核对迁移结果失败
     */
    @Test
    void legacySaveIsRecoveredInFirstSlotAndReopeningIsIdempotent(@TempDir Path dir) throws Exception {
        Path path = dir.resolve("legacy.db");
        var game = new PositionStore(path).resume("Lin", CampusMap.standard());
        PuzzleTest.play(game, "go south;talk;go east;take keycard");
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + path); var sql = db.createStatement()) {
            sql.executeUpdate("DROP TABLE manual_saves");
            sql.executeUpdate("CREATE TABLE manual_saves(player TEXT PRIMARY KEY, room_id TEXT, progress TEXT)");
            sql.executeUpdate("INSERT INTO manual_saves SELECT player, room_id, progress FROM player_positions");
        }
        game.execute("back");
        var migrated = new PositionStore(path).resume("Lin", CampusMap.standard());
        assertEquals("lab", migrated.state().room().id());
        assertEquals("早期存档", migrated.saves().slots().get(0).time());
        Player saved = migrated.execute("load").player();
        assertEquals("office", saved.room().id());
        assertEquals("keycard", saved.inventory().bag().get(0).name());
        assertTrue(saved.story().done().contains(Story.Flag.INVESTIGATED));
        migrated.execute("back");
        assertEquals("office", new PositionStore(path).resume("Lin", CampusMap.standard()).execute("load").room().id());
    }

    /**
     * 旧记录的进度为空时迁移失败，原表结构与玩家位置都要保留。
     *
     * @param dir 保存不完整旧记录的临时目录
     * @throws Exception 构造旧表或检查回滚结果失败
     */
    @Test
    void failedCopyRollsBackTableChangesAndKeepsLegacyRow(@TempDir Path dir) throws Exception {
        Path path = dir.resolve("broken.db");
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + path); var sql = db.createStatement()) {
            sql.executeUpdate("CREATE TABLE manual_saves(player TEXT PRIMARY KEY, room_id TEXT, progress TEXT)");
            sql.executeUpdate("INSERT INTO manual_saves VALUES ('Lin','lab',NULL)");
            assertThrows(SQLException.class, () -> new PositionStore(path));
            try (var row = sql.executeQuery("SELECT room_id FROM manual_saves WHERE player='Lin'")) {
                assertTrue(row.next());
                assertEquals("lab", row.getString(1));
            }
            assertThrows(SQLException.class, () -> sql.executeQuery("SELECT slot FROM manual_saves"));
        }
    }
}
