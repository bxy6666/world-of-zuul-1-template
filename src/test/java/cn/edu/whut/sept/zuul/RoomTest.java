package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 验证房间的有向连接及面向玩家的描述。 */
class RoomTest {
    /** 没有出口时保留房间描述与出口栏，查询任意未配置方向返回空值。 */
    @Test
    void newRoomHasNoExits() {
        Room room = new Room("in a hall");

        assertEquals("in a hall", room.getShortDescription());
        assertEquals(List.of("You are in a hall.", "Exits:"), room.getLongDescription().lines().toList());
        assertNull(room.getExit("north"));
    }

    /** 单向出口只连到目标房间，反向通路须另行设置。 */
    @Test
    void addingAnExitDoesNotCreateTheReverseExit() {
        Room lab = new Room("in a lab");
        Room office = new Room("in an office");
        lab.setExit("east", office);

        assertSame(office, lab.getExit("east"));
        assertNull(office.getExit("west"));
    }

    /** 覆盖同一方向的目标后，其他出口及方向集合保持不变。 */
    @Test
    void settingTheSameDirectionReplacesOnlyThatDestination() {
        Room start = new Room("outside");
        Room lab = new Room("in a lab");
        Room office = new Room("in an office");
        start.setExit("east", lab);
        start.setExit("south", lab);
        start.setExit("east", office);

        assertSame(office, start.getExit("east"));
        assertSame(lab, start.getExit("south"));
        // 此处检查方向集合，显示顺序由打包回归脚本核对。
        String exits = start.getLongDescription().lines().toList().get(1);
        assertEquals(Set.of("Exits:", "east", "south"), Set.of(exits.split("\\s+")));
    }
}
