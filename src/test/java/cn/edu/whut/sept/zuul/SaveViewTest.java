package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 对照存档面板显示的信息和实际恢复的世界。 */
class SaveViewTest {
    /**
     * 核对各档的地点、任务与自动档时间格式，覆盖存档后先前取得的摘要不能被改写。
     *
     * @param dir 多槽存档的临时目录
     * @throws Exception 初始化或重开数据库失败
     */
    @Test
    void eachSummaryReflectsItsOwnTaskAndTimestamp(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("menu.db");
        GameEngine engine = new PositionStore(file).resume("Lin", CampusMap.standard());
        PuzzleTest.play(engine, "save;go south;talk;save 3;go east");
        SaveView view = new PositionStore(file).resume("Lin", CampusMap.standard()).saves();
        assertEquals("", view.error());
        assertEquals(List.of(1, 2, 3), view.slots().stream().map(SaveView.Slot::number).toList());
        assertEquals("管理办公室", view.auto().room());
        assertTrue(view.auto().time().matches("[0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}"));
        assertTrue(view.slots().get(0).task().contains("值班员"));
        assertFalse(view.slots().get(1).occupied());
        assertTrue(view.slots().get(2).task().contains("门禁卡"));
        assertEquals("计算机实验室", view.slots().get(2).room());
        assertThrows(UnsupportedOperationException.class, () -> view.slots().clear());
        engine.execute("save 1");
        assertEquals("校园正门", view.slots().get(0).room());
        assertEquals("管理办公室", engine.saves().slots().get(0).room());
    }

    /**
     * 字号跟随玩家，读档和重新开局都保留最新字号，其他玩家仍使用默认值。
     *
     * @param dir 两位玩家共用的临时数据库目录
     * @throws Exception 切换玩家或重置游戏失败
     */
    @Test
    void personalPreferenceSurvivesReloadAndNewGameWithoutLeaking(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("fonts.db");
        CampusMap map = CampusMap.standard();
        GameEngine a = new PositionStore(file).resume("小林", map);
        assertEquals(14, a.saves().fontSize());
        PuzzleTest.play(a, "font 16;save 2;go west;font 18;load 2");
        assertEquals(18, a.saves().fontSize());
        var store = new PositionStore(file);
        assertEquals(18, store.resume("小林", map).saves().fontSize());
        assertEquals(18, store.newGame("小林", map).saves().fontSize());
        assertEquals(14, store.resume("小周", map).saves().fontSize());
        assertTrue(store.resume("小周", map).saves().slots().stream().noneMatch(SaveView.Slot::occupied));
    }

    /**
     * 无效字号命令不得修改当前设置或已有存档。
     *
     * @param bad 字号缺失、取值越界或格式错误的命令
     */
    @ParameterizedTest
    @ValueSource(strings = {"font", "font 17", "font 100", "font 014", "font 14 16", "font abc"})
    void preferencesAreValidatedBeforeAnyChanges(String bad) {
        var engine = new GameEngine();
        PuzzleTest.play(engine, "font 16;save 3");
        SaveView before = engine.saves();
        assertEquals(16, before.fontSize());
        assertTrue(before.slots().get(2).occupied());
        assertTrue(engine.execute(bad).message().startsWith("Use:"));
        assertEquals(before, engine.saves());
        assertEquals(14, new GameEngine().saves().fontSize());
    }

    /**
     * 房间失效的存档仍占用原槽位，其他槽位和字号设置仍可用。
     *
     * @param dir 保存失效房间引用的临时目录
     * @throws Exception 构造异常档位或打开数据库失败
     */
    @Test
    void unreadableSaveStaysOccupiedAndOtherSlotsRemainReadable(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("damaged.db");
        GameEngine engine = new PositionStore(file).resume("Lin", CampusMap.standard());
        PuzzleTest.play(engine, "go south;save 2;back;save 3");
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + file); var sql = db.createStatement()) {
            sql.executeUpdate("UPDATE manual_saves SET room_id='retired' WHERE slot=3");
        }
        SaveView view = engine.saves();
        assertFalse(view.error().isEmpty());
        assertTrue(view.available(), "单个手动档损坏时仍可设置字号");
        assertTrue(view.usable(1), "仍能向空槽写入");
        assertTrue(view.usable(2), "仍能载入正常槽位");
        assertFalse(view.usable(3), "问题档不可当成空档覆盖");
        assertTrue(view.slots().get(2).occupied());
        assertEquals("无法读取", view.slots().get(2).room());
        assertEquals("计算机实验室", view.slots().get(1).room());
        assertEquals("lab", engine.execute("load 2").room().id());
    }

    /**
     * 更新失败时保留原字号，设置表丢失时停用存档操作并保留玩家进度。
     *
     * @param dir 存放故障模拟库的临时目录
     * @throws Exception 无法设置触发器或移除设置表
     */
    @Test
    void failedPreferenceWritesPreserveOldSizeAndMissingTableIsReported(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("readonly.db");
        GameEngine engine = new PositionStore(file).resume("Lin", CampusMap.standard());
        var initial = engine.state().player();
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + file); var sql = db.createStatement()) {
            engine.execute("font 18");
            sql.executeUpdate("CREATE TRIGGER stop BEFORE UPDATE ON player_settings "
                    + "BEGIN SELECT RAISE(ABORT, 'full'); END");
            assertTrue(engine.execute("font 14").message().contains("Save failed"));
            assertEquals(18, engine.saves().fontSize());
            sql.executeUpdate("DROP TABLE player_settings");
            assertFalse(engine.saves().error().isEmpty());
            assertFalse(engine.saves().available());
            assertFalse(engine.saves().usable(1));
            assertSame(initial, engine.state().player());
        }
    }
}
