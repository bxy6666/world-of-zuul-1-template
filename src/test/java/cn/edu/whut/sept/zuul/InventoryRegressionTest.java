package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 用标准地图的实物检查背包、房间清单与移动之间的一致性。 */
class InventoryRegressionTest {
    /** 恰好 10 kg 可以拾取，超出 1 g 时物品仍在原处，腾出空间后可以重试。 */
    @Test
    void exactLimitSucceedsAndOneExtraGramDoesNotLoseTheItem() {
        GameEngine game = new GameEngine();
        game.execute("take lamp");
        assertFalse(look(game).contains("lamp (600 g)"));
        game.execute("go south");
        game.execute("take battery");
        String full = game.execute("items").message();
        assertFalse(look(game).contains("battery (9400 g)"));
        assertTrue(look(game).contains("wire (1 g)"));
        assertFalse(game.execute("take wire").message().isBlank());
        assertEquals(full, game.execute("items").message());
        assertTrue(look(game).contains("wire (1 g)"));
        game.execute("drop lamp");
        game.execute("take wire");
        assertFalse(look(game).contains("wire (1 g)"));
        game.execute("drop all");
        String room = look(game);
        assertTrue(room.contains("lamp (600 g)"));
        assertTrue(room.contains("battery (9400 g)"));
        assertTrue(room.contains("wire (1 g)"));
    }

    /** 多词名称经空白规范化后可正确携带、跨房移动和放回，重复操作不会复制物品。 */
    @Test
    void multiwordItemMovesAcrossRoomsExactlyOnce() {
        GameEngine game = new GameEngine();
        String map = "campus map (100 g)";
        assertTrue(look(game).contains(map));
        game.execute("take  campus\tmap");
        assertFalse(look(game).contains(map));
        game.execute("take campus map");
        game.execute("go east");
        assertFalse(look(game).contains(map));
        assertTrue(game.execute("items").message().contains("campus map"));
        game.execute("drop campus map");
        game.execute("drop campus map");
        game.execute("drop all");
        String theater = look(game);
        assertTrue(theater.contains(map));
        assertEquals(theater.indexOf(map), theater.lastIndexOf(map));
        game.execute("back");
        assertFalse(look(game).contains(map));
    }

    /**
     * 查看当前房间明细。
     *
     * @param game 被测游戏
     * @return 房间标题、物件及出口
     */
    private static String look(GameEngine game) {
        return game.execute("look").message();
    }
}
