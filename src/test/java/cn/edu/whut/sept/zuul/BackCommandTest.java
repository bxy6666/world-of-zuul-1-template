package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 在同一张地图上比较单步、多步和失败的返回。 */
class BackCommandTest {
    private final CampusMap map = CampusMap.standard();

    @Test
    void returningTwoStepsMatchesTwoSingleMovesWithOneSave() {
        GameEngine game = new GameEngine(map, new Random(17));
        PuzzleTest.play(game, "go south;talk;go east;take keycard");
        Player office = game.state().player();
        List<Player> saves = new ArrayList<>();
        GameEngine batch = new GameEngine(office, CommandRegistry.standard(), saves::add,
                new ManualSlot.Temporary(), () -> 0L);
        game.execute("back");
        Player expected = game.execute("back").player();
        Player actual = batch.execute("back 2").player();
        assertEquals(List.of(actual), saves);
        assertSame(map.start(), actual.room());
        assertEquals(expected.history(), actual.history());
        assertEquals(expected.journey().visited(), actual.journey().visited());
        assertEquals(expected.journey().steps(), actual.journey().steps());
        assertEquals(4L, actual.journey().steps());
        assertSame(office.inventory(), actual.inventory());
        assertEquals("keycard", actual.inventory().bag().get(0).name());
        assertSame(office.story(), actual.story());
    }

    @ParameterizedTest
    @ValueSource(strings = {"back 0", "back -1", "back +1", "back 1.5", "back 1 2",
            "back list 1", "back 3", "back 2147483648", "back 1234567890123456789012345"})
    void invalidOrExcessiveStepsNeverWrite(String input) {
        Player current = new Player("Lin", map.room("office"), List.of(map.start(), map.room("lab")));
        List<Player> saves = new ArrayList<>();
        GameEngine game = new GameEngine(current, CommandRegistry.standard(), saves::add);
        assertSame(current, game.execute(input).player());
        assertTrue(saves.isEmpty());
    }

    @Test
    void cannotSkipALockedIntermediateStopEvenWhenTheDestinationIsOpen() {
        Player current = new Player("Lin", map.room("office"),
                List.of(map.start(), map.room("warehouse"), map.room("lab")));
        List<Player> saves = new ArrayList<>();
        GameEngine game = new GameEngine(current, CommandRegistry.standard(), saves::add);
        assertTrue(game.execute("back 3").message().contains("仓库已锁"));
        assertSame(current, game.state().player());
        assertTrue(saves.isEmpty());
        assertSame(map.room("lab"), game.execute("back 1").room());
    }

    @Test
    void previewNumbersRepeatedDestinationsWithoutChangingHistory() {
        GameEngine game = new GameEngine(map, new Random(17));
        PuzzleTest.play(game, "go east;go west;go south");
        Player current = game.state().player();
        assertEquals("返回路线 · 由近到远\nback 1 · 校园正门\nback 2 · 阶梯教室\nback 3 · 校园正门",
                game.execute("back list").message());
        assertSame(current, game.state().player());
        assertEquals(List.of(map.start()), game.execute("back 2").player().history());
        game.execute("back 1");
        assertTrue(game.execute("back list").message().contains("没有可返回"));
    }

    @Test
    void portalIsVisitedButNeverBecomesAStop() {
        GameEngine game = new GameEngine(map, new Random(17));
        PuzzleTest.play(game, "go west;go north");
        assertEquals("返回路线 · 由近到远\nback 1 · 校园酒吧\nback 2 · 校园正门",
                game.execute("back list").message());
        Player destination = game.execute("back 2").player();
        assertSame(map.start(), destination.room());
        assertTrue(destination.journey().visited().contains("portal"));
        assertEquals(4, destination.journey().steps());
    }

    @Test
    void writeFailureRestoresPositionAndEntireRoute() {
        Player current = new Player("Lin", map.room("office"), List.of(map.start(), map.room("lab")));
        GameEngine game = new GameEngine(current, CommandRegistry.standard(),
                next -> { throw new IOException("write failed"); });
        assertTrue(game.execute("back 2").message().contains("Save failed"));
        assertSame(current, game.state().player());
    }
}
