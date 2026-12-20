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
    /** 相同种子产生相同的饼干位置，遍历多组种子时落点覆盖原有五间普通房间。 */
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

    /** 只有背包中的饼干能被消耗，扩容一次后可携带超过原上限的物品。 */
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

    /** 连续拾取 125 件同名物品，再核对单件与全部丢弃后的两侧总重量。 */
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

    /**
     * 命令被拒绝时给出提示，地面与背包的物品清单保持不变。
     *
     * @param input 缺少目标、目标不存在或参数多余的物品命令
     */
    @ParameterizedTest
    @ValueSource(strings = {"take", "take ghost", "drop", "drop ghost", "eat", "eat map", "items lamp"})
    void rejectedCommandDoesNotChangeEitherList(String input) {
        GameEngine game = new GameEngine();
        Player player = game.execute("take lamp").player();
        CommandResult result = game.execute(input);
        assertSame(player, result.player());
        assertFalse(result.message().isBlank());
    }

    /** 拾取后的存档写入失败时，手电仍留在地面，背包不产生副本。 */
    @Test
    void failedSaveDoesNotCreateOrLoseAnItem() {
        CampusMap map = CampusMap.standard();
        GameEngine game = new GameEngine(map.start(), CommandRegistry.standard(),
                player -> { throw new IOException("disk full"); });
        assertTrue(game.execute("take lamp").message().contains("Save failed"));
        assertTrue(game.execute("look").message().contains("lamp"));
        assertTrue(game.state().player().inventory().bag().isEmpty());
    }

    /**
     * 跨房间转移物品后，重启应恢复地面、背包和返回路线，其他玩家互不影响。
     *
     * @param dir 两名玩家共用的临时数据库目录
     * @throws Exception 创建或恢复玩家进度失败
     */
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

    /**
     * 分别在拾取和食用后重启，验证饼干不会重生，扩容效果得以保留。
     *
     * @param dir 多次启动共用的临时数据库目录
     * @throws Exception 保存或恢复背包失败
     */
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

    /**
     * 仅含合法历史的旧档可升级，格式错误或历史中包含无效房间的存档应被拒绝。
     *
     * @param dir 存放旧版和异常存档的临时目录
     * @throws Exception 写入待测数据或恢复旧档失败
     */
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

    /**
     * 已有剧情却缺失背包的进度不能当成旧档升级，恢复失败后原文保持不变。
     *
     * @param dir 存放残缺新版存档的临时目录
     * @throws Exception 创建或核对数据库记录失败
     */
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

    /** 总重量使用长整数累计，拒绝超重背包及同时出现在地面和背包的饼干。 */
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
