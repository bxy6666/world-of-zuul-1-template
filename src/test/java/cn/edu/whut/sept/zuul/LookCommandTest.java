package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 通过真实引擎及独立地图核实物件可见性。 */
class LookCommandTest {
    /** 查看房间时同时显示出口和物品明细，单件预览给出拾取后的预计负重。 */
    @Test
    void displaysEveryItemWithWeightDescriptionAndExits() {
        GameEngine game = new GameEngine();
        GameState before = game.state();
        String text = game.execute("look").message();
        assertTrue(text.contains("校园正门"));
        assertTrue(text.contains("Exits: east south west"));
        assertTrue(text.contains("lamp (600 g) · 巡夜手电"));
        assertTrue(text.contains("campus map (100 g) · 校园导览图"));
        assertEquals(before, game.state());
        assertTrue(game.execute("look lamp").message().contains("拾取后 600 / 10000 g"));
    }

    /** 物品详情随拾取和丢弃更新所在位置，查询不存在的物品不改变玩家状态。 */
    @Test
    void detailFollowsTheItemAndPreservesUnknownQueries() {
        GameEngine game = new GameEngine();
        assertTrue(game.execute("look CAMPUS  map").message().startsWith("地面"));
        game.execute("take campus map");
        assertTrue(game.execute("look campus map").message().startsWith("背包"));
        Player before = game.state().player();
        assertTrue(game.execute("look fuse").message().contains("没有"));
        assertEquals(before, game.state().player());
        game.execute("drop campus map");
        assertTrue(game.execute("look campus map").message().startsWith("地面"));
    }

    /** 预览精确到克的超重值，只有留在其他地点的任务物品才进入找回清单。 */
    @Test
    void showsExactOverageAndOnlyMisplacedQuestItems() {
        GameEngine game = new GameEngine();
        game.execute("take lamp");
        game.execute("go south");
        game.execute("take battery");
        assertTrue(game.execute("look wire").message().contains("超出 1 g"));
        game.execute("drop battery");
        game.execute("go east");
        game.execute("take keycard");
        game.execute("back");
        game.execute("drop keycard");
        assertTrue(InventoryView.of(game.state().player()).misplaced().isEmpty());
        game.execute("back");
        assertEquals("keycard", InventoryView.of(game.state().player()).misplaced().get(0).name());
        game.execute("recover keycard");
        assertTrue(InventoryView.of(game.state().player()).misplaced().isEmpty());
    }

    /** 从空房间扩展到 120 件物品，核实最后一件可见且外部无法修改清单。 */
    @Test
    void emptyRoomAndManyItemsHaveNoFixedSlotLimit() {
        Room hall = new Room("in a hall");
        assertTrue(new GameEngine(hall, CommandRegistry.standard()).execute("look").message().contains("没有物品"));
        for (int i = 0; i < 120; i++) {
            hall.place(new Item("book " + i, "教材", 100));
        }
        assertEquals(120, hall.items().size());
        assertThrows(UnsupportedOperationException.class, () -> hall.items().clear());
        assertTrue(new GameEngine(hall, CommandRegistry.standard()).execute("look").message().contains("book 119"));
    }

    /**
     * 地图加载时只允许正整数克数，并拒绝超出整数范围的值。
     *
     * @param weight 直接嵌入地图 JSON 的非法重量值
     */
    @ParameterizedTest
    @ValueSource(strings = {"-1", "0", "3.5", "2147483648", "null", "true", "\"1\"" })
    void rejectsInvalidGramValues(String weight) {
        String json = """
                {"start":"r","rooms":[{"id":"r","title":"R","description":"room","exits":{},
                "items":[{"name":"lamp","description":"light","grams":%s}]}]}
                """.formatted(weight);
        assertThrows(IllegalArgumentException.class, () -> CampusMap.parse(new StringReader(json)));
    }

    /** 物品名合并多余空格，保留字、空白名称与空白描述均不可用。 */
    @Test
    void namesAreUsableByMultiwordCommands() {
        assertEquals("campus map", new Item(" campus   map ", "纸质地图", 100).name());
        assertThrows(IllegalArgumentException.class, () -> new Item("all", "保留字", 1));
        assertThrows(IllegalArgumentException.class, () -> new Item("map", " ", 1));
        assertThrows(IllegalArgumentException.class, () -> new Item(" ", "说明", 1));
    }
}
