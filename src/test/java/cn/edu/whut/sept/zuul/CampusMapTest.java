package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 对照原版校园地图校验加载结果，并用小地图隔离错误配置。 */
class CampusMapTest {
    /** 由 JUnit 为每个测试用例创建独立实例。 */
    CampusMapTest() {
    }

    /** 单向通往终点的最小双房间地图，终点允许没有出口。 */
    private static final String TWO_ROOMS = """
            {
              "start":"a",
              "rooms":[
                {"id":"a","title":"甲","description":"first","exits":{"east":"b"}},
                {"id":"b","title":"乙","description":"last","exits":{}}
              ]
            }
            """;

    /** 比较五个原始场景及新增传送入口，确认资源与运行时对象一致。 */
    @Test
    void standardMapPreservesOriginalCampus() {
        CampusMap map = CampusMap.standard();
        assertSame(map.room("outside"), map.start());
        assertEquals(List.of("outside", "theater", "pub", "lab", "office", "portal"),
                map.rooms().stream().limit(6).map(Room::id).toList());
        assertEquals(List.of("校园正门", "阶梯教室", "校园酒吧", "计算机实验室", "管理办公室", "异常传送室"),
                map.rooms().stream().limit(6).map(Room::title).toList());
        assertEquals(List.of("outside the main entrance of the university", "in a lecture theater",
                        "in the campus pub", "in a computing lab", "in the computing admin office",
                        "in the anomaly chamber"),
                map.rooms().stream().limit(6).map(Room::getShortDescription).toList());
        assertSame(map.room("portal"), map.room("pub").getExit("north"));
        assertEquals(12, map.rooms().size());
        assertEquals(21, map.rooms().stream().mapToInt(room -> room.directions().size()).sum());
        assertSame(map.room("theater"), map.start().getExit("east"));
        assertSame(map.room("lab"), map.start().getExit("south"));
        assertSame(map.room("pub"), map.start().getExit("west"));
        assertSame(map.start(), map.room("theater").getExit("west"));
        assertSame(map.start(), map.room("pub").getExit("east"));
        assertSame(map.start(), map.room("lab").getExit("north"));
        assertSame(map.room("office"), map.room("lab").getExit("east"));
        assertSame(map.room("lab"), map.room("office").getExit("west"));
    }

    /** 确认独立游戏不共用房间，调用方也不能从集合中移除场景。 */
    @Test
    void eachLoadCreatesAnIndependentMapWithReadOnlyMembership() {
        CampusMap map = CampusMap.standard();
        assertThrows(UnsupportedOperationException.class, () -> map.start().directions().clear());
        assertThrows(IllegalStateException.class, () -> map.start().setExit("north", map.start()));
        assertNotSame(map.start(), CampusMap.standard().start());
        assertThrows(UnsupportedOperationException.class, () -> map.rooms().clear());
        assertThrows(IllegalArgumentException.class, () -> map.room("missing"));
        assertThrows(IllegalArgumentException.class, () -> map.room(null));
    }

    /** 允许前向引用和有向单行通道，加载时不生成虚构的反向出口。 */
    @Test
    void resolvesForwardReferencesWithoutAddingReverseExits() {
        CampusMap map = CampusMap.parse(new StringReader(TWO_ROOMS));
        assertSame(map.room("b"), map.start().getExit("east"));
        assertNull(map.room("b").getExit("west"));
    }

    /** 验证重复 ID、起点、方向、出口目标和有向可达性分别提供定位信息。 */
    @Test
    void rejectsInvalidGraphWithUsefulDiagnostics() {
        reject(TWO_ROOMS.replace("\"id\":\"b\"", "\"id\":\"a\""), "重复");
        reject(TWO_ROOMS.replace("\"start\":\"a\"", "\"start\":\"lost\""), "lost");
        reject(TWO_ROOMS.replace("east", "up"), "up");
        reject(TWO_ROOMS.replace("\"east\":\"b\"", "\"east\":\"ghost\""), "ghost");
        reject(TWO_ROOMS.replace("\"start\":\"a\"", "\"start\":\"b\""), "无法到达房间 a");
    }

    /** 校验必填字段、容器类型以及数字不能冒充字符串的约束。 */
    @Test
    void rejectsMissingOrMistypedFields() {
        reject(TWO_ROOMS.replace("\"start\":\"a\",", ""), "start");
        reject(TWO_ROOMS.replace("\"id\":\"a\",", ""), "id");
        reject(TWO_ROOMS.replace("\"title\":\"甲\",", ""), "a.title");
        reject(TWO_ROOMS.replace("\"first\"", "\"  \""), "a.description");
        reject(TWO_ROOMS.replace("\"last\"", "false"), "b.description");
        reject(TWO_ROOMS.replace(",\"exits\":{}", ""), "b.exits");
        reject(TWO_ROOMS.replace("\"exits\":{}", "\"exits\":[]"), "b.exits");
        reject(TWO_ROOMS.replace("\"east\":\"b\"", "\"east\":4"), "a.exits.east");
    }

    /**
     * 校验空输入、语法错误和无效根结构都会在加载时失败。
     *
     * @param json 不完整或结构不合法的地图文本
     */
    @ParameterizedTest
    @ValueSource(strings = {"", "null", "[]", "{", "{start:'a'}", "{\"start\":\"a\"}",
            "{\"start\":\"a\",\"rooms\":[]}", "{\"start\":\"a\",\"rooms\":[null]}", TWO_ROOMS + "{}"})
    void rejectsMalformedDocument(String json) {
        assertThrows(IllegalArgumentException.class, () -> CampusMap.parse(new StringReader(json)));
    }

    /** 输入流本身缺失也应产生明确的配置错误。 */
    @Test
    void rejectsNullReader() {
        assertThrows(IllegalArgumentException.class, () -> CampusMap.parse(null));
    }

    /**
     * 确认加载失败且诊断能够定位预期的错误。
     *
     * @param json 非法配置
     * @param hint 错误消息中应出现的字段或标识
     */
    private static void reject(String json, String hint) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> CampusMap.parse(new StringReader(json)));
        assertTrue(error.getMessage().contains(hint), error::getMessage);
    }
}
