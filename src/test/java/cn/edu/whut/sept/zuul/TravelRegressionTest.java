package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.file.Path;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** 只通过玩家可见的移动结果核对历史记录，避免绑定栈的具体实现。 */
class TravelRegressionTest {
    /** 失败移动、查看和非法回退不能向历史中插入无效步骤。 */
    @Test
    void onlyCompletedMovesBecomeReturnSteps() {
        GameEngine game = new GameEngine();
        Room entrance = game.state().room();
        assertSame(entrance, game.execute("back").room());
        Room lab = game.execute("go south").room();
        assertEquals("lab", lab.id());
        assertSame(lab, game.execute("go invalid").room());
        assertSame(lab, game.execute("look").room());
        assertSame(lab, game.execute("back extra").room());
        assertEquals("office", game.execute("go east").room().id());
        assertSame(lab, game.execute("back").room());
        assertSame(entrance, game.execute("back").room());
        CommandResult exhausted = game.execute("back");
        assertSame(entrance, exhausted.room());
        assertFalse(exhausted.finished());
        assertFalse(exhausted.message().isBlank());
    }

    /** 走回已访问的房间也算一次移动，改走新路线后不能恢复已弹出的步骤。 */
    @Test
    void revisitingTheEntranceDoesNotEraseTheRoute() {
        GameEngine game = new GameEngine();
        assertEquals("theater", game.execute("go east").room().id());
        assertEquals("outside", game.execute("go west").room().id());
        assertEquals("lab", game.execute("go south").room().id());
        assertEquals("outside", game.execute("back").room().id());
        assertEquals("pub", game.execute("go west").room().id());
        assertEquals("outside", game.execute("back").room().id());
        assertEquals("theater", game.execute("back").room().id());
        assertEquals("outside", game.execute("back").room().id());
    }

    /**
     * 两人分别行走，重建地图与连接后按玩家恢复，已回退的最后一步不能再次出现。
     *
     * @param directory 临时数据库目录
     * @throws SQLException 无法访问存档
     */
    @Test
    void restartingAfterABackStepPersistsTheRemainingRoute(@TempDir Path directory) throws SQLException {
        Path file = directory.resolve("旅行记录.db");
        PositionStore store = new PositionStore(file);
        CampusMap campus = CampusMap.standard();
        GameEngine lin = store.resume("小林", campus);
        GameEngine li = store.resume("小李", campus);
        assertEquals("lab", lin.execute("go south").room().id());
        assertEquals("theater", li.execute("go east").room().id());
        assertEquals("office", lin.execute("go east").room().id());

        CampusMap reopened = CampusMap.standard();
        GameEngine restored = new PositionStore(file).resume("小林", reopened);
        assertSame(reopened.room("office"), restored.state().room());
        assertSame(reopened.room("lab"), restored.execute("back").room());
        assertSame(reopened.start(), new PositionStore(file).resume("小李", reopened).execute("back").room());

        GameEngine afterBack = new PositionStore(file).resume("小林", CampusMap.standard());
        assertEquals("lab", afterBack.state().room().id());
        assertEquals("outside", afterBack.execute("back").room().id());
        assertEquals("outside", afterBack.execute("back").room().id());
    }
}
