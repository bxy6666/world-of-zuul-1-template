package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 通过真实命令检验门禁、解谜和分批搬运的物品守恒。 */
class PuzzleTest {
    /** 从正门调查停电、取得门禁卡，最后停在仓库门外。 */
    static final String CARD = "go south;talk;go east;take keycard;back;back;go west";
    /** 备齐维修材料和解谜线索后抵达配电室，保留尚未维修的状态。 */
    static final String KIT = CARD + ";unlock warehouse;go south;take fuse;back;go east;go east;"
            + "take notebook;use notebook;go north;talk;go west;take toolkit;back;go south;go west;"
            + "go south;go east;go east";
    /** 从配电室经图书馆前往数据中心的路线。 */
    static final String DATA = "go west;go west;go north;go east;go north;go east";

    /**
     * 依次执行准备命令，若游戏意外结束或存档失败，指出出错的那一步。
     *
     * @param game 沿用同一玩家状态的引擎
     * @param sequence 以分号分隔的命令序列
     */
    static void play(GameEngine game, String sequence) {
        for (String line : sequence.split(";")) {
            CommandResult result = game.execute(line);
            assertFalse(result.finished(), line);
            assertFalse(result.message().contains("Save failed"), line);
        }
    }

    /** 未拿到门禁卡时禁止进仓，也不能用找回命令凭空取得道具。 */
    @Test
    void lockBlocksTravelAndUnauthorisedRecovery() {
        GameEngine game = new GameEngine();
        game.execute("go west");
        Player before = game.state().player();
        for (String command : List.of("unlock warehouse", "use keycard", "go south", "recover fuse",
                "recover keycard", "recover toolkit", "recover notebook", "recover cookie")) {
            assertSame(before, game.execute(command).player(), command);
        }
        play(game, "back;go east;go north");
        assertEquals("library", game.execute("go east").room().id());
    }

    /**
     * 刷卡后即使丢弃门禁卡并重新载入，仓库仍可反复进入。
     *
     * @param dir 保存开锁状态的临时目录
     * @throws Exception 无法建立或恢复存档
     */
    @Test
    void cardCanBeDroppedOnceUnlockedAndDoorRemainsOpen(@TempDir Path dir) throws Exception {
        PositionStore store = new PositionStore(dir.resolve("puzzle.db"));
        GameEngine game = store.resume("Lin", CampusMap.standard());
        play(game, CARD + ";use keycard;drop keycard");
        GameEngine restored = store.resume("Lin", CampusMap.standard());
        assertEquals("warehouse", restored.execute("go south").room().id());
        assertTrue(restored.execute("look").message().contains("fuse"));
        restored.execute("back");
        assertEquals("warehouse", restored.execute("go south").room().id());
    }

    /** 找回操作只能移动已丢弃的原件，重复找回不得复制卡片或保险丝。 */
    @Test
    void recoveryTransfersOnlyTheDroppedCopyEvenAfterDropAll() {
        GameEngine game = new GameEngine();
        play(game, CARD + ";drop all;back");
        assertTrue(game.execute("recover keycard").message().contains("已找回"));
        Player placed = game.state().player();
        assertSame(placed, game.execute("recover keycard").player());
        play(game, "take keycard;go west");
        assertFalse(game.execute("look").message().contains("keycard"));
        assertTrue(game.execute("unlock warehouse").player().story().done().contains(Story.Flag.OPENED));
        play(game, "go south;take fuse;back;drop fuse;go east");
        assertTrue(game.execute("recover fuse").message().contains("已找回"));
        assertTrue(game.execute("look").message().contains("fuse"));
    }

    /**
     * 维修缺件时不能接通电源或消耗剩余材料。
     *
     * @param drop 在配电室丢弃一件或全部材料的命令
     */
    @ParameterizedTest
    @ValueSource(strings = {"drop toolkit", "drop fuse", "drop all"})
    void failureDoesNotConsumePartialMaterials(String drop) {
        GameEngine game = new GameEngine();
        play(game, KIT);
        Player player = game.execute(drop).player();
        assertSame(player, game.execute("repair").player());
        assertFalse(player.story().done().contains(Story.Flag.POWERED));
        assertFalse(player.inventory().in(player.room()).isEmpty());
    }

    /** 维修只消耗一次保险丝，密码错误时禁止进入控制室，重复授权不改变进度。 */
    @Test
    void powerPuzzleAndAuthorizationAreIdempotent() {
        GameEngine game = new GameEngine();
        play(game, KIT);
        assertEquals("power", game.state().room().id());
        Player powered = game.execute("use toolkit").player();
        assertTrue(powered.story().done().contains(Story.Flag.POWERED));
        assertFalse(powered.inventory().bag().stream().anyMatch(item -> item.name().equals("fuse")));
        assertSame(powered, game.execute("repair").player());
        assertSame(powered, game.execute("recover fuse").player());
        play(game, DATA);
        Player atData = game.state().player();
        assertEquals("data", atData.room().id());
        for (String wrong : List.of("unlock 0000", "unlock", "unlock 314", "unlock 31 42", "go south")) {
            assertSame(atData, game.execute(wrong).player());
        }
        Player authorized = game.execute("unlock 3142").player();
        assertTrue(authorized.story().done().contains(Story.Flag.AUTHORIZED));
        assertSame(authorized, game.execute("unlock 3142").player());
        assertEquals("control", game.execute("go south").room().id());
    }

    /** 未阅读笔记且未核对馆藏时，仅凭正确密码仍无法通过门禁。 */
    @Test
    void knowingDigitsDoesNotReplaceClues() {
        GameEngine game = new GameEngine();
        play(game, KIT.replace(";use notebook", "").replace(";go north;talk;", ";go north;")
                + ";repair;" + DATA);
        assertEquals("data", game.state().room().id());
        assertTrue(game.execute("unlock 3142").message().contains("线索"));
        assertEquals("data", game.execute("go south").room().id());
    }

    /** 维修写档失败时，保险丝与供电状态一起回退到维修前。 */
    @Test
    void saveFailurePreservesFuseAndPowerTogether() {
        GameEngine game = new GameEngine();
        play(game, KIT);
        Player before = game.state().player();
        GameEngine offline = new GameEngine(before, CommandRegistry.standard(),
                player -> { throw new IOException("write failed"); });
        assertTrue(offline.execute("repair").message().contains("Save failed"));
        assertSame(before, offline.state().player());
        assertFalse(before.story().done().contains(Story.Flag.POWERED));
    }

    /** 即使历史记录指向仓库，回退也要检查门禁，异地操作设备不能推进任务。 */
    @Test
    void archiveHistoryCannotBypassAClosedDoor() {
        CampusMap map = CampusMap.standard();
        Player player = new Player("Lin", map.room("pub"), List.of(map.room("warehouse")));
        GameEngine game = new GameEngine(player, CommandRegistry.standard(), next -> { });
        assertSame(player, game.execute("back").player());
        for (String command : Set.of("repair", "use notebook", "use toolkit", "unlock 3142", "use",
                "repair now", "use console")) {
            assertSame(player, game.execute(command).player());
        }
    }
}
