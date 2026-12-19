package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 将地图的有向可达性与实际传送、回退和门禁行为对照。 */
class PortalReachabilityTest {
    /** 两个落点均无普通入口，从任一落点都能继续向东走回起点附近。 */
    private static final String CAMPUS = """
            {"start":"gate","rooms":[
              {"id":"gate","title":"校门","description":"gate","exits":{"north":"portal"}},
              {"id":"portal","title":"中转站","description":"portal","exits":{},"destinations":["a","b"]},
              {"id":"a","title":"草坪","description":"lawn","exits":{"east":"bridge"}},
              {"id":"b","title":"花园","description":"garden","exits":{"east":"bridge"}},
              {"id":"bridge","title":"天桥","description":"bridge","exits":{"west":"gate"}}
            ]}
            """;

    /** 建图时要检查全部落点及后续出口，实际行走只记录本次抽到的落点。 */
    @Test
    void followsEveryPortalEdgeButVisitsOnlyTheChosenLanding() {
        CampusMap map = CampusMap.parse(new StringReader(CAMPUS));
        GameEngine game = new GameEngine(map.start(), CommandRegistry.standard(new Random(21)));
        Player landed = game.execute("go north").player();
        assertTrue(Set.of("a", "b").contains(landed.room().id()));
        assertEquals(Set.of("gate", "portal", landed.room().id()), landed.journey().visited());
        assertEquals(List.of(map.start()), landed.history());
        assertSame(map.room("bridge"), game.execute("go east").room());

        Player returned = game.execute("back 2").player();
        assertSame(map.start(), returned.room());
        assertEquals(4, returned.journey().steps());
        assertTrue(returned.history().isEmpty());
    }

    /** 去掉一个落点后，对应房间只能走出，不能从起点抵达。 */
    @Test
    void reportsAnOrphanEvenWhenItCanWalkBackToTheStart() {
        String broken = CAMPUS.replace("[\"a\",\"b\"]", "[\"a\"]");
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> CampusMap.parse(new StringReader(broken)));
        assertTrue(failure.getMessage().contains("无法到达房间 b"), failure::getMessage);
    }

    /** 传送到上锁的仓库时，门禁拒绝整步移动，连中转站也不能计入足迹。 */
    @Test
    void lockedLandingDoesNotCommitThePortalVisit() {
        String locked = CAMPUS.replace("[\"a\",\"b\"]", "[\"warehouse\"]")
                .replace("\"id\":\"a\"", "\"id\":\"warehouse\"")
                .replace("\"north\":\"portal\"", "\"north\":\"portal\",\"east\":\"b\"");
        CampusMap map = CampusMap.parse(new StringReader(locked));
        GameEngine game = new GameEngine(map, new Random(21));
        Player start = game.state().player();
        CommandResult refused = game.execute("go north");
        assertTrue(refused.message().contains("仓库已锁"), refused::message);
        assertSame(start, refused.player());
        assertSame(start, game.state().player());
    }

    /**
     * 中转站不允许普通出口，也不能把可拾取的物品留在无法停留的房间。
     *
     * @param field 与传送功能冲突的房间配置
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "\"exits\":{\"east\":\"bridge\"}",
            "\"exits\":{},\"cookieSpawn\":true",
            "\"exits\":{},\"items\":[{\"name\":\"seed\",\"description\":\"种子\",\"grams\":1}]"
    })
    void rejectsOrdinaryRoomFeaturesInTransit(String field) {
        String invalid = CAMPUS.replace("\"exits\":{}", field);
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> CampusMap.parse(new StringReader(invalid)));
        assertTrue(failure.getMessage().contains("传送室配置错误 portal"), failure::getMessage);
    }
}
