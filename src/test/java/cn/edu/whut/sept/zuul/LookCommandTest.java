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
        assertEquals("Use: look", game.execute("look lamp").message());
    }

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

    @ParameterizedTest
    @ValueSource(strings = {"-1", "0", "3.5", "2147483648", "null", "true", "\"1\"" })
    void rejectsInvalidGramValues(String weight) {
        String json = """
                {"start":"r","rooms":[{"id":"r","title":"R","description":"room","exits":{},
                "items":[{"name":"lamp","description":"light","grams":%s}]}]}
                """.formatted(weight);
        assertThrows(IllegalArgumentException.class, () -> CampusMap.parse(new StringReader(json)));
    }

    @Test
    void namesAreUsableByMultiwordCommands() {
        assertEquals("campus map", new Item(" campus   map ", "纸质地图", 100).name());
        assertThrows(IllegalArgumentException.class, () -> new Item("all", "保留字", 1));
        assertThrows(IllegalArgumentException.class, () -> new Item("map", " ", 1));
        assertThrows(IllegalArgumentException.class, () -> new Item(" ", "说明", 1));
    }
}
