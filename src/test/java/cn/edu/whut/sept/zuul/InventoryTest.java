package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 在真实地图和 SQLite 中检查物品守恒与存档升级。 */
class InventoryTest {
    @Test
    void seedReproducesOneCookieInAnOrdinaryRoom() {
        CampusMap map = CampusMap.standard();
        Set<String> visited = new HashSet<>();
        for (int seed = 0; seed < 100; seed++) {
            Inventory inventory = new GameEngine(map, new Random(seed)).state().player().inventory();
            assertEquals(inventory, Inventory.spawn(map, new Random(seed)));
            inventory.validate(map);
            assertEquals(1, inventory.floors().size());
            visited.addAll(inventory.floors().keySet());
        }
        assertEquals(Set.of("outside", "theater", "pub", "lab", "office"), visited);
    }

    @Test
    void cookieMustBeCarriedAndIsConsumedOnlyOnce() {
        CampusMap map = CampusMap.standard();
        GameEngine game = new GameEngine(map, new Random(0));
        assertTrue(game.execute("look").message().contains("cookie"));
        assertEquals(10000, game.execute("eat cookie").player().inventory().capacity());
        game.execute("take cookie");
        game.execute("drop cookie");
        assertEquals(10000, game.execute("eat cookie").player().inventory().capacity());
        game.execute("take cookie");
        Player enhanced = game.execute("eat cookie").player();
        assertEquals(15000, enhanced.inventory().capacity());
        assertTrue(enhanced.inventory().bag().isEmpty());
        assertSame(enhanced, game.execute("eat cookie").player());
        game.execute("take lamp");
        game.execute("go south");
        game.execute("take battery");
        game.execute("take wire");
        assertTrue(game.execute("items").message().contains("背包 10001 / 15000 g"));
    }

    @Test
    void sameItemNameHasNoSlotLimitAndTotalsRemainExact() {
        Room room = new Room("hall");
        for (int i = 0; i < 125; i++) {
            room.place(new Item("note", "纸条", 2));
        }
        GameEngine game = new GameEngine(room, CommandRegistry.standard());
        for (int i = 0; i < 125; i++) {
            game.execute("take note");
        }
        assertEquals(125, game.state().player().inventory().bag().size());
        assertTrue(game.execute("items").message().contains("房间合计 0 g"));
        game.execute("drop note");
        assertEquals(124, game.state().player().inventory().bag().size());
        assertTrue(game.execute("items").message().contains("背包 248 / 10000 g"));
        game.execute("drop all");
        assertTrue(game.execute("items").message().contains("房间合计 250 g"));
        assertTrue(game.execute("items").message().contains("背包 0 / 10000 g"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"take", "take ghost", "drop", "drop ghost", "eat", "eat map", "items lamp"})
    void rejectedCommandDoesNotChangeEitherList(String input) {
        GameEngine game = new GameEngine();
        Player player = game.execute("take lamp").player();
        CommandResult result = game.execute(input);
        assertSame(player, result.player());
        assertFalse(result.message().isBlank());
    }

    @Test
    void failedSaveDoesNotCreateOrLoseAnItem() {
        CampusMap map = CampusMap.standard();
        GameEngine game = new GameEngine(map.start(), CommandRegistry.standard(),
                player -> { throw new IOException("disk full"); });
        assertTrue(game.execute("take lamp").message().contains("Save failed"));
        assertTrue(game.execute("look").message().contains("lamp"));
        assertTrue(game.state().player().inventory().bag().isEmpty());
    }

    @Test
    void roomChangesBagAndHistorySurviveRestartAndStayPrivate(@TempDir Path dir) throws Exception {
        Path db = dir.resolve("inventory.db");
        PositionStore store = new PositionStore(db);
        CampusMap map = CampusMap.standard();
        GameEngine first = store.resume("Lin", map);
        Inventory initial = first.state().player().inventory();
        assertEquals(initial, store.resume("Lin", map).state().player().inventory());
        first.execute("take campus map");
        first.execute("take lamp");
        first.execute("go south");
        first.execute("drop campus map");
        GameEngine other = store.resume("Zhou", map);
        assertTrue(other.execute("look").message().contains("lamp"));
        assertTrue(other.state().player().inventory().bag().isEmpty());
        GameEngine restored = new PositionStore(db).resume("Lin", CampusMap.standard());
        assertEquals(first.state().player().inventory(), restored.state().player().inventory());
        assertTrue(restored.execute("look").message().contains("campus map"));
        assertTrue(restored.execute("items").message().contains("背包 600 / 10000 g"));
        assertEquals("outside", restored.execute("back").room().id());
        assertFalse(restored.execute("look").message().contains("campus map"));
        assertFalse(restored.execute("look").message().contains("lamp"));
    }

    @Test
    void cookieDoesNotRespawnAfterAReopen(@TempDir Path dir) throws Exception {
        Path db = dir.resolve("cookie.db");
        GameEngine game = new PositionStore(db).resume("Lin", CampusMap.standard());
        for (String step : List.of("look", "go east", "back", "go west", "back", "go south", "go east")) {
            game.execute(step);
            if (game.execute("look").message().contains("cookie")) {
                game.execute("take cookie");
                break;
            }
        }
        GameEngine holding = new PositionStore(db).resume("Lin", CampusMap.standard());
        assertEquals(List.of(Inventory.COOKIE), holding.state().player().inventory().bag());
        holding.execute("eat cookie");
        GameEngine reopened = new PositionStore(db).resume("Lin", CampusMap.standard());
        Inventory inventory = reopened.state().player().inventory();
        assertEquals(15000, inventory.capacity());
        assertTrue(inventory.bag().isEmpty());
        assertTrue(inventory.floors().values().stream().noneMatch(items -> items.contains(Inventory.COOKIE)));
        assertSame(inventory, reopened.execute("eat cookie").player().inventory());
    }

    @Test
    void upgradesHistoryOnlyAndRefusesInvalidSaves(@TempDir Path dir) throws Exception {
        Path db = dir.resolve("history.db");
        PositionStore store = new PositionStore(db);
        store.save("Lin", "lab");
        try (var conn = DriverManager.getConnection("jdbc:sqlite:" + db);
                var sql = conn.prepareStatement("UPDATE player_positions SET progress=? WHERE player='Lin'")) {
            sql.setString(1, "{\"history\":[\"outside\"]}");
            sql.executeUpdate();
            GameEngine upgraded = store.resume("Lin", CampusMap.standard());
            assertEquals("outside", upgraded.execute("back").room().id());
            for (String bad : List.of("{", "null", "{}", "{\"history\":[\"portal\"]}",
                    "{\"history\":[\"lost\"]}", "{\"history\":[],\"inventory\":{}}")) {
                sql.setString(1, bad);
                sql.executeUpdate();
                assertThrows(IllegalArgumentException.class, () -> store.resume("Lin", CampusMap.standard()));
            }
        }
    }

    @Test
    void refusesToOverwritePartialModernProgressAsLegacy(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("partial.db");
        PositionStore store = new PositionStore(file);
        CampusMap map = CampusMap.standard();
        PuzzleTest.play(store.resume("Lin", map), "go south;talk");
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + file);
                var sql = db.createStatement()) {
            sql.executeUpdate("UPDATE player_positions SET progress=json_remove(progress, '$.inventory')");
            String damaged;
            try (var rows = sql.executeQuery("SELECT progress FROM player_positions")) {
                assertTrue(rows.next());
                damaged = rows.getString(1);
                assertTrue(damaged.contains("INVESTIGATED"));
            }
            assertThrows(IllegalArgumentException.class, () -> store.resume("Lin", map));
            try (var rows = sql.executeQuery("SELECT progress FROM player_positions")) {
                assertTrue(rows.next());
                assertEquals(damaged, rows.getString(1));
            }
        }
    }

    @Test
    void rejectsImpossibleWeightsAndDuplicatedCookie() {
        Item heavy = new Item("crate", "箱子", Integer.MAX_VALUE);
        assertEquals(4294967294L, Inventory.weight(List.of(heavy, heavy)));
        assertThrows(IllegalArgumentException.class, () -> new Inventory(List.of(heavy), Map.of(), false));
        Inventory duplicate = new Inventory(List.of(Inventory.COOKIE),
                Map.of("lab", List.of(Inventory.COOKIE)), false);
        assertThrows(IllegalArgumentException.class, () -> duplicate.validate(CampusMap.standard()));
    }
}
