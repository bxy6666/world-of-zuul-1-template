package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 三个手动档与最近自动进度分开存取。 */
class NumberedSaveTest {
    @Test
    void powerAndFuseReturnTogetherWithoutLosingTheRoute(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("repair.db");
        var game = new PositionStore(file).resume("Lin", CampusMap.standard());
        PuzzleTest.play(game, PuzzleTest.KIT + ";save;repair;save 2;go west;save 3;go west");
        var next = new PositionStore(file).resume("Lin", CampusMap.standard());
        assertEquals("lab", next.state().room().id());
        Player before = next.execute("load 1").player();
        assertFalse(before.story().done().contains(Story.Flag.POWERED));
        assertTrue(before.inventory().bag().stream().anyMatch(item -> item.name().equals("fuse")));
        assertEquals("office", next.execute("back").room().id());
        Player after = next.execute("load 2").player();
        assertTrue(after.story().done().contains(Story.Flag.POWERED));
        assertFalse(after.inventory().bag().stream().anyMatch(item -> item.name().equals("fuse")));
        assertEquals(before.history(), after.history());
        assertEquals(before.journey().visited(), after.journey().visited());
        assertEquals("office", next.execute("load 3").room().id());
        assertEquals("office", new PositionStore(file).load("Lin").orElseThrow());
    }

    @Test
    void newGameResetsOnlyOneAutomaticSlot(@TempDir Path dir) throws Exception {
        var store = new PositionStore(dir.resolve("people.db"));
        var map = CampusMap.standard();
        PuzzleTest.play(store.resume("甲", map), "go east;save 2");
        PuzzleTest.play(store.resume("乙", map), "go south;save 2");
        var fresh = store.newGame("甲", map);
        assertEquals("outside", store.load("甲").orElseThrow());
        assertTrue(fresh.state().player().history().isEmpty());
        assertTrue(fresh.execute("load").message().contains("还没有"));
        assertEquals("theater", fresh.execute("load 2").room().id());
        assertEquals("lab", store.load("乙").orElseThrow());
        assertEquals("lab", store.resume("乙", map).execute("load 2").room().id());
        assertThrows(IllegalArgumentException.class, () -> store.newGame(" ", map));
    }

    @Test
    void overwriteAndReadAreScopedToOneTemporarySlot() {
        var game = new GameEngine();
        PuzzleTest.play(game, "save;go west;save 3;back;go east;save 1;load 3");
        assertEquals("pub", game.state().room().id());
        assertEquals("theater", game.execute("load").room().id());
        assertTrue(new GameEngine().execute("load 3").message().contains("还没有"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"save 4", "save 01", "load 0", "load -1", "save 1 3", "load 999999999999"})
    void badNumbersCannotReadOrOverwriteSlotOne(String input) {
        var game = new GameEngine();
        PuzzleTest.play(game, "save;go east");
        var before = game.state().player();
        assertTrue(game.execute(input).message().startsWith("Use:"));
        assertSame(before, game.state().player());
        assertEquals("outside", game.execute("load 1").room().id());
    }

    @Test
    void failureToUpdateAutoOnLoadOrNewGameKeepsBothSaves(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("full.db");
        var store = new PositionStore(file);
        var game = store.resume("Lin", CampusMap.standard());
        PuzzleTest.play(game, "go east;save 2;back;go south");
        var before = game.state().player();
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + file); var sql = db.createStatement()) {
            sql.executeUpdate("CREATE TRIGGER stop BEFORE UPDATE ON player_positions "
                    + "BEGIN SELECT RAISE(ABORT, 'full'); END");
            assertTrue(game.execute("load 2").message().contains("Save failed"));
            assertSame(before, game.state().player());
            assertThrows(SQLException.class, () -> store.newGame("Lin", CampusMap.standard()));
            assertEquals("lab", store.load("Lin").orElseThrow());
            sql.executeUpdate("DROP TRIGGER stop");
        }
        assertEquals("theater", game.execute("load 2").room().id());
    }
}
